package dev.thomas.camerafilter

import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class RecipeOmission(val key: String) {
    CAMERA_PROFILE("camera-profile"),
    COLOR_LOOKUP("color-lookup"),
    GRAIN("grain"),
    LOCAL_MASKS("local-masks"),
    SELECTIVE_COLOR("selective-color"),
    TONE_CURVE("tone-curve"),
    WHITE_BALANCE("white-balance"),
    OTHER("other"),
}

/** The conservative common range; units are independent of either native file format. */
internal data class CameraRecipe(
    val brightness: Double,
    val contrast: Double,
    val saturation: Double,
    val hue: Double,
    val gammaR: Double,
    val gammaG: Double,
    val gammaB: Double,
    val unsupported: Set<RecipeOmission> = emptySet(),
    val look: CameraRecipeLook = CameraRecipeLook(),
) {
    init {
        require(brightness in -1.0..1.0 && contrast in 0.0..2.0 && saturation in 0.0..2.0 && hue in -180.0..180.0)
        require(listOf(gammaR, gammaG, gammaB).all { it in .1..2.0 })
    }
}

internal sealed interface CameraRecipeParseResult {
    data class Valid(val recipe: CameraRecipe) : CameraRecipeParseResult
    data class Invalid(val line: Int?, val reason: String) : CameraRecipeParseResult
}

internal object CameraRecipeParser {
    const val MAX_BYTES = 8192
    const val VERSION = "camera-recipe/v1"
    private val decimal = Regex("[+-]?[0-9]{1,3}(?:\\.[0-9]{1,17})?(?:[eE][+-]?[0-9]{1,3})?")
    private val ranges = mapOf(
        "brightness" to -1.0..1.0,
        "contrast" to 0.0..2.0,
        "saturation" to 0.0..2.0,
        "hue" to -180.0..180.0,
        "gamma-r" to .1..2.0,
        "gamma-g" to .1..2.0,
        "gamma-b" to .1..2.0,
    )
    private val omissions = RecipeOmission.entries.associateBy(RecipeOmission::key)

    fun parse(input: String): CameraRecipeParseResult {
        if (input.length > MAX_BYTES || input.encodeToByteArray().size > MAX_BYTES) {
            return CameraRecipeParseResult.Invalid(null, "Recipe exceeds $MAX_BYTES bytes")
        }
        val lines = input.removePrefix("\uFEFF").lineSequence().iterator()
        if (!lines.hasNext() || lines.next().trim() != VERSION) {
            return CameraRecipeParseResult.Invalid(1, "Expected $VERSION")
        }
        val fields = mutableMapOf<String, Double>()
        val retained = CameraRecipeLookParser()
        var declaredOmissions: Set<RecipeOmission>? = null
        var lineNo = 1
        while (lines.hasNext()) {
            val line = lines.next().trim()
            lineNo++
            if (line.isEmpty()) continue
            val equals = line.indexOf('=')
            if (equals < 1) return CameraRecipeParseResult.Invalid(lineNo, "Expected key = value")
            val key = line.substring(0, equals).trim()
            val value = line.substring(equals + 1).trim()
            if (key == "unsupported") {
                if (declaredOmissions != null) return CameraRecipeParseResult.Invalid(lineNo, "Duplicate unsupported field")
                val values = value.split(',').map(String::trim)
                val matched = values.map { omissions[it] }
                if (matched.any { it == null } || values.toSet().size != values.size) {
                    return CameraRecipeParseResult.Invalid(lineNo, "Unknown or duplicate unsupported feature")
                }
                declaredOmissions = matched.filterNotNull().toSet()
                continue
            }
            val range = ranges[key]
            if (range == null) {
                val error = retained.parseField(key, value)
                if (error != null) return CameraRecipeParseResult.Invalid(lineNo, error)
                continue
            }
            if (key in fields) return CameraRecipeParseResult.Invalid(lineNo, "Duplicate $key field")
            val number = if (decimal.matches(value)) value.toDoubleOrNull() else null
            val underflow = number == 0.0 && value.takeWhile { it != 'e' && it != 'E' }.any { it in '1'..'9' }
            if (number == null || number !in range || underflow) {
                return CameraRecipeParseResult.Invalid(lineNo, "$key must be a finite number in ${range.start}..${range.endInclusive}")
            }
            fields[key] = number
        }
        val missing = ranges.keys - fields.keys
        if (missing.isNotEmpty()) return CameraRecipeParseResult.Invalid(null, "Missing fields: ${missing.joinToString()}")
        return CameraRecipeParseResult.Valid(CameraRecipe(
            brightness = fields.getValue("brightness"),
            contrast = fields.getValue("contrast"),
            saturation = fields.getValue("saturation"),
            hue = fields.getValue("hue"),
            gammaR = fields.getValue("gamma-r"),
            gammaG = fields.getValue("gamma-g"),
            gammaB = fields.getValue("gamma-b"),
            unsupported = declaredOmissions.orEmpty(),
            look = retained.result(),
        ))
    }
}

internal fun CameraRecipe.serialize(): String = buildString {
    appendLine(CameraRecipeParser.VERSION)
    appendLine("brightness = $brightness")
    appendLine("contrast = $contrast")
    appendLine("saturation = $saturation")
    appendLine("hue = $hue")
    appendLine("gamma-r = $gammaR")
    appendLine("gamma-g = $gammaG")
    appendLine("gamma-b = $gammaB")
    if (unsupported.isNotEmpty()) appendLine("unsupported = ${unsupported.map { it.key }.sorted().joinToString()}")
    for ((field, value) in look.entries()) appendLine("$field = $value")
}

internal data class RecipeAdjustment(val field: String, val requested: Double, val represented: Double)
internal data class CompiledCameraRecipe(
    val parameters: FilterParameters,
    val profile: GeneratedProfile,
    val adjustments: List<RecipeAdjustment>,
    val unsupported: Set<RecipeOmission>,
    val retainedOnlyFields: List<String>,
)

internal fun CameraRecipe.compile(camera: CameraModel): CompiledCameraRecipe {
    val air = camera.family == ProfileFamily.AIR
    val brightnessScale = if (!air) 255.0 else if (brightness < 0) 128.0 else 127.0
    val brightnessOffset = (brightness * brightnessScale).roundToInt()
    val nativeContrast = if (air) (contrast * 128).roundToInt().coerceAtMost(255).toDouble() else tenth(contrast)
    val nativeSaturation = if (air) (saturation * 100).roundToInt() / 100.0 else tenth(saturation)
    val roundedHue = if (air) (hue / 5).roundToInt() * 5 else hue.roundToInt()
    val normalizedHue = if (air || roundedHue >= 0) roundedHue else roundedHue + 360
    val parameters = FilterParameters(
        brightness = brightnessOffset + if (air) 128 else 0,
        contrast = nativeContrast,
        saturation = nativeSaturation,
        hue = normalizedHue,
        gammaR = tenth(gammaR),
        gammaG = tenth(gammaG),
        gammaB = tenth(gammaB),
    )
    val adjustments = listOf(
        RecipeAdjustment("brightness", brightness, brightnessOffset / brightnessScale),
        RecipeAdjustment("contrast", contrast, if (air) nativeContrast / 128 else nativeContrast),
        RecipeAdjustment("saturation", saturation, nativeSaturation),
        RecipeAdjustment("hue", hue, roundedHue.toDouble()),
        RecipeAdjustment("gamma-r", gammaR, parameters.gammaR),
        RecipeAdjustment("gamma-g", gammaG, parameters.gammaG),
        RecipeAdjustment("gamma-b", gammaB, parameters.gammaB),
    ).filter { abs(it.requested - it.represented) > 1e-10 }
    return CompiledCameraRecipe(parameters, ProfileEngine.generate(camera, parameters), adjustments, unsupported, look.entries().keys.toList())
}

private fun tenth(value: Double): Double = (value * 10).roundToInt() / 10.0

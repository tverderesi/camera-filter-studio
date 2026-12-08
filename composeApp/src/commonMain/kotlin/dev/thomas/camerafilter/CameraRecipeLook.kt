package dev.thomas.camerafilter

internal enum class RecipeCurveChannel(val key: String) {
    MASTER("master"), RED("red"), GREEN("green"), BLUE("blue"),
}

internal enum class RecipeColorBand(val key: String) {
    RED("red"), ORANGE("orange"), YELLOW("yellow"), GREEN("green"),
    AQUA("aqua"), BLUE("blue"), PURPLE("purple"), MAGENTA("magenta"),
}

internal data class RecipePoint(val input: Int, val output: Int) {
    init { require(input in 0..65_535 && output in 0..65_535) }
}

internal data class RecipeCurve(val points: List<RecipePoint>) {
    init { require(points.size in 2..64 && points.zipWithNext().all { (left, right) -> left.input < right.input }) }
}

internal data class RecipeHsl(val hue: Int, val saturation: Int, val lightness: Int) {
    init { require(listOf(hue, saturation, lightness).all { it in -100..100 }) }
}

internal data class RecipeSplitTone(
    val shadowHue: Int,
    val shadowSaturation: Int,
    val highlightHue: Int,
    val highlightSaturation: Int,
    val balance: Int,
) {
    init {
        require(shadowHue in 0..360 && highlightHue in 0..360)
        require(shadowSaturation in 0..100 && highlightSaturation in 0..100 && balance in -100..100)
    }
}

internal data class RecipeGrain(val amount: Int, val size: Int, val roughness: Int) {
    init { require(listOf(amount, size, roughness).all { it in 0..100 }) }
}

/** Metadata only. Source profiles are never opened, linked, interpreted, or fetched by this module. */
internal data class RecipeSource(val profile: String? = null, val process: String? = null) {
    init { require(listOfNotNull(profile, process).all(::validSourceLabel)) }
}

internal data class CameraRecipeLook(
    val curves: Map<RecipeCurveChannel, RecipeCurve> = emptyMap(),
    val bands: Map<RecipeColorBand, RecipeHsl> = emptyMap(),
    val splitTone: RecipeSplitTone? = null,
    val grain: RecipeGrain? = null,
    val source: RecipeSource = RecipeSource(),
) {
    fun entries(): Map<String, String> = buildMap {
        for (channel in RecipeCurveChannel.entries) {
            curves[channel]?.let { curve ->
                put("curve.${channel.key}", curve.points.joinToString("; ") { "${it.input},${it.output}" })
            }
        }
        for (band in RecipeColorBand.entries) {
            bands[band]?.let { put("hsl.${band.key}", "${it.hue},${it.saturation},${it.lightness}") }
        }
        splitTone?.let { put("split-tone", "${it.shadowHue},${it.shadowSaturation},${it.highlightHue},${it.highlightSaturation},${it.balance}") }
        grain?.let { put("grain", "${it.amount},${it.size},${it.roughness}") }
        source.profile?.let { put("source.profile", it) }
        source.process?.let { put("source.process", it) }
    }
}

private fun validSourceLabel(value: String): Boolean =
    value.length in 1..128 && value == value.trim() && value.none { it.code in 0..31 || it.code in 127..159 } &&
        runCatching { value.encodeToByteArray(throwOnInvalidSequence = true) }.isSuccess

internal class CameraRecipeLookParser {
    private val curves = mutableMapOf<RecipeCurveChannel, RecipeCurve>()
    private val bands = mutableMapOf<RecipeColorBand, RecipeHsl>()
    private var splitTone: RecipeSplitTone? = null
    private var grain: RecipeGrain? = null
    private var profile: String? = null
    private var process: String? = null
    private val present = mutableSetOf<String>()
    private val integer = Regex("[+-]?[0-9]{1,5}")

    /** Returns a safe line error; null means the named field was stored. */
    fun parseField(key: String, value: String): String? {
        if (!present.add(key)) return "Duplicate $key field"
        return try {
            when {
                key.startsWith("curve.") -> {
                    val channel = RecipeCurveChannel.entries.firstOrNull { key == "curve.${it.key}" }
                        ?: return "Unknown curve channel"
                    val parts = value.split(';')
                    if (parts.size !in 2..64) return "Curve must contain 2-64 ordered points"
                    curves[channel] = RecipeCurve(parts.map { point ->
                        val (x, y) = parseTuple(point, 2)
                        RecipePoint(x, y)
                    })
                }
                key.startsWith("hsl.") -> {
                    val band = RecipeColorBand.entries.firstOrNull { key == "hsl.${it.key}" }
                        ?: return "Unknown HSL band"
                    val (h, s, l) = parseTuple(value, 3)
                    bands[band] = RecipeHsl(h, s, l)
                }
                key == "split-tone" -> {
                    val (shadowHue, shadowSaturation, highlightHue, highlightSaturation, balance) = parseTuple(value, 5)
                    splitTone = RecipeSplitTone(shadowHue, shadowSaturation, highlightHue, highlightSaturation, balance)
                }
                key == "grain" -> {
                    val (amount, size, roughness) = parseTuple(value, 3)
                    grain = RecipeGrain(amount, size, roughness)
                }
                key == "source.profile" || key == "source.process" -> {
                    require(validSourceLabel(value))
                    if (key == "source.profile") profile = value else process = value
                }
                else -> return "Unknown field"
            }
            null
        } catch (_: IllegalArgumentException) {
            "Invalid $key field"
        }
    }

    fun result(): CameraRecipeLook = CameraRecipeLook(curves.toMap(), bands.toMap(), splitTone, grain, RecipeSource(profile, process))

    private fun parseTuple(value: String, count: Int): List<Int> {
        val values = value.split(',').map(String::trim)
        require(values.size == count && values.all(integer::matches))
        return values.map(String::toInt)
    }
}

package dev.thomas.camerafilter

import kotlin.math.*

enum class ProfileFormat(val extension: String) { PRO("pro"), AIR("air") }

enum class CameraModel(val displayName: String, val format: ProfileFormat, val family: ProfileFamily) {
    D53("D53", ProfileFormat.PRO, ProfileFamily.PRO),
    D50("D50", ProfileFormat.PRO, ProfileFamily.PRO),
    D80("D80", ProfileFormat.PRO, ProfileFamily.PRO),
    V08_PRO("V08 Pro", ProfileFormat.PRO, ProfileFamily.PRO),
    D72("D72", ProfileFormat.AIR, ProfileFamily.AIR),
    DC08("DC08", ProfileFormat.AIR, ProfileFamily.AIR)
}

enum class ProfileFamily { PRO, AIR }

data class FilterParameters(
    val brightness: Int,
    val contrast: Double,
    val saturation: Double,
    val hue: Int,
    val gammaR: Double,
    val gammaG: Double,
    val gammaB: Double,
) {
    companion object {
        val PRO_DEFAULT = FilterParameters(0, 1.0, 1.0, 0, 1.0, 1.0, 1.0)
        val AIR_DEFAULT = FilterParameters(128, 128.0, 1.0, 0, 1.0, 1.0, 1.0)
    }
}

data class ParameterRange(val min: Double, val max: Double, val step: Double)
data class GeneratedProfile(
    val filename: String,
    val format: ProfileFormat,
    val contents: String,
    val matrix: List<Int>,
    val redLut: List<Int>,
    val greenLut: List<Int>,
    val blueLut: List<Int>,
)

object ProfileEngine {
    fun defaults(camera: CameraModel) = if (camera.family == ProfileFamily.AIR) FilterParameters.AIR_DEFAULT else FilterParameters.PRO_DEFAULT

    fun ranges(camera: CameraModel): Map<String, ParameterRange> = if (camera.family == ProfileFamily.AIR) mapOf(
        "brightness" to ParameterRange(0.0, 255.0, 1.0), "contrast" to ParameterRange(0.0, 255.0, 1.0),
        "saturation" to ParameterRange(0.0, 2.0, .01), "hue" to ParameterRange(-180.0, 180.0, 5.0),
        "gammaR" to ParameterRange(.1, 2.0, .1), "gammaG" to ParameterRange(.1, 2.0, .1), "gammaB" to ParameterRange(.1, 2.0, .1)
    ) else mapOf(
        "brightness" to ParameterRange(-255.0, 255.0, 1.0), "contrast" to ParameterRange(0.0, 2.0, .1),
        "saturation" to ParameterRange(0.0, 4.0, .1), "hue" to ParameterRange(0.0, 360.0, 1.0),
        "gammaR" to ParameterRange(.1, 2.0, .1), "gammaG" to ParameterRange(.1, 2.0, .1), "gammaB" to ParameterRange(.1, 2.0, .1)
    )

    fun generate(camera: CameraModel, p: FilterParameters): GeneratedProfile =
        if (camera.family == ProfileFamily.AIR) generateAir(p) else generatePro(p)

    private fun generatePro(p: FilterParameters): GeneratedProfile {
        val matrix = proMatrix(p.saturation, p.hue)
        val luts = proLuts(p)
        val body = buildString {
            append("${p.brightness}, ${p.contrast.f2()}, ${p.saturation.f2()}, ${p.hue}, ${p.gammaR.f2()}, ${p.gammaG.f2()}, ${p.gammaB.f2()}\n")
            append("${matrix[0]}, ${matrix[1]}, ${matrix[2]}, \n")
            append("${matrix[3]}, ${matrix[4]}, ${matrix[5]}, \n")
            append("${matrix[6]}, ${matrix[7]}, ${matrix[8]}\n")
            luts.forEach { append(it.joinToString(", ")).append('\n') }
        }
        return GeneratedProfile("camera.pro", ProfileFormat.PRO, body, matrix, luts[0], luts[1], luts[2])
    }

    private fun generateAir(p: FilterParameters): GeneratedProfile {
        val matrix = airMatrix(p.saturation, p.hue)
        val luts = listOf(p.gammaR, p.gammaG, p.gammaB).map(::airGamma)
        val body = buildString {
            append("${p.brightness}, ${p.contrast.jsNumber()}, ${p.saturation.f2()}, ${p.hue}, ${p.gammaR.f2()}, ${p.gammaG.f2()}, ${p.gammaB.f2()}\n")
            append("${matrix[0]}, ${matrix[1]}, ${matrix[2]},\n")
            append("${matrix[3]}, ${matrix[4]}, ${matrix[5]},\n")
            append("${matrix[6]}, ${matrix[7]}, ${matrix[8]}\n")
            luts.forEach { lut -> lut.chunked(128).forEachIndexed { index, row -> append(row.joinToString(", ")); if (index < 7) append(",\n") else append('\n') } }
        }
        return GeneratedProfile("camera.air", ProfileFormat.AIR, body, matrix, luts[0], luts[1], luts[2])
    }

    private fun proLuts(p: FilterParameters): List<List<Int>> = listOf(p.gammaR, p.gammaG, p.gammaB).map { gamma ->
        (0..255).map { i ->
            val adjusted = (((i / 255.0 + p.brightness / 255.0).coerceIn(0.0, 1.0) - .5) * p.contrast + .5).coerceIn(0.0, 1.0)
            jsRound(adjusted.pow(1.0 / gamma.coerceIn(.1, 2.0)) * 255)
        }
    }

    private fun proMatrix(saturation: Double, hue: Int): List<Int> {
        val s = saturation.coerceIn(0.0, 4.0); val h = hue.coerceIn(0, 360) * PI / 180
        val lum = doubleArrayOf(.2126, .7152, .0722)
        val sat = Array(3) { r -> DoubleArray(3) { c -> lum[c] * (1 - s) + if (r == c) s else 0.0 } }
        val a = 1.0 / 3; val temp = 1 - cos(h); val q = sqrt(1.0 / 3) * sin(h)
        val hueM = arrayOf(doubleArrayOf(cos(h)+temp/3, a*temp-q, a*temp+q), doubleArrayOf(a*temp+q, cos(h)+a*temp, a*temp-q), doubleArrayOf(a*temp-q, a*temp+q, cos(h)+a*temp))
        return multiply(sat, hueM).flatMap { row -> row.map { jsRound(it.coerceIn(-2.0, 2.0) * 1024) } }
    }

    private fun airMatrix(saturation: Double, hue: Int): List<Int> {
        if (abs(saturation - 1.0) < .01 && abs(hue.toDouble()) < .1) return listOf(256,0,0,0,256,0,0,0,256)
        if (saturation <= .01) return List(9) { 85 }
        val s = saturation.coerceIn(0.0, 2.0); val l = doubleArrayOf(.299,.587,.114)
        val sat = Array(3) { r -> DoubleArray(3) { c -> l[c] * (1-s) + if (r == c) s else 0.0 } }
        var result = sat
        if (abs(hue.toDouble()) > .1) {
            val h = hue * PI / 180; val c = cos(h); val n = sin(h)
            val hm = arrayOf(doubleArrayOf(.299+.701*c+.168*n,.587-.587*c+.330*n,.114-.114*c-.497*n), doubleArrayOf(.299-.299*c-.328*n,.587+.413*c+.035*n,.114-.114*c+.292*n), doubleArrayOf(.299-.300*c+1.250*n,.587-.588*c-1.050*n,.114+.886*c-.203*n))
            result = multiply(sat, hm)
        }
        return result.flatMap { row -> row.map { jsRound(it * 256).coerceIn(-512, 511) } }
    }

    private fun airGamma(gamma: Double) = (0..1023).map { jsRound((it / 1023.0).pow(1 / gamma.coerceIn(.1, 3.0)) * 4095).coerceIn(0,4095) }
    private fun multiply(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { r -> DoubleArray(3) { c -> (0..2).sumOf { a[r][it] * b[it][c] } } }
    private fun jsRound(value: Double) = floor(value + .5).toInt()
    private fun Double.f2() = formatProfileDecimal(this)
    private fun Double.jsNumber() = if (this == toInt().toDouble()) toInt().toString() else toString()
}

// Sliders and parsed headers use nonnegative values with at most two displayed decimals.
internal fun formatProfileDecimal(value: Double): String {
    val hundredths = floor(value * 100 + 0.5).toInt()
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
}

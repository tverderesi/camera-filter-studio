package dev.thomas.camerafilter

sealed interface ParseResult {
    data class Success(val profile: ParsedProfile) : ParseResult
    data class Error(val message: String) : ParseResult
}

class ProfileImport(val filename: String, val contents: String)

data class ParsedProfile(
    val format: ProfileFormat,
    val parameters: FilterParameters,
    val matrix: List<Int>,
    val redLut: List<Int>,
    val greenLut: List<Int>,
    val blueLut: List<Int>,
    val raw: String,
)

object ProfileParser {
    const val MAX_PROFILE_BYTES = 64 * 1024

    fun parse(filename: String, text: String): ParseResult {
        if (text.length > MAX_PROFILE_BYTES) return ParseResult.Error("Profile is too large")
        val format = when (filename.substringAfterLast('.', "").lowercase()) {
            "pro" -> ProfileFormat.PRO
            "air" -> ProfileFormat.AIR
            else -> return ParseResult.Error("Expected a .pro or .air file")
        }
        val lines = text.removePrefix("\uFEFF").lineSequence().filter { it.isNotBlank() }.toList()
        val expected = if (format == ProfileFormat.PRO) 7 else 28
        if (lines.size != expected) return ParseResult.Error("Expected $expected non-empty profile lines; found ${lines.size}")

        fun tokens(line: String) = line.trim().removeSuffix(",").split(',').map(String::trim)
        val keys = listOf("brightness", "contrast", "saturation", "hue", "gammaR", "gammaG", "gammaB")
        val model = if (format == ProfileFormat.PRO) CameraModel.D53 else CameraModel.D72
        val ranges = ProfileEngine.ranges(model)
        val header = tokens(lines.first()).map { it.toDoubleOrNull() }
        if (header.size != keys.size || header.any { it == null || !it.isFinite() }) {
            return ParseResult.Error("Header must contain seven finite numbers")
        }
        val h = header.filterNotNull()
        if (keys.zip(h).any { (key, value) -> ranges.getValue(key).let { value !in it.min..it.max } } ||
            h[0] % 1.0 != 0.0 || h[3] % 1.0 != 0.0 || (format == ProfileFormat.AIR && h[1] % 1.0 != 0.0)
        ) return ParseResult.Error("Header includes a setting outside the supported range")
        val parameters = FilterParameters(h[0].toInt(), h[1], h[2], h[3].toInt(), h[4], h[5], h[6])

        fun integers(row: String, width: Int, range: IntRange): List<Int>? {
            val cells = tokens(row)
            if (cells.size != width) return null
            return cells.map { cell -> cell.toIntOrNull()?.takeIf { it in range } ?: return null }
        }
        val matrixRange = if (format == ProfileFormat.PRO) -2048..2048 else -512..511
        val matrix = lines.subList(1, 4).flatMap { integers(it, 3, matrixRange) ?: return ParseResult.Error("Invalid 3×3 CCM") }
        val rowsPerChannel = if (format == ProfileFormat.PRO) 1 else 8
        val rowWidth = if (format == ProfileFormat.PRO) 256 else 128
        val lutRange = if (format == ProfileFormat.PRO) 0..255 else 0..4095
        val lutRows = lines.drop(4).map {
            integers(it, rowWidth, lutRange) ?: return ParseResult.Error("Invalid RGB lookup table")
        }
        val (red, green, blue) = lutRows.chunked(rowsPerChannel).map { it.flatten() }
        return ParseResult.Success(ParsedProfile(format, parameters, matrix, red, green, blue, text))
    }
}

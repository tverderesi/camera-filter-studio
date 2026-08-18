package dev.thomas.camerafilter

sealed interface ParseResult {
    data class Success(val profile: ParsedProfile) : ParseResult
    data class Error(val message: String) : ParseResult
}
data class ParsedProfile(val format: ProfileFormat, val parameters: FilterParameters, val matrix: List<Int>, val redLut: List<Int>, val greenLut: List<Int>, val blueLut: List<Int>, val raw: String)

object ProfileParser {
    fun parse(filename: String, text: String): ParseResult = try {
        val format = when (filename.substringAfterLast('.', "").lowercase()) { "pro" -> ProfileFormat.PRO; "air" -> ProfileFormat.AIR; else -> return ParseResult.Error("Expected a .pro or .air file") }
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        val expected = if (format == ProfileFormat.PRO) 7 else 28
        if (lines.size != expected) return ParseResult.Error("${format.extension} profile must contain $expected non-empty lines; found ${lines.size}")
        fun values(line: String) = line.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { it.toDouble() }
        val h = values(lines[0]); if (h.size != 7) return ParseResult.Error("Header must contain seven values")
        val p = FilterParameters(h[0].toInt(), h[1], h[2], h[3].toInt(), h[4], h[5], h[6])
        val matrix = lines.subList(1,4).flatMap(::values).map(Double::toInt); if (matrix.size != 9) return ParseResult.Error("CCM must contain nine values")
        val lutSize = if (format == ProfileFormat.PRO) 256 else 1024
        val lutLines = if (format == ProfileFormat.PRO) 1 else 8
        val luts = (0..2).map { channel -> lines.subList(4 + channel*lutLines, 4 + (channel+1)*lutLines).flatMap(::values).map(Double::toInt) }
        if (luts.any { it.size != lutSize }) return ParseResult.Error("Each LUT must contain $lutSize values")
        ParseResult.Success(ParsedProfile(format,p,matrix,luts[0],luts[1],luts[2],text))
    } catch (e: NumberFormatException) { ParseResult.Error("Profile contains a non-numeric value") }
}

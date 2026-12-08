package dev.thomas.camerafilter

private fun cleanSearchText(text: String): String = buildString {
    for (character in text.lowercase()) {
        append(when (character) {
            in "áàâãä" -> 'a'
            in "éèêë" -> 'e'
            in "íìîï" -> 'i'
            in "óòôõö" -> 'o'
            in "úùûü" -> 'u'
            'ç' -> 'c'
            'ñ' -> 'n'
            else -> if (character.isLetterOrDigit()) character else ' '
        })
    }
}

internal fun matchesFilmPreset(query: String, displayName: String, filmReference: String?): Boolean {
    val terms = cleanSearchText(query).split(' ').filter(String::isNotBlank)
    val candidate = cleanSearchText(listOfNotNull(displayName, filmReference).joinToString(" "))
    return terms.all { candidate.contains(it) }
}

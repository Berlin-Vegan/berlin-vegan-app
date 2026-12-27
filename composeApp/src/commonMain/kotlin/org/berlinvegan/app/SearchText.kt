package org.berlinvegan.app

/** Lower case and without accents, so "cafe" also finds "Café". */
internal fun String.simplified(): String = buildString {
    for (char in this@simplified.lowercase()) {
        when (char) {
            'ä', 'á', 'à', 'â', 'ã', 'å' -> append('a')
            'é', 'è', 'ê', 'ë' -> append('e')
            'í', 'ì', 'î', 'ï', 'ı' -> append('i')
            'ö', 'ó', 'ò', 'ô', 'õ', 'ø' -> append('o')
            'ü', 'ú', 'ù', 'û' -> append('u')
            'ç' -> append('c')
            'ğ' -> append('g')
            'ñ' -> append('n')
            'ş' -> append('s')
            'ß' -> append("ss")
            '’' -> append('\'')
            else -> append(char)
        }
    }
}

/** True if every word of [query] is in this text, which has to be [simplified]. */
internal fun String.containsWords(query: String): Boolean = query.simplified().split(' ').all { it in this }

package com.customkeyboard.utils

object AlternativeCharactersData {
    val alternativeChars = mapOf(
        "a" to listOf("à", "á", "â", "ä", "å", "ā", "ã", "æ"),
        "A" to listOf("À", "Á", "Â", "Ä", "Å", "Ā", "Ã", "Æ"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ė", "ę"),
        "E" to listOf("È", "É", "Ê", "Ë", "Ē", "Ė", "Ę"),
        "i" to listOf("ì", "í", "î", "ï", "ī", "į"),
        "I" to listOf("Ì", "Í", "Î", "Ï", "Ī", "Į"),
        "o" to listOf("ò", "ó", "ô", "ö", "ō", "õ", "œ"),
        "O" to listOf("Ò", "Ó", "Ô", "Ö", "Ō", "Õ", "Œ"),
        "u" to listOf("ù", "ú", "û", "ü", "ū"),
        "U" to listOf("Ù", "Ú", "Û", "Ü", "Ū"),
        "n" to listOf("ñ"),
        "N" to listOf("Ñ"),
        "c" to listOf("ç"),
        "C" to listOf("Ç"),
        "s" to listOf("ß", "š"),
        "S" to listOf("Š"),
        "y" to listOf("ý", "ÿ"),
        "Y" to listOf("Ý", "Ÿ"),
        "d" to listOf("ð"),
        "D" to listOf("Ð"),
        "z" to listOf("ž"),
        "Z" to listOf("Ž"),
        "l" to listOf("ł"),
        "L" to listOf("Ł"),
        "0" to listOf("°"),
        "-" to listOf("–", "—"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "$" to listOf("€", "£", "¥", "₹", "₽", "¢"),
        "%" to listOf("‰"),
        "=" to listOf("≠", "≈", "≤", "≥")
    )

    fun hasAlternatives(char: String): Boolean {
        return alternativeChars.containsKey(char)
    }

    fun getAlternatives(char: String): List<String> {
        return alternativeChars[char] ?: emptyList()
    }
}

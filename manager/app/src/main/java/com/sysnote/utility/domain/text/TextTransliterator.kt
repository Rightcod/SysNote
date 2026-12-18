package com.sysnote.utility.domain.text

fun interface TextTransliterator {
    fun transliterate(value: String): String
}

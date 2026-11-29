package com.senembi.whatstalk.engine

import java.text.Normalizer as JNormalizer

/**
 * Normaliza frases para comparação: minúsculas, contrações expandidas (inglês), sem acentos,
 * sem pontuação e com espaços simples. "I'd like a coffee, please!" → "i would like a coffee please".
 *
 * A mesma função é aplicada às frases do pacote (ao montar o índice) e ao texto reconhecido,
 * então as duas pontas sempre caem no mesmo formato.
 */
object Normalizer {
    private val contractions = linkedMapOf(
        "can't" to "can not", "cannot" to "can not", "won't" to "will not", "shan't" to "shall not",
        "let's" to "let us", "i'm" to "i am", "it's" to "it is", "that's" to "that is",
        "what's" to "what is", "where's" to "where is", "how's" to "how is", "there's" to "there is",
        "he's" to "he is", "she's" to "she is",
        "n't" to " not", "'re" to " are", "'ve" to " have", "'ll" to " will", "'d" to " would",
    )

    /** Hesitações em inglês que o reconhecedor às vezes transcreve ("um" é artigo em português, por isso só em inglês). */
    private val fillersEn = setOf("uh", "um", "er", "erm", "hmm", "ah")

    private val combining = Regex("\\p{Mn}+")
    private val nonWord = Regex("[^a-z0-9 ]+")
    private val spaces = Regex("\\s+")

    /**
     * @param language tag BCP 47 do idioma da frase ("en-US", "pt-BR"). Contrações e hesitações
     *   só são tratadas em inglês; acentos e pontuação são tirados em qualquer idioma.
     */
    fun normalize(input: String, language: String = "en"): String {
        val english = language.startsWith("en", ignoreCase = true)
        var s = input.lowercase().replace('’', '\'').replace('‘', '\'')
        if (english) for ((from, to) in contractions) s = s.replace(from, to)
        s = JNormalizer.normalize(s, JNormalizer.Form.NFD).replace(combining, "")
        s = s.replace(nonWord, " ")
        return s.split(spaces).filter { it.isNotEmpty() && !(english && it in fillersEn) }.joinToString(" ")
    }

    fun tokens(normalized: String): List<String> =
        if (normalized.isEmpty()) emptyList() else normalized.split(' ')
}

package com.senembi.whatstalk.engine

/**
 * Comparação aproximada entre a fala reconhecida e uma frase esperada (ambas normalizadas).
 *
 * Distância de edição por palavras, em que trocar uma palavra por outra custa a distância de
 * Levenshtein normalizada entre as duas (coffee × coffees custa pouco; coffee × tea custa 1).
 * Resultado em [0, 1]; 1 = igual.
 */
object Similarity {

    /** Pontuação dada quando a frase esperada aparece inteira dentro da fala (ex.: com "yes" ou "thanks" a mais). */
    const val CONTAINS_SCORE = 0.9

    fun score(spoken: String, expected: String): Double {
        if (spoken == expected) return 1.0
        val a = Normalizer.tokens(spoken)
        val b = Normalizer.tokens(expected)
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (containsRun(a, b)) return CONTAINS_SCORE
        val d = wordDistance(a, b)
        return (1.0 - d / maxOf(a.size, b.size)).coerceIn(0.0, 1.0)
    }

    /** Verdadeiro se [needle] aparece como sequência contígua de palavras em [hay]. */
    private fun containsRun(hay: List<String>, needle: List<String>): Boolean {
        if (needle.size > hay.size) return false
        for (i in 0..hay.size - needle.size) {
            if ((needle.indices).all { hay[i + it] == needle[it] }) return true
        }
        return false
    }

    private fun wordDistance(a: List<String>, b: List<String>): Double {
        var prev = DoubleArray(b.size + 1) { it.toDouble() }
        var cur = DoubleArray(b.size + 1)
        for (i in 1..a.size) {
            cur[0] = i.toDouble()
            for (j in 1..b.size) {
                val sub = prev[j - 1] + tokenCost(a[i - 1], b[j - 1])
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, sub)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.size]
    }

    private fun tokenCost(x: String, y: String): Double {
        if (x == y) return 0.0
        return charDistance(x, y).toDouble() / maxOf(x.length, y.length)
    }

    private fun charDistance(x: String, y: String): Int {
        var prev = IntArray(y.length + 1) { it }
        var cur = IntArray(y.length + 1)
        for (i in 1..x.length) {
            cur[0] = i
            for (j in 1..y.length) {
                val c = if (x[i - 1] == y[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + c)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[y.length]
    }
}

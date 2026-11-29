package com.senembi.whatstalk.engine

/**
 * Índice ordenado das frases aceitas de uma lição, num idioma (estudado ou base).
 *
 * Cada entrada é (bloco, frase normalizada) → resposta. As entradas ficam ordenadas pela chave
 * composta "bloco + separador + frase", então:
 * - acerto exato = uma busca binária, O(log n);
 * - as frases de um bloco formam um intervalo contíguo, achado com duas buscas binárias
 *   (limite inferior e superior). A comparação aproximada só percorre esse intervalo.
 */
class PhraseIndex private constructor(
    /** Idioma das frases do índice (para normalizar a fala do mesmo jeito). */
    val language: String,
    private val entries: Array<Entry>,
) {

    data class Entry(val blockId: String, val phrase: String, val replyIndex: Int) {
        val key: String get() = blockId + SEP + phrase
    }

    val size: Int get() = entries.size

    /** Busca binária exata da frase (já normalizada) dentro do bloco. */
    fun findExact(blockId: String, normalizedPhrase: String): Entry? {
        val target = blockId + SEP + normalizedPhrase
        var lo = 0
        var hi = entries.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = entries[mid].key.compareTo(target)
            when {
                c < 0 -> lo = mid + 1
                c > 0 -> hi = mid - 1
                else -> return entries[mid]
            }
        }
        return null
    }

    /** Todas as frases do bloco (intervalo contíguo achado por busca binária). */
    fun block(blockId: String): List<Entry> {
        val prefix = blockId + SEP
        val from = lowerBound(prefix)
        // SEP_NEXT é o caractere logo após SEP: limite superior exclusivo do prefixo.
        val to = lowerBound(blockId + SEP_NEXT)
        return entries.asList().subList(from, to)
    }

    private fun lowerBound(key: String): Int {
        var lo = 0
        var hi = entries.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (entries[mid].key < key) lo = mid + 1 else hi = mid
        }
        return lo
    }

    companion object {
        private const val SEP = '\u0001'
        private const val SEP_NEXT = '\u0002'

        /** Índice das frases no idioma estudado ([Reply.say] + [Reply.accept]). */
        fun target(lesson: Lesson) = build(lesson, lesson.language) { r -> listOf(r.say) + r.accept }

        /** Índice das frases no idioma base ([Reply.pt] + [Reply.acceptPt]). */
        fun base(lesson: Lesson) = build(lesson, lesson.base) { r -> listOfNotNull(r.pt) + r.acceptPt }

        private fun build(lesson: Lesson, language: String, phrases: (Reply) -> List<String>): PhraseIndex {
            val list = ArrayList<Entry>()
            for (b in lesson.blocks) {
                b.replies.forEachIndexed { i, r ->
                    phrases(r).map { Normalizer.normalize(it, language) }.filter { it.isNotEmpty() }.distinct()
                        .forEach { list += Entry(b.id, it, i) }
                }
            }
            list.sortBy { it.key }
            // Frase idêntica em duas respostas do mesmo bloco seria ambígua: fica a primeira.
            val dedup = list.distinctBy { it.key }
            return PhraseIndex(language, dedup.toTypedArray())
        }
    }
}

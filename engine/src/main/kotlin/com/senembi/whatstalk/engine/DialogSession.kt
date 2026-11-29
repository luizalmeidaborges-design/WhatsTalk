package com.senembi.whatstalk.engine

/**
 * Sessão de conversa: percorre o grafo da lição a partir do bloco inicial.
 *
 * O reconhecedor de fala devolve várias hipóteses (da mais para a menos provável); todas são
 * testadas. Para cada hipótese: normaliza → busca binária exata no índice do bloco atual →
 * se não achar, comparação aproximada só com as frases do bloco atual.
 */
class DialogSession(val lesson: Lesson, private val threshold: Double = DEFAULT_THRESHOLD) {

    private val blocks = lesson.blocks.associateBy { it.id }
    private val targetIndex = PhraseIndex.target(lesson)
    private val baseIndex = PhraseIndex.base(lesson)

    var current: Block = block(lesson.start)
        private set

    val finished: Boolean get() = current.isEnd

    fun block(id: String): Block = blocks[id] ?: error("bloco inexistente: $id")

    fun restart() { current = block(lesson.start) }

    /**
     * O usuário falou (ou digitou) no idioma estudado. Se reconhecer uma resposta do bloco atual,
     * avança a conversa.
     */
    fun answer(alternatives: List<String>): Outcome {
        if (finished) return Outcome.Finished
        val m = match(targetIndex, alternatives) ?: return Outcome.NotUnderstood(
            heard = alternatives.firstOrNull().orEmpty(),
            suggestions = current.replies,
        )
        val reply = current.replies[m.entry.replyIndex]
        current = block(reply.next)
        return Outcome.Accepted(reply, m.heard, m.score, current)
    }

    /**
     * Ajuda: o usuário disse em português o que queria responder. Não avança a conversa; devolve
     * a frase-modelo no idioma estudado para o usuário repetir.
     */
    fun translate(alternatives: List<String>): Outcome {
        if (finished) return Outcome.Finished
        val m = match(baseIndex, alternatives) ?: return Outcome.NotUnderstood(
            heard = alternatives.firstOrNull().orEmpty(),
            suggestions = current.replies,
        )
        return Outcome.Translated(current.replies[m.entry.replyIndex], m.heard, m.score)
    }

    private data class Match(val entry: PhraseIndex.Entry, val heard: String, val score: Double)

    private fun match(index: PhraseIndex, alternatives: List<String>): Match? {
        val heard = alternatives.map { it to Normalizer.normalize(it, index.language) }.filter { it.second.isNotEmpty() }
        // 1) acerto exato por busca binária, na ordem de confiança do reconhecedor
        for ((raw, norm) in heard) {
            index.findExact(current.id, norm)?.let { return Match(it, raw, 1.0) }
        }
        // 2) aproximado: só as frases do bloco atual (poucas), melhor pontuação geral
        val candidates = index.block(current.id)
        var best: Match? = null
        for ((raw, norm) in heard) for (e in candidates) {
            val s = Similarity.score(norm, e.phrase)
            if (best == null || s > best.score) best = Match(e, raw, s)
        }
        return best?.takeIf { it.score >= threshold }
    }

    companion object {
        /** Similaridade mínima para aceitar uma fala aproximada. Ajustar com testes reais no tablet. */
        const val DEFAULT_THRESHOLD = 0.75
    }
}

sealed interface Outcome {
    /** Resposta aceita; a conversa avançou para [next]. */
    data class Accepted(val reply: Reply, val heard: String, val score: Double, val next: Block) : Outcome
    /** Frase em português reconhecida; [reply] mostra o que dizer no idioma estudado. */
    data class Translated(val reply: Reply, val heard: String, val score: Double) : Outcome
    /** Nada parecido com as respostas do bloco atual. */
    data class NotUnderstood(val heard: String, val suggestions: List<Reply>) : Outcome
    /** A lição já terminou. */
    data object Finished : Outcome
}

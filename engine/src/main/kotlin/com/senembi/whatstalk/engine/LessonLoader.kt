package com.senembi.whatstalk.engine

import kotlinx.serialization.json.Json

/** Lê e valida lições e manifestos de pacote (JSON). */
object LessonLoader {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseLesson(text: String): Lesson = json.decodeFromString(Lesson.serializer(), text).also(::validate)

    fun parseManifest(text: String): PackManifest = json.decodeFromString(PackManifest.serializer(), text)

    /** Erros de estrutura do grafo. Lista vazia = lição válida. */
    fun problems(lesson: Lesson): List<String> {
        val out = ArrayList<String>()
        val ids = lesson.blocks.map { it.id }
        ids.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.forEach { out += "bloco repetido: $it" }
        val known = ids.toSet()
        if (lesson.start !in known) out += "start aponta para bloco inexistente: ${lesson.start}"
        for (b in lesson.blocks) for (r in b.replies) {
            if (r.next !in known) out += "bloco ${b.id}: resposta \"${r.say}\" aponta para bloco inexistente: ${r.next}"
            if (Normalizer.normalize(r.say, lesson.language).isEmpty()) out += "bloco ${b.id}: resposta sem texto"
        }
        // Todo bloco deve ser alcançável a partir do início.
        val seen = HashSet<String>()
        val stack = ArrayDeque(listOf(lesson.start))
        val byId = lesson.blocks.associateBy { it.id }
        while (stack.isNotEmpty()) {
            val id = stack.removeLast()
            if (!seen.add(id)) continue
            byId[id]?.replies?.forEach { stack.addLast(it.next) }
        }
        (known - seen).forEach { out += "bloco inalcançável: $it" }
        if (lesson.blocks.none { it.isEnd }) out += "a lição não tem bloco final (sem respostas)"
        return out
    }

    fun validate(lesson: Lesson) {
        val p = problems(lesson)
        require(p.isEmpty()) { "Lição ${lesson.id} inválida:\n" + p.joinToString("\n") }
    }
}

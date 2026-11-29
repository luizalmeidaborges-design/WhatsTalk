package com.senembi.whatstalk.engine

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EngineTest {

    private val packsDir = File(System.getProperty("packsDir"))
    private fun cafe() = LessonLoader.parseLesson(File(packsDir, "en/lesson-01-cafe.json").readText())

    @Test
    fun normalizaContracoesAcentosEPontuacao() {
        assertEquals("i would like a coffee please", Normalizer.normalize("I’d like a coffee, please!"))
        assertEquals("i am fine thank you and you", Normalizer.normalize("I'm fine, thank you. And you?"))
        assertEquals("um cafe por favor", Normalizer.normalize("Um café, por favor.", "pt-BR"))
        assertEquals("i can not go", Normalizer.normalize("I can't go"))
        assertEquals("small please", Normalizer.normalize("uh small please"))
    }

    @Test
    fun todasAsLicoesDosPacotesSaoValidas() {
        val packs = packsDir.listFiles { f -> File(f, "pack.json").exists() }.orEmpty()
        assertTrue(packs.isNotEmpty(), "nenhum pacote em $packsDir")
        for (p in packs) {
            val m = LessonLoader.parseManifest(File(p, "pack.json").readText())
            for (l in m.lessons) {
                val lesson = LessonLoader.parseLesson(File(p, l).readText())
                assertEquals(m.language, lesson.language, "idioma de $l diferente do pacote")
            }
        }
    }

    @Test
    fun indiceOrdenadoAchaExatoPorBuscaBinaria() {
        val idx = PhraseIndex.target(cafe())
        assertNotNull(idx.findExact("size", "medium please"))
        assertNull(idx.findExact("size", "i would like a coffee please"), "frase de outro bloco não pode casar")
        assertEquals(3 * 3 + 1, idx.block("size").size) // say + accept de cada resposta
        assertTrue(idx.block("end").isEmpty())
    }

    @Test
    fun conversaCompletaPeloCaminhoFeliz() {
        val s = DialogSession(cafe())
        assertEquals("greet", s.current.id)
        listOf(
            "I'm fine, thank you. And you?" to "order",
            "Can I have a coffee" to "size",
            "large" to "here",
            "to go please" to "pay",
            "card please" to "thanks",
            "thank you you too" to "end",
        ).forEach { (said, next) ->
            val o = s.answer(listOf(said))
            assertIs<Outcome.Accepted>(o, "\"$said\" não foi aceito no bloco ${s.current.id}")
            assertEquals(next, o.next.id)
        }
        assertTrue(s.finished)
        assertIs<Outcome.Finished>(s.answer(listOf("hello")))
    }

    @Test
    fun ramoAlternativoLevaAOutroBloco() {
        val s = DialogSession(cafe())
        val o = s.answer(listOf("I'm a little tired"))
        assertIs<Outcome.Accepted>(o)
        assertEquals("tired", o.next.id)
    }

    @Test
    fun aceitaFalaAproximadaEUsaHipotesesSeguintes() {
        val s = DialogSession(cafe())
        s.answer(listOf("fine thanks and you"))
        // reconhecedor errou uma letra ("coffe") e acrescentou palavras
        val o = s.answer(listOf("hello could i", "yes i would like a coffe please"))
        assertIs<Outcome.Accepted>(o)
        assertEquals("size", o.next.id)
        assertTrue(o.score < 1.0)
    }

    @Test
    fun recusaFalaSemRelacaoENaoAvanca() {
        val s = DialogSession(cafe())
        val o = s.answer(listOf("the weather is nice"))
        assertIs<Outcome.NotUnderstood>(o)
        assertEquals(2, o.suggestions.size)
        assertEquals("greet", s.current.id)
    }

    @Test
    fun ajudaEmPortuguesDevolveFraseEmInglesSemAvancar() {
        val s = DialogSession(cafe())
        s.answer(listOf("i'm fine thanks and you"))
        val o = s.translate(listOf("quero um chá"))
        assertIs<Outcome.Translated>(o)
        assertEquals("I'd like a tea, please.", o.reply.say)
        assertEquals("order", s.current.id)
    }

    @Test
    fun validacaoApontaBlocoInexistenteEInalcancavel() {
        val bad = cafe().let { l ->
            l.copy(blocks = l.blocks.map { b ->
                if (b.id == "pay") b.copy(replies = b.replies.map { it.copy(next = "nowhere") }) else b
            })
        }
        val p = LessonLoader.problems(bad)
        assertTrue(p.any { "nowhere" in it }, p.toString())
        assertTrue(p.any { "inalcançável: thanks" in it }, p.toString())
    }
}

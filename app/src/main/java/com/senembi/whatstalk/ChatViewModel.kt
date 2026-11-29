package com.senembi.whatstalk

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.senembi.whatstalk.engine.Block
import com.senembi.whatstalk.engine.DialogSession
import com.senembi.whatstalk.engine.LessonLoader
import com.senembi.whatstalk.engine.Outcome
import com.senembi.whatstalk.engine.Reply
import com.senembi.whatstalk.speech.SpeechInput
import com.senembi.whatstalk.speech.Voice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Item da conversa mostrado na tela. */
sealed interface ChatItem {
    val id: Long

    /** Fala do contato (idioma estudado + tradução). */
    data class Contact(override val id: Long, val text: String, val pt: String?, val audio: String?) : ChatItem

    /** Fala do usuário. [ok] = resposta aceita; [help] = fala em português pedindo ajuda. */
    data class User(override val id: Long, val text: String, val ok: Boolean, val help: Boolean, val score: Double?) : ChatItem

    /** O app ensinando o que dizer (resposta à ajuda em português). */
    data class Tutor(override val id: Long, val say: String, val pt: String?, val audio: String?) : ChatItem

    /** Aviso do app (erro de reconhecimento, fim da lição...). */
    data class Notice(override val id: Long, val text: String) : ChatItem
}

class ChatViewModel(app: Application) : AndroidViewModel(app) {

    /** Pacote embutido no app (assets/packs/en). Pacotes extras virão pelo Play Asset Delivery. */
    private val packDir = "packs/en"

    val speech = SpeechInput(app)
    private val voice = Voice(app)

    val session: DialogSession
    val items = mutableStateListOf<ChatItem>()

    /** Mostra o painel com as respostas possíveis do bloco atual. */
    var showSuggestions by mutableStateOf(false)
    /** Contato está "digitando" (pausa curta antes da resposta). */
    var typing by mutableStateOf(false)
        private set
    /** Bloco atual, observável pela tela. */
    var current by mutableStateOf<Block?>(null)
        private set

    private var nextId = 0L

    init {
        val assets = app.assets
        val manifest = LessonLoader.parseManifest(assets.open("$packDir/pack.json").bufferedReader().use { it.readText() })
        val lessonText = assets.open("$packDir/${manifest.lessons.first()}").bufferedReader().use { it.readText() }
        session = DialogSession(LessonLoader.parseLesson(lessonText))
        startConversation()
    }

    val lesson get() = session.lesson

    fun restart() {
        voice.stop()
        speech.stop()
        items.clear()
        session.restart()
        startConversation()
    }

    private fun startConversation() {
        showSuggestions = false
        viewModelScope.launch { contactSays(session.current, pause = 400) }
    }

    /** Microfone principal: fala no idioma estudado. */
    fun listenTarget() = listen(lesson.language, help = false)

    /** Botão de ajuda: o usuário diz em português o que quer responder. */
    fun listenHelp() = listen(lesson.base, help = true)

    fun stopListening() = speech.stopListening()

    private fun listen(language: String, help: Boolean) {
        if (session.finished || typing) return
        voice.stop() // não deixar o reconhecedor ouvir a voz do contato
        speech.start(
            language = language,
            onResult = { alts -> if (help) onHelp(alts) else onAnswer(alts) },
            onFail = { msg -> add(ChatItem.Notice(id(), msg)) },
        )
    }

    /** Resposta digitada (alternativa ao microfone; útil no emulador). */
    fun typed(text: String, help: Boolean = false) {
        if (text.isBlank() || session.finished || typing) return
        if (help) onHelp(listOf(text)) else onAnswer(listOf(text))
    }

    private fun onAnswer(alternatives: List<String>) {
        when (val o = session.answer(alternatives)) {
            is Outcome.Accepted -> {
                add(ChatItem.User(id(), o.heard, ok = true, help = false, score = o.score))
                showSuggestions = false
                viewModelScope.launch { contactSays(o.next) }
            }
            is Outcome.NotUnderstood -> {
                add(ChatItem.User(id(), o.heard, ok = false, help = false, score = null))
                add(ChatItem.Notice(id(), "Não reconheci essa resposta. Veja abaixo o que você pode dizer."))
                showSuggestions = true
            }
            else -> Unit
        }
    }

    private fun onHelp(alternatives: List<String>) {
        when (val o = session.translate(alternatives)) {
            is Outcome.Translated -> {
                add(ChatItem.User(id(), o.heard, ok = true, help = true, score = o.score))
                add(ChatItem.Tutor(id(), o.reply.say, o.reply.pt, o.reply.audio))
                speakReply(o.reply)
            }
            is Outcome.NotUnderstood -> {
                add(ChatItem.User(id(), o.heard, ok = false, help = true, score = null))
                add(ChatItem.Notice(id(), "Essa frase não faz parte desta conversa. Veja as opções abaixo."))
                showSuggestions = true
            }
            else -> Unit
        }
    }

    private suspend fun contactSays(block: Block, pause: Long = 900) {
        typing = true
        delay(pause)
        typing = false
        current = block
        add(ChatItem.Contact(id(), block.say.text, block.say.pt, block.say.audio))
        voice.say(block.say.text, lesson.language, block.say.audio?.let { "$packDir/$it" })
        if (block.isEnd) add(ChatItem.Notice(id(), "Lição concluída! Toque em Recomeçar para praticar de novo."))
    }

    fun speakContact(item: ChatItem.Contact, slow: Boolean = false) =
        voice.say(item.text, lesson.language, item.audio?.let { "$packDir/$it" }, slow)

    fun speakTutor(item: ChatItem.Tutor, slow: Boolean = false) =
        voice.say(item.say, lesson.language, item.audio?.let { "$packDir/$it" }, slow)

    fun speakReply(reply: Reply, slow: Boolean = false) =
        voice.say(reply.say, lesson.language, reply.audio?.let { "$packDir/$it" }, slow)

    private fun add(item: ChatItem) { items += item }
    private fun id() = nextId++

    override fun onCleared() {
        speech.stop()
        voice.shutdown()
    }
}

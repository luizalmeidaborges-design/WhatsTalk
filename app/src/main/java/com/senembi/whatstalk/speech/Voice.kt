package com.senembi.whatstalk.speech

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voz do contato e das frases-modelo.
 *
 * Se a fala tem áudio gravado no pacote (Opus), toca o arquivo. Senão usa a voz do sistema (TTS)
 * como substituta provisória, até os pacotes terem áudio gravado. Não há geração de texto:
 * a voz só lê frases escritas no pacote.
 */
class Voice(private val context: Context) {

    private var ready = false
    private var pending: (() -> Unit)? = null
    private var player: MediaPlayer? = null

    private val tts: TextToSpeech = TextToSpeech(context) { status ->
        ready = status == TextToSpeech.SUCCESS
        if (ready) pending?.invoke()
        pending = null
    }

    /**
     * @param assetPath caminho do áudio dentro de assets/ (ex.: "packs/en/audio/greet.opus"), ou nulo.
     * @param slow fala mais devagar (botão de repetir devagar).
     */
    fun say(text: String, language: String, assetPath: String? = null, slow: Boolean = false) {
        stop()
        if (assetPath != null && playAsset(assetPath)) return
        val action = {
            tts.language = Locale.forLanguageTag(language)
            tts.setSpeechRate(if (slow) 0.7f else 0.95f)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "wt")
            Unit
        }
        if (ready) action() else pending = action
    }

    private fun playAsset(path: String): Boolean = try {
        context.assets.openFd(path).use { fd ->
            player = MediaPlayer().apply {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                setOnCompletionListener { it.release(); if (player === it) player = null }
                prepare()
                start()
            }
        }
        true
    } catch (e: Exception) {
        false
    }

    fun stop() {
        if (ready) tts.stop()
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }

    fun shutdown() {
        stop()
        tts.shutdown()
    }
}

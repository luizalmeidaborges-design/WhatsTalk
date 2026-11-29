package com.senembi.whatstalk.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Reconhecimento de fala do Android, preferindo o modo offline.
 *
 * - Android 12+ com reconhecedor no aparelho disponível: [SpeechRecognizer.createOnDeviceSpeechRecognizer]
 *   (o áudio não sai do aparelho).
 * - Caso contrário (ou se o pacote de idioma offline faltar): reconhecedor padrão com
 *   EXTRA_PREFER_OFFLINE. Nesse caso o serviço do sistema PODE usar a rede; o app não envia o áudio.
 *
 * Deve ser usado na thread principal. Devolve até 5 hipóteses, da mais para a menos provável.
 */
class SpeechInput(private val context: Context) {

    var listening by mutableStateOf(false)
        private set
    /** Texto parcial enquanto o usuário fala. */
    var partial by mutableStateOf("")
        private set
    /** Nível de áudio normalizado 0..1 (animação do botão). */
    var level by mutableFloatStateOf(0f)
        private set
    /** Verdadeiro quando o reconhecedor em uso roda 100% no aparelho. */
    var onDevice by mutableStateOf(false)
        private set

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    private var recognizer: SpeechRecognizer? = null
    private var forceDefault = false

    fun start(language: String, onResult: (List<String>) -> Unit, onFail: (String) -> Unit) {
        stop()
        val useOnDevice = !forceDefault && Build.VERSION.SDK_INT >= 31 &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        val r = if (useOnDevice && Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        else SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        onDevice = useOnDevice
        partial = ""
        level = 0f

        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { level = 0f }
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let { partial = it }
            }

            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                finish()
                if (list.isEmpty()) onFail("Não ouvi nada. Toque no microfone e fale de novo.")
                else onResult(list)
            }

            override fun onError(error: Int) {
                finish()
                // 12 = ERROR_LANGUAGE_NOT_SUPPORTED, 13 = ERROR_LANGUAGE_UNAVAILABLE (API 31):
                // o pacote offline do idioma não está instalado. Tenta uma vez o reconhecedor padrão.
                if (useOnDevice && (error == 12 || error == 13)) {
                    forceDefault = true
                    start(language, onResult, onFail)
                    return
                }
                onFail(message(error))
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        listening = true
        r.startListening(intent)
    }

    /** Para de ouvir e processa o que já foi dito. */
    fun stopListening() { recognizer?.stopListening() }

    /** Cancela e libera o reconhecedor. */
    fun stop() {
        recognizer?.let { it.cancel(); it.destroy() }
        recognizer = null
        listening = false
        level = 0f
    }

    private fun finish() {
        listening = false
        level = 0f
        // Libera o reconhecedor depois do callback (destruir dentro dele é seguro no Android).
        recognizer?.destroy()
        recognizer = null
    }

    private fun message(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Não entendi a fala. Toque no microfone e tente de novo."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permita o uso do microfone para conversar."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "O reconhecedor pediu internet. Instale o reconhecimento offline do idioma nas configurações do Android."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "O reconhecedor está ocupado. Tente de novo."
        SpeechRecognizer.ERROR_AUDIO -> "Erro ao gravar o áudio."
        12, 13 -> "Idioma indisponível no reconhecedor. Instale o pacote offline do idioma nas configurações do Android."
        else -> "Erro no reconhecimento de fala (código $error)."
    }
}

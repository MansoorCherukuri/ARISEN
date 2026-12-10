package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceController"

object VoicePulseBus {
    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    fun setSpeaking(active: Boolean) {
        _isVoiceActive.value = active
        _amplitude.value = if (active) 0.72f else 0f
    }

    fun setMicAmplitude(normalized: Float) {
        val clamped = normalized.coerceIn(0f, 1f)
        _isVoiceActive.value = clamped > 0.02f
        _amplitude.value = clamped
    }

    fun reset() {
        _isVoiceActive.value = false
        _amplitude.value = 0f
    }
}

class VoiceController(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var released = false
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        mainHandler.post {
            if (!released && tts == null) {
                tts = TextToSpeech(appContext, this).apply {
                    setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            VoicePulseBus.setSpeaking(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            VoicePulseBus.setSpeaking(false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            VoicePulseBus.setSpeaking(false)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            VoicePulseBus.setSpeaking(false)
                        }
                    })
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setLanguage(Locale("en", "IN"))
        } else {
            Log.w(TAG, "TextToSpeech init failed with status=$status")
        }
    }

    fun speak(
        text: String,
        languageTag: String = "en-IN",
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
    ) {
        if (!ttsReady || text.isBlank()) return
        val locale = Locale.forLanguageTag(languageTag)
        val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts?.language = locale
        } else {
            tts?.language = Locale("en", "IN")
        }
        tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
        val cleanText = text.replace(Regex("[*#`_]"), " ").take(3500)
        VoicePulseBus.setSpeaking(true)
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "ai_block_utterance")
    }

    fun stopSpeaking() {
        tts?.stop()
        VoicePulseBus.setSpeaking(false)
    }

    fun startListening(
        languageTag: String = "en-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    VoicePulseBus.setMicAmplitude(0.3f)
                }

                override fun onBeginningOfSpeech() {
                    VoicePulseBus.setMicAmplitude(0.55f)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val norm = ((rmsdB + 2f) / 12f).coerceIn(0.15f, 1f)
                    VoicePulseBus.setMicAmplitude(norm)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    VoicePulseBus.setMicAmplitude(0f)
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}

                override fun onError(error: Int) {
                    VoicePulseBus.reset()
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected; try speaking clearly"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed"
                        else -> "Voice input error ($error)"
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    VoicePulseBus.reset()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty()
                    if (best.isNotBlank()) onResult(best) else onError("Could not recognize speech")
                }
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        VoicePulseBus.reset()
    }

    fun release() {
        released = true
        VoicePulseBus.reset()
        mainHandler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}

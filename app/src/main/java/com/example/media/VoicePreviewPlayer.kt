package com.example.media

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.VoicePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Real on-device Text-to-Speech voiceover preview controller.
 * Standard Android API — requires no cloud credentials or permissions.
 */
class VoicePreviewPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val localeResult = tts?.setLanguage(Locale.US)
                    isInitialized = localeResult != TextToSpeech.LANG_MISSING_DATA &&
                        localeResult != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _statusMessage.value = "Could not play voice preview on this device."
                        }
                    })
                } else {
                    Log.w("VoicePreviewPlayer", "TextToSpeech init returned status=$status")
                    isInitialized = false
                }
            }
        } catch (e: Exception) {
            Log.e("VoicePreviewPlayer", "Failed to initialize TextToSpeech", e)
            isInitialized = false
        }
    }

    fun speak(text: String, preset: VoicePreset): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            _statusMessage.value = "Enter a voiceover script first."
            return false
        }
        val engine = tts
        if (engine == null || !isInitialized) {
            _statusMessage.value = "Device voice engine is still warming up or unavailable."
            return false
        }
        engine.setPitch(preset.pitch)
        engine.setSpeechRate(preset.speechRate)
        val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (result == TextToSpeech.SUCCESS) {
            _isSpeaking.value = true
            _statusMessage.value = null
            return true
        } else {
            _statusMessage.value = "Voice preview could not start."
            return false
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}

package com.tafkeek.keyboard.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

class VoiceInputController(
    private val context: Context,
    private val onStateChanged: (isListening: Boolean, status: String) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onPermissionMissing: () -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    var isListening: Boolean = false
        private set

    fun toggleListening(languageTag: String) {
        if (isListening) {
            stopListening()
        } else {
            startListening(languageTag)
        }
    }

    fun startListening(languageTag: String) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onPermissionMissing()
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("خدمة التعرف على الصوت غير متوفرة على هذا الجهاز")
            return
        }

        destroy()
        val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = speechRecognizer

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                onStateChanged(true, "🎙️ تكلّم الآن...")
            }

            override fun onBeginningOfSpeech() {
                onStateChanged(true, "🎙️ جاري التقاط الصوت...")
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                onStateChanged(true, "⏳ جاري تحويل الصوت...")
            }

            override fun onError(error: Int) {
                isListening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "خطأ في تسجيل الصوت"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        onPermissionMissing()
                        "يجب منح إذن الميكروفون أولاً"
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تحقق من اتصال الإنترنت"
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التعرف على الكلام، حاول مجدداً"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم أسمع صوتاً"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "الميكروفون مشغول حالياً"
                    else -> "تعذّر التعرف على الصوت ($error)"
                }
                onStateChanged(false, msg)
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                onStateChanged(false, "")
                if (best.isNotEmpty()) {
                    onFinalResult(best)
                } else {
                    onError("لم يتم التقاط نص واضح")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotEmpty()) {
                    onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        isListening = true
        onStateChanged(true, "🎙️ جاري تجهيز المايك...")
        speechRecognizer.startListening(intent)
    }

    fun stopListening() {
        isListening = false
        runCatching { recognizer?.stopListening() }
        onStateChanged(false, "")
    }

    fun cancel() {
        isListening = false
        runCatching { recognizer?.cancel() }
        onStateChanged(false, "")
    }

    fun destroy() {
        isListening = false
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}

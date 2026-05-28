package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class SpeechToTextHelper(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState

    fun startListening(onResult: (String) -> Unit) {
        mainHandler.post {
            try {
                val available = try {
                    SpeechRecognizer.isRecognitionAvailable(context)
                } catch (e: Throwable) {
                    false
                }
                
                if (!available) {
                    _errorState.value = "Speech recognition is not available on this device"
                    return@post
                }

                try {
                    speechRecognizer?.destroy()
                } catch (e: Throwable) {
                    Log.e("STT", "Error destroying old speechRecognizer", e)
                }
                
                _errorState.value = null
                _isListening.value = true

                val recognizer = try {
                    SpeechRecognizer.createSpeechRecognizer(context)
                } catch (e: Throwable) {
                    Log.e("STT", "Error creating SpeechRecognizer", e)
                    _errorState.value = "Speech recognizer initialization failed: ${e.localizedMessage}"
                    _isListening.value = false
                    null
                }

                if (recognizer == null) {
                    return@post
                }

                speechRecognizer = recognizer.apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            Log.d("STT", "Ready for speech")
                        }
                        override fun onBeginningOfSpeech() {
                            Log.d("STT", "Beginning of speech")
                        }
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            _isListening.value = false
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            val errorMessage = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                SpeechRecognizer.ERROR_CLIENT -> "Client-side connection error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission denied"
                                SpeechRecognizer.ERROR_NETWORK -> "Network issue"
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timed out"
                                SpeechRecognizer.ERROR_NO_MATCH -> "No match (try speaking clearly)"
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy"
                                SpeechRecognizer.ERROR_SERVER -> "Server-side issue"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input received"
                                else -> "Unknown recording issue"
                            }
                            Log.e("STT", "Error: $error - $errorMessage")
                            _errorState.value = errorMessage
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val decoded = matches?.firstOrNull() ?: ""
                            Log.d("STT", "Result decoded: '$decoded'")
                            
                            mainHandler.post {
                                if (decoded.isNotBlank()) {
                                    onResult(decoded)
                                }
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                try {
                    speechRecognizer?.startListening(intent)
                } catch (e: Throwable) {
                    Log.e("STT", "Error starting listening", e)
                    _errorState.value = "Failed to start recording: ${e.localizedMessage}"
                    _isListening.value = false
                }
            } catch (e: Throwable) {
                _isListening.value = false
                _errorState.value = "Failed to launch: ${e.localizedMessage}"
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e("STT", "Stop listening err: ${e.message}")
            }
            _isListening.value = false
        }
    }

    fun destroy() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (e: Exception) {
                Log.e("STT", "Destroy voice recognizer error: ${e.message}")
            }
            speechRecognizer = null
            _isListening.value = false
        }
    }
}

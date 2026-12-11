package com.riyas.thingsrio

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.LifecycleCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class VoiceManager(
    private val context: Context,
    private val scope: LifecycleCoroutineScope,
    private val onSpeakStart: () -> Unit,
    private val onSpeakDone: () -> Unit,
    private val onSpeakError: (String) -> Unit,
    private val onListenStart: () -> Unit,
    private val onListenLevel: (Float) -> Unit,
    private val onListenResult: (String) -> Unit,
    private val onListenError: (String) -> Unit,
    private val onListenEnd: () -> Unit,
) {
    private val geminiTtsClient = GeminiTtsClient(context)
    private var geminiApiKey = ""
    private var geminiVoice = GeminiTtsClient.DEFAULT_VOICE
    private var recognizer: SpeechRecognizer? = null
    private var speechJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioFile: File? = null
    private var speechGeneration = 0

    fun configureGeminiTts(apiKey: String, voice: String) {
        geminiApiKey = apiKey
        geminiVoice = voice
    }

    fun speak(text: String, summarizeLong: Boolean = true) {
        if (text.isBlank()) return
        val spokenText = if (summarizeLong) {
            SpeechFormatter.formatForSpeech(text)
        } else {
            SpeechFormatter.cleanMarkdown(text)
        }
        if (spokenText.isBlank()) return

        stopSpeaking()
        val generation = speechGeneration
        speechJob = scope.launch {
            try {
                val file = geminiTtsClient.synthesize(
                    text = spokenText,
                    apiKey = geminiApiKey,
                    voice = geminiVoice,
                    generation = generation,
                )
                if (generation == speechGeneration) {
                    playAudioFile(file, generation)
                } else {
                    file.delete()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (generation == speechGeneration) {
                    finishSpeech(generation, error.message ?: "Gemini voice generation failed.")
                }
            }
        }
    }

    private fun releaseAudioPlayer() {
        mediaPlayer?.release()
        mediaPlayer = null
        audioFile?.delete()
        audioFile = null
    }

    private fun playAudioFile(file: File, generation: Int) {
        audioFile = file
        val player = MediaPlayer()
        mediaPlayer = player
        try {
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener {
                if (generation == speechGeneration) {
                    onSpeakStart()
                    it.start()
                }
            }
            player.setOnCompletionListener {
                if (generation == speechGeneration) finishSpeech(generation)
            }
            player.setOnErrorListener { _, _, _ ->
                if (generation == speechGeneration) {
                    finishSpeech(generation, "Gemini voice audio could not be played.")
                }
                true
            }
            player.prepareAsync()
        } catch (error: Exception) {
            finishSpeech(generation, "Gemini voice audio could not be played: ${error.message ?: "unknown error"}")
        }
    }

    private fun finishSpeech(generation: Int, errorMessage: String? = null) {
        if (generation != speechGeneration) return
        releaseAudioPlayer()
        speechJob = null
        if (errorMessage != null) onSpeakError(errorMessage)
        onSpeakDone()
    }

    fun stopSpeaking() {
        speechGeneration++
        speechJob?.cancel()
        speechJob = null
        mediaPlayer?.setOnPreparedListener(null)
        mediaPlayer?.setOnCompletionListener(null)
        mediaPlayer?.setOnErrorListener(null)
        releaseAudioPlayer()
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onListenError("Speech recognition not available on this device.")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListenStart()
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) = onListenLevel(rmsdB)
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() = onListenEnd()
                override fun onError(error: Int) {
                    onListenError(describeError(error))
                    onListenEnd()
                }
                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!text.isNullOrBlank()) onListenResult(text)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            val languageTag = if (Locale.getDefault().language == "ta") "ta-IN" else "en-IN"
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer?.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun destroy() {
        stopSpeaking()
        recognizer?.destroy()
    }

    private fun describeError(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try again."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed."
        SpeechRecognizer.ERROR_NETWORK -> "Network error during recognition."
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        else -> "Voice recognition error ($error)."
    }
}

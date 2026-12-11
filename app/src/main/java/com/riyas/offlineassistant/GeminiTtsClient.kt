package com.riyas.thingsrio

import android.content.Context
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class GeminiTtsClient(private val context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    suspend fun synthesize(text: String, apiKey: String, voice: String, generation: Int): File =
        withContext(Dispatchers.IO) {
            require(text.isNotBlank()) { "There is no text to speak." }
            require(apiKey.isNotBlank()) {
                "Add a Gemini API key in AI settings to use Gemini voice."
            }
            require(GeminiTtsProtocol.isSupportedVoice(voice)) {
                "Select a supported Gemini voice in AI settings."
            }

            val request = Request.Builder()
                .url(TTS_URL)
                .header("x-goog-api-key", apiKey)
                .header("Content-Type", "application/json")
                .post(GeminiTtsProtocol.buildRequestBody(text, voice).toRequestBody("application/json".toMediaType()))
                .build()

            val audioBytes = http.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()
                    ?: throw IllegalStateException("Gemini TTS returned an empty response.")
                if (!response.isSuccessful) {
                    val message = apiErrorMessage(responseBody)
                    throw IllegalStateException(
                        "Gemini TTS request failed (HTTP ${response.code})" +
                            if (message.isNullOrBlank()) "." else ": $message",
                    )
                }
                GeminiTtsProtocol.decodeAudioResponse(responseBody)
            }

            check(GeminiTtsProtocol.hasWaveHeader(audioBytes)) {
                "Gemini TTS returned audio in an unsupported format."
            }
            val output = File(context.cacheDir, "gemini_tts_${generation}_${System.nanoTime()}.wav")
            output.writeBytes(audioBytes)
            output
        }

    private fun apiErrorMessage(responseBody: String): String? =
        runCatching {
            JsonParser.parseString(responseBody).asJsonObject
                .getAsJsonObject("error")
                ?.get("message")
                ?.asString
        }.getOrNull()

    companion object {
        const val DEFAULT_VOICE = "Kore"
        private const val TTS_URL = "https://generativelanguage.googleapis.com/v1beta/interactions"
    }
}

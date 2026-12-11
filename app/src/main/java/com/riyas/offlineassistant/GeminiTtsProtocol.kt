package com.riyas.thingsrio

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Base64

internal object GeminiTtsProtocol {
    private const val MODEL = "gemini-3.8-flash-tts"
    val availableVoices = listOf(
        "Zephyr — Bright" to "Zephyr",
        "Puck — Upbeat" to "Puck",
        "Charon — Informative" to "Charon",
        "Kore — Firm" to "Kore",
        "Fenrir — Excitable" to "Fenrir",
        "Leda — Youthful" to "Leda",
        "Orus — Firm" to "Orus",
        "Aoede — Breezy" to "Aoede",
        "Callirrhoe — Easy-going" to "Callirrhoe",
        "Autonoe — Bright" to "Autonoe",
        "Enceladus — Breathy" to "Enceladus",
        "Iapetus — Clear" to "Iapetus",
        "Umbriel — Easy-going" to "Umbriel",
        "Algieba — Smooth" to "Algieba",
        "Despina — Smooth" to "Despina",
        "Erinome — Clear" to "Erinome",
        "Algenib — Gravelly" to "Algenib",
        "Rasalgethi — Informative" to "Rasalgethi",
        "Laomedeia — Upbeat" to "Laomedeia",
        "Achernar — Soft" to "Achernar",
        "Alnilam — Firm" to "Alnilam",
        "Schedar — Even" to "Schedar",
        "Gacrux — Mature" to "Gacrux",
        "Pulcherrima — Forward" to "Pulcherrima",
        "Achird — Friendly" to "Achird",
        "Zubenelgenubi — Casual" to "Zubenelgenubi",
        "Vindemiatrix — Gentle" to "Vindemiatrix",
        "Sadachbia — Lively" to "Sadachbia",
        "Sadaltager — Knowledgeable" to "Sadaltager",
        "Sulafat — Warm" to "Sulafat",
    )

    private val voices = availableVoices.mapTo(mutableSetOf()) { it.second }

    fun isSupportedVoice(voice: String): Boolean = voice in voices

    fun buildRequestBody(text: String, voice: String): String =
        JsonObject().apply {
            addProperty("model", MODEL)
            add("input", com.google.gson.JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("type", "user_input")
                    add("content", com.google.gson.JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("type", "text")
                            addProperty("text", text)
                        })
                    })
                })
            })
            add("response_format", JsonObject().apply { addProperty("type", "audio") })
            add("generation_config", JsonObject().apply {
                add("speech_config", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply { addProperty("voice", voice) })
                })
            })
        }.toString()

    fun decodeAudioResponse(responseBody: String): ByteArray {
        val root = try {
            JsonParser.parseString(responseBody).asJsonObject
        } catch (error: Exception) {
            throw IllegalStateException("Gemini TTS returned invalid JSON.", error)
        }

        val encodedAudio = root.getAsJsonArray("steps")
            ?.asSequence()
            ?.filter { it.isJsonObject && it.asJsonObject.get("type")?.asString == "model_output" }
            ?.flatMap { step ->
                step.asJsonObject.getAsJsonArray("content")?.asSequence().orEmpty()
            }
            ?.firstOrNull {
                it.isJsonObject &&
                    it.asJsonObject.get("type")?.asString == "audio" &&
                    it.asJsonObject.get("data")?.asString?.isNotBlank() == true
            }
            ?.asJsonObject
            ?.get("data")
            ?.asString
            ?: root.getAsJsonObject("output_audio")?.get("data")?.asString
            ?: throw IllegalStateException("Gemini TTS response did not contain audio.")

        return try {
            Base64.getDecoder().decode(encodedAudio)
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException("Gemini TTS returned invalid audio data.", error)
        }
    }

    fun hasWaveHeader(audio: ByteArray): Boolean =
        audio.size > 44 &&
            audio[0] == 'R'.code.toByte() &&
            audio[1] == 'I'.code.toByte() &&
            audio[2] == 'F'.code.toByte() &&
            audio[3] == 'F'.code.toByte() &&
            audio[8] == 'W'.code.toByte() &&
            audio[9] == 'A'.code.toByte() &&
            audio[10] == 'V'.code.toByte() &&
            audio[11] == 'E'.code.toByte()
}

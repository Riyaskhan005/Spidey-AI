package com.riyas.thingsrio

import com.google.gson.JsonParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class GeminiTtsProtocolTest {

    @Test
    fun requestUsesSelectedGeminiVoiceAndSpeechText() {
        val request = JsonParser.parseString(
            GeminiTtsProtocol.buildRequestBody("வணக்கம்", "Kore"),
        ).asJsonObject

        assertEquals("gemini-3.8-flash-tts", request.get("model").asString)
        assertEquals("audio", request.getAsJsonObject("response_format").get("type").asString)
        assertEquals(
            "வணக்கம்",
            request.getAsJsonArray("input")[0].asJsonObject
                .getAsJsonArray("content")[0].asJsonObject.get("text").asString,
        )
        assertEquals(
            "Kore",
            request.getAsJsonObject("generation_config").getAsJsonArray("speech_config")[0]
                .asJsonObject.get("voice").asString,
        )
    }

    @Test
    fun decodesAudioFromGeminiInteractionResponse() {
        val wav = ByteArray(48)
        "RIFF".toByteArray().copyInto(wav, 0)
        "WAVE".toByteArray().copyInto(wav, 8)
        val encoded = Base64.getEncoder().encodeToString(wav)
        val response = """{"steps":[{"type":"model_output","content":[{"type":"audio","data":"$encoded"}]}]}"""

        assertArrayEquals(wav, GeminiTtsProtocol.decodeAudioResponse(response))
        assertTrue(GeminiTtsProtocol.hasWaveHeader(wav))
    }

    @Test
    fun rejectsUnsupportedVoiceNames() {
        assertTrue(GeminiTtsProtocol.isSupportedVoice("Kore"))
        assertFalse(GeminiTtsProtocol.isSupportedVoice("not-a-gemini-voice"))
    }
}

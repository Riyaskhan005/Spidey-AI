package com.riyas.rio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class AssistantResponseTest {

    @Test
    fun parsesFullDisplayTextAndConciseSpeechText() {
        val response = AssistantResponse.fromJson(
            """{"display_text":"## Details\nFull explanation with examples.","speak_text":"Here is the short version."}"""
        )

        assertEquals("## Details\nFull explanation with examples.", response.displayText)
        assertEquals("Here is the short version.", response.speakText)
    }

    @Test
    fun rejectsResponseMissingSpeechText() {
        assertThrows(GrokApiException::class.java) {
            AssistantResponse.fromJson("""{"display_text":"Full explanation."}""")
        }
    }

    @Test
    fun extractsSpeechTextAcrossStreamChunksAndDecodesEscapes() {
        val parser = JsonStringFieldStreamParser("speak_text")

        assertNull(parser.append("""{"speak_"""))
        assertNull(parser.append("""text":"Hello """))
        assertEquals("Hello ", parser.partialValue())
        assertEquals(
            "Hello \"RIO\"\nthere",
            parser.append("""\"RIO\"\nthere","display_text":"Full answer"}"""),
        )
    }
}

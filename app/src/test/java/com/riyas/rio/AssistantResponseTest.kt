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
        assertEquals(PhoneAction.NONE, response.phoneAction)
    }

    @Test
    fun parsesPhoneActionAndMapsItToAnExistingLocalCommand() {
        val response = AssistantResponse.fromJson(
            """{"device_action":"OPEN_APP","device_action_argument":"YouTube","speak_text":"Opening YouTube.","display_text":"Opening YouTube."}"""
        )

        assertEquals(PhoneAction.OPEN_APP, response.phoneAction)
        assertEquals("YouTube", response.phoneActionArgument)
        assertEquals("open YouTube", response.phoneAction.toCommandText(response.phoneActionArgument))
    }

    @Test
    fun rejectsUnsupportedPhoneActionsAndMissingRequiredArguments() {
        assertThrows(GrokApiException::class.java) {
            AssistantResponse.fromJson(
                """{"device_action":"DELETE_ALL_DATA","device_action_argument":"","speak_text":"Done.","display_text":"Done."}"""
            )
        }
        assertThrows(GrokApiException::class.java) {
            AssistantResponse.fromJson(
                """{"device_action":"CALL_CONTACT","device_action_argument":"","speak_text":"Calling.","display_text":"Calling."}"""
            )
        }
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

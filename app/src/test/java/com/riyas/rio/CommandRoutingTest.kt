package com.riyas.rio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandRoutingTest {

    @Test
    fun currentLocationPhrasesStayLocalLocationRequests() {
        listOf(
            "Where am I?",
            "Where am I living now?",
            "Where am I right now",
            "What is my current location?",
            "What's my location"
        ).forEach { phrase ->
            assertTrue("Expected location intent for: $phrase", CommandHandler.isCurrentLocationRequest(phrase))
        }

        assertFalse(CommandHandler.isCurrentLocationRequest("Open Google Maps"))
        assertFalse(CommandHandler.isCurrentLocationRequest("Where should I go today?"))
    }

    @Test
    fun callNameExtractionRemovesSpeakerInstruction() {
        assertEquals(
            "Jasim",
            ContactCallHandler.extractCallTarget("Can you call Jasim, put it on the speaker?")
        )
        assertEquals("Asim", ContactCallHandler.extractCallTarget("Call Asim"))
    }

    @Test
    fun normalizesWakeWordPolitePhrasingAndVoicePunctuation() {
        assertEquals(
            "open YouTube",
            CommandHandler.normalizeCommandText("Hey R.I.O, could you please open YouTube?")
        )
        assertEquals(
            "turn the flashlight on",
            CommandHandler.normalizeCommandText("Hi Rio, please turn the flashlight on!")
        )
        assertTrue(CommandHandler.isCurrentLocationRequest("Hey R.I.O, where am I?"))
    }
}

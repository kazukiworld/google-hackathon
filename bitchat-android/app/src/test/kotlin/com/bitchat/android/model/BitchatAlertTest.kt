package com.bitchat.android.model

import org.junit.Assert.*
import org.junit.Test

class BitchatAlertTest {

    @Test
    fun testSerializationAndDeserialization() {
        val payload = BitchatAlertPayload(
            disasterType = "fire",
            message = "I am on fireee!!",
            latitude = 40.7128,
            longitude = -74.0060,
            locationName = "New York City",
            severity = "critical"
        )

        val json = payload.toJson()
        assertNotNull(json)
        assertTrue(json.contains("\"isBitchatAlert\":true"))
        assertTrue(json.contains("\"disasterType\":\"fire\""))
        assertTrue(json.contains("\"message\":\"I am on fireee!!\""))

        val parsed = BitchatAlertPayload.fromJson(json)
        assertNotNull(parsed)
        assertEquals("fire", parsed?.disasterType)
        assertEquals("I am on fireee!!", parsed?.message)
        assertEquals(40.7128, parsed?.latitude ?: 0.0, 0.0001)
        assertEquals(-74.0060, parsed?.longitude ?: 0.0, 0.0001)
        assertEquals("New York City", parsed?.locationName)
        assertEquals("critical", parsed?.severity)
        assertTrue(parsed?.isBitchatAlert == true)
    }

    @Test
    fun testInvalidJsonParsing() {
        val invalidJson = "{ \"something\": \"else\" }"
        val parsed = BitchatAlertPayload.fromJson(invalidJson)
        assertNull(parsed)

        val notJson = "I am on fireee!!"
        val parsedNotJson = BitchatAlertPayload.fromJson(notJson)
        assertNull(parsedNotJson)
    }
}

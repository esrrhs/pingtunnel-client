package com.esrrhs.pingtunnel.client.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePackManagerTest {

    @Test
    fun parse_structuredJsonWithRtlAndMetadata() {
        val json = """
            {
              "name": "Example Pack",
              "rtl": true,
              "strings": {
                "app_name": "PingTunnel Custom",
                "action_save": "Save"
              }
            }
        """.trimIndent()
        val pack = LanguagePackManager.parse(json)
        assertEquals("Example Pack", pack.name)
        assertTrue(pack.rtl)
        assertEquals("PingTunnel Custom", pack.strings["app_name"])
        assertEquals("Save", pack.strings["action_save"])
    }

    @Test
    fun parse_flatJsonMap() {
        val json = """
            {
              "app_name": "PingTunnel Alt",
              "action_back": "Back"
            }
        """.trimIndent()
        val pack = LanguagePackManager.parse(json)
        assertEquals("Custom Language", pack.name)
        assertFalse(pack.rtl)
        assertEquals(2, pack.strings.size)
        assertEquals("Back", pack.strings["action_back"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsInvalidJson() {
        LanguagePackManager.parse("{bad json")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsEmptyObject() {
        LanguagePackManager.parse("{}")
    }

    @Test
    fun encodeTemplate_roundTripsViaParse() {
        val encoded = LanguagePackManager.encodeTemplate(
            mapOf("z_key" to "Z", "a_key" to "A"),
        )
        val parsed = LanguagePackManager.parse(encoded)
        assertEquals("Custom Language", parsed.name)
        assertFalse(parsed.rtl)
        assertEquals(mapOf("a_key" to "A", "z_key" to "Z"), parsed.strings)
    }
}

package com.esrrhs.pingtunnel.client.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomRoutingStoreTest {

    @Test
    fun parseDomains_normalizesAndSkipsComments() {
        val raw = """
            # Sample user domain rules
            example.com

            .internal.example.org
            *.lab.local
              TEST.NET
        """.trimIndent()
        assertEquals(
            setOf("example.com", "internal.example.org", "lab.local", "test.net"),
            CustomRoutingStore.parseDomains(raw),
        )
    }

    @Test
    fun parseCidrs_splitsIpv4AndIpv6AndSkipsInvalidLines() {
        val raw = """
            # User CIDR list
            192.0.2.0/24
            198.51.100.10
            not-an-ip
            999.999.999.999/24
            2001:db8::/32
            2001:db8::1
            192.0.2.0/24
        """.trimIndent()

        val parsed = CustomRoutingStore.parseCidrs(raw)
        assertEquals(listOf("192.0.2.0/24", "198.51.100.10"), parsed.ipv4)
        assertEquals(listOf("2001:db8::/32", "2001:db8::1"), parsed.ipv6)
        assertEquals(4, parsed.totalCount)
    }

    @Test
    fun parseCidrs_blankReturnsEmpty() {
        val parsed = CustomRoutingStore.parseCidrs("  \n# comment only\n ")
        assertTrue(parsed.ipv4.isEmpty())
        assertTrue(parsed.ipv6.isEmpty())
        assertEquals(0, parsed.totalCount)
    }
}

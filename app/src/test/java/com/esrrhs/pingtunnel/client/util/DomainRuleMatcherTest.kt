package com.esrrhs.pingtunnel.client.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRuleMatcherTest {

    @Test
    fun parse_ignoresBlankLinesCommentsAndNormalizesPrefixes() {
        val text = """
            # comment
            example.com

            .example.org
            *.lab.local
              TEST.NET
        """.trimIndent()
        assertEquals(
            setOf("example.com", "example.org", "lab.local", "test.net"),
            DomainRuleMatcher.parse(text),
        )
    }

    @Test
    fun matches_apexAndSubdomains_caseInsensitive() {
        val rules = setOf("example.com")
        assertTrue(DomainRuleMatcher.matches("example.com", rules))
        assertTrue(DomainRuleMatcher.matches("www.example.com", rules))
        assertTrue(DomainRuleMatcher.matches("WWW.Example.Com.", rules))
    }

    @Test
    fun matches_doesNotOverlapUnrelatedSuffix() {
        val rules = setOf("example.com")
        assertFalse(DomainRuleMatcher.matches("notexample.com", rules))
        assertFalse(DomainRuleMatcher.matches("evilexample.com", rules))
    }

    @Test
    fun matches_nullBlankOrEmptyRules() {
        assertFalse(DomainRuleMatcher.matches(null, setOf("a.com")))
        assertFalse(DomainRuleMatcher.matches("  ", setOf("a.com")))
        assertFalse(DomainRuleMatcher.matches("a.com", emptySet()))
    }
}

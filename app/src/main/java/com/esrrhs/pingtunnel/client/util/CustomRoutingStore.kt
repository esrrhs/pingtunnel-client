package com.esrrhs.pingtunnel.client.util

import android.content.Context
import java.io.File

/**
 * Generic user-loadable routing rule storage and parser.
 *
 * No built-in regional/country routing datasets are bundled with the app.
 * Users may import or paste their own domain lists and IP/CIDR lists.
 */
object CustomRoutingStore {

    private const val DOMAINS_FILE = "routing_direct_domains.txt"
    private const val CIDRS_FILE = "routing_direct_cidrs.txt"

    data class ParsedCidrs(
        val ipv4: List<String> = emptyList(),
        val ipv6: List<String> = emptyList(),
    ) {
        val totalCount: Int get() = ipv4.size + ipv6.size
    }

    /** Pure-JVM parser for user-provided domain rules (one per line, # comments ignored). */
    fun parseDomains(text: String): Set<String> = DomainRuleMatcher.parse(text)

    /**
     * Pure-JVM parser for user-provided IP/CIDR rules (one per line, # comments ignored).
     * Invalid lines are skipped so malformed user files never prevent tunnel startup.
     */
    fun parseCidrs(text: String): ParsedCidrs {
        if (text.isBlank()) return ParsedCidrs()
        val v4 = ArrayList<String>()
        val v6 = ArrayList<String>()
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .distinct()
            .forEach { line ->
                val valid = runCatching { IpRouteMatcher(listOf(line)) }.isSuccess
                if (valid) {
                    if (line.contains(':')) v6.add(line) else v4.add(line)
                }
            }
        return ParsedCidrs(ipv4 = v4, ipv6 = v6)
    }

    fun saveImportedDomains(context: Context, text: String): Int {
        val parsed = parseDomains(text)
        val file = File(context.filesDir, DOMAINS_FILE)
        if (parsed.isEmpty()) {
            file.delete()
            return 0
        }
        file.writeText(parsed.sorted().joinToString("\n"))
        return parsed.size
    }

    fun loadImportedDomains(context: Context): Set<String> {
        val file = File(context.filesDir, DOMAINS_FILE)
        if (!file.exists()) return emptySet()
        return runCatching { parseDomains(file.readText()) }.getOrDefault(emptySet())
    }

    fun clearImportedDomains(context: Context) {
        File(context.filesDir, DOMAINS_FILE).delete()
    }

    fun importedDomainCount(context: Context): Int = loadImportedDomains(context).size

    fun saveImportedCidrs(context: Context, text: String): ParsedCidrs {
        val parsed = parseCidrs(text)
        val file = File(context.filesDir, CIDRS_FILE)
        if (parsed.totalCount == 0) {
            file.delete()
            return parsed
        }
        val combined = buildList {
            addAll(parsed.ipv4)
            addAll(parsed.ipv6)
        }
        file.writeText(combined.joinToString("\n"))
        return parsed
    }

    fun loadImportedCidrs(context: Context): ParsedCidrs {
        val file = File(context.filesDir, CIDRS_FILE)
        if (!file.exists()) return ParsedCidrs()
        return runCatching { parseCidrs(file.readText()) }.getOrDefault(ParsedCidrs())
    }

    fun clearImportedCidrs(context: Context) {
        File(context.filesDir, CIDRS_FILE).delete()
    }

    fun importedCidrCounts(context: Context): ParsedCidrs = loadImportedCidrs(context)
}

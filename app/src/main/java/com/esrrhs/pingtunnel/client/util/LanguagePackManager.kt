package com.esrrhs.pingtunnel.client.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import com.esrrhs.pingtunnel.client.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * User-loadable JSON language pack manager.
 *
 * The APK ships only built-in English strings; users may optionally export a JSON
 * template and import their own translated JSON language pack at runtime.
 */
object LanguagePackManager {

    private const val PACK_FILE = "language_pack.json"

    data class LanguagePack(
        val name: String,
        val rtl: Boolean = false,
        val strings: Map<String, String> = emptyMap(),
    )

    private val prettyJson = Json { prettyPrint = true }

    @Volatile
    private var cachedPack: LanguagePack? = null

    @Volatile
    private var loadedFromDisk: Boolean = false

    private val entryNameCache = ConcurrentHashMap<Int, String>()

    /**
     * Pure-JVM parser for user language packs.
     * Supports both structured format `{"name":"...","rtl":false,"strings":{"key":"val"}}`
     * and flat key-value format `{"key":"val"}`.
     */
    fun parse(jsonText: String): LanguagePack {
        val root = try {
            Json.parseToJsonElement(jsonText).jsonObject
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON language pack", e)
        }
        if (root.isEmpty()) {
            throw IllegalArgumentException("Language pack JSON is empty")
        }

        val stringsElement = root["strings"]
        return if (stringsElement is JsonObject) {
            val name = (root["name"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                .ifEmpty { "Custom Language" }
            val rtl = (root["rtl"] as? JsonPrimitive)?.booleanOrNull ?: false
            val map = extractStringMap(stringsElement)
            if (map.isEmpty()) {
                throw IllegalArgumentException("Language pack contains no string entries")
            }
            LanguagePack(name = name, rtl = rtl, strings = map)
        } else {
            val map = extractStringMap(root)
            if (map.isEmpty()) {
                throw IllegalArgumentException("Language pack contains no string entries")
            }
            LanguagePack(name = "Custom Language", rtl = false, strings = map)
        }
    }

    private fun extractStringMap(obj: JsonObject): Map<String, String> {
        val out = LinkedHashMap<String, String>(obj.size)
        for ((k, v) in obj) {
            if (v is JsonPrimitive && v.isString) {
                out[k] = v.content
            }
        }
        return out
    }

    /** Encodes a map of string resource keys -> English defaults into a pretty JSON template. */
    fun encodeTemplate(entries: Map<String, String>): String {
        val sorted = entries.toSortedMap()
        val obj = buildJsonObject {
            put("name", "Custom Language")
            put("rtl", false)
            put(
                "strings",
                buildJsonObject {
                    for ((k, v) in sorted) {
                        put(k, v)
                    }
                },
            )
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    /** Exports all built-in English `R.string.*` entries as a ready-to-translate JSON template. */
    fun exportTemplate(context: Context): String {
        val baseRes = baseResources(context)
        val entries = LinkedHashMap<String, String>()
        for (field in R.string::class.java.fields) {
            val id = runCatching { field.getInt(null) }.getOrNull() ?: continue
            val value = runCatching { baseRes.getString(id) }.getOrNull() ?: continue
            entries[field.name] = value
        }
        return encodeTemplate(entries)
    }

    private fun packFile(context: Context): File? {
        // In Application.attachBaseContext(base), base.applicationContext is null because
        // the Application instance has not been attached yet; fall back to context directly.
        val dir = runCatching { (context.applicationContext ?: context).filesDir }.getOrNull()
            ?: return null
        return File(dir, PACK_FILE)
    }

    fun load(context: Context): LanguagePack? {
        if (loadedFromDisk) return cachedPack
        synchronized(this) {
            if (loadedFromDisk) return cachedPack
            val file = packFile(context) ?: return null
            cachedPack = if (file.exists()) {
                runCatching { parse(file.readText()) }.getOrNull()
            } else {
                null
            }
            loadedFromDisk = true
            return cachedPack
        }
    }

    fun importPack(context: Context, jsonText: String): LanguagePack {
        val pack = parse(jsonText)
        val dir = (context.applicationContext ?: context).filesDir
        dir.mkdirs()
        val file = File(dir, PACK_FILE)
        file.writeText(jsonText)
        synchronized(this) {
            cachedPack = pack
            loadedFromDisk = true
        }
        return pack
    }

    fun reset(context: Context) {
        packFile(context)?.delete()
        synchronized(this) {
            cachedPack = null
            loadedFromDisk = true
        }
    }

    fun wrapContext(base: Context): Context {
        val pack = load(base) ?: return base
        val baseConfig = Configuration(base.resources.configuration)
        if (pack.rtl) {
            baseConfig.setLayoutDirection(Locale.forLanguageTag("ar"))
        }
        val wrappedResources = LanguagePackResources(base.resources, baseConfig)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = wrappedResources
        }
    }

    fun recreateActivity(context: Context) {
        findActivity(context)?.recreate()
    }

    private fun baseResources(context: Context): Resources {
        val res = context.resources
        return if (res is LanguagePackResources) res.baseResources else res
    }

    private fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
        while (ctx != null && ctx !is Activity) {
            ctx = (ctx as? ContextWrapper)?.baseContext
        }
        return ctx
    }

    @Suppress("DEPRECATION")
    private class LanguagePackResources(
        val baseResources: Resources,
        config: Configuration,
    ) : Resources(baseResources.assets, baseResources.displayMetrics, config) {

        private fun lookupOverride(id: Int): String? {
            val pack = cachedPack ?: return null
            val key = entryNameCache.getOrPut(id) {
                runCatching { baseResources.getResourceEntryName(id) }.getOrDefault("")
            }
            if (key.isEmpty()) return null
            return pack.strings[key]
        }

        override fun getText(id: Int): CharSequence {
            return lookupOverride(id) ?: super.getText(id)
        }

        override fun getText(id: Int, def: CharSequence?): CharSequence? {
            return lookupOverride(id) ?: super.getText(id, def)
        }

        override fun getString(id: Int): String {
            return lookupOverride(id) ?: super.getString(id)
        }

        override fun getString(id: Int, vararg formatArgs: Any?): String {
            val template = lookupOverride(id)
            if (template != null) {
                val formatted = runCatching { String.format(Locale.getDefault(), template, *formatArgs) }.getOrNull()
                if (formatted != null) return formatted
            }
            return super.getString(id, *formatArgs)
        }
    }
}

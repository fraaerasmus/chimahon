package chimahon.custom.lookup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Yomitan's "form of" glossary entries, `[uninflectedTerm, [rule, ...]]`. Upstream's renderer
 * runs their parts together; this turns each into the plain text `term rule, rule`.
 */
object DeinflectionGlossary {

    /** [glossary] with its deinflection entries as text, or unchanged when it holds anything else. */
    fun readable(glossary: String): String {
        // Nearly every glossary leaves here: only a nested array can be one.
        val opening = glossary.trimStart()
        if (!opening.startsWith("[")) return glossary
        val root = runCatching { Json.parseToJsonElement(glossary) }.getOrNull() as? JsonArray ?: return glossary
        entryText(root)?.let { return JsonArray(listOf(JsonPrimitive(it))).toString() }
        if (root.isEmpty()) return glossary
        val entries = root.map { entryText(it) ?: return glossary }
        return JsonArray(entries.map(::JsonPrimitive)).toString()
    }

    private fun entryText(element: JsonElement): String? {
        val pair = element as? JsonArray ?: return null
        if (pair.size != 2) return null
        val term = pair[0].stringOrNull() ?: return null
        val rules = (pair[1] as? JsonArray)?.takeIf { it.isNotEmpty() }?.map { it.stringOrNull() ?: return null }
            ?: return null
        return "$term ${rules.joinToString(", ")}"
    }

    private fun JsonElement.stringOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
}

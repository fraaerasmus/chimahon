package chimahon.custom.lookup

import chimahon.dictionary.LookupLanguage
import chimahon.dictionary.LookupTextScanner
import chimahon.nativeepub.NativeEpub
import org.json.JSONObject

/**
 * Where a tap in the native novel reader starts its French lookup. Upstream's word start stops at
 * every apostrophe and hyphen, so a tap on the end of `aujourd'hui` or `peut-être` would look up
 * half a word. The rule for what belongs to the word is [LookupTextScanner]'s.
 */
object NovelLookupStart {
    /** More than the longest hyphenated word, in UTF-8 bytes. */
    private const val LOOK_BACK_BYTES = 64

    /**
     * [packed] is upstream's `begin shl 32 or end` in source bytes, or -1 for no hit. The result
     * is the same range with the start moved back, for French only.
     */
    fun adjust(document: Long, page: Int, packed: Long, languageCode: String): Long {
        if (packed == -1L || !LookupLanguage.isFrench(languageCode)) return packed
        val begin = (packed shr 32).toInt()
        val end = packed.toInt()
        val from = (begin - LOOK_BACK_BYTES).coerceAtLeast(0)
        if (from == begin) return packed
        val phrase = text(document, page, begin, end)
        // Read up to the end of the phrase, not up to its start: that way a space the layout left
        // out between two words shows up in the text.
        val withContext = text(document, page, from, end)
        if (phrase.isEmpty() || !withContext.endsWith(phrase)) return packed
        val back = bytesBack(withContext.removeSuffix(phrase), phrase, languageCode)
        return ((begin - back).toLong() shl 32) or end.toLong()
    }

    /** How many UTF-8 bytes of [before] belong to the word [phrase] starts in. */
    internal fun bytesBack(before: String, phrase: String, languageCode: String): Int {
        val start = LookupTextScanner.scan(before + phrase, before.length, languageCode)?.startOffset ?: return 0
        if (start >= before.length) return 0
        return before.substring(start).toByteArray(Charsets.UTF_8).size
    }

    private fun text(document: Long, page: Int, begin: Int, end: Int): String =
        runCatching { JSONObject(NativeEpub.selectionLookup(document, page, begin, end)).optString("word") }
            .getOrDefault("")
}

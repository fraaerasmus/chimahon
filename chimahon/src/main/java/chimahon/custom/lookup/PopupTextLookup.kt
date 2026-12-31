package chimahon.custom.lookup

import chimahon.dictionary.LookupLanguage
import chimahon.dictionary.LookupTextScanner

/**
 * What a tap on text inside the dictionary popup looks up in French: from the start of the word,
 * apostrophes and hyphens included, across the words after it, so that phrases are found.
 */
object PopupTextLookup {
    /** [movedBack] is how many characters before upstream's word the lookup starts, negative for after. */
    data class Lookup(val text: String, val sentenceOffset: Int, val movedBack: Int)

    /** Null where upstream's own word stands: another language, or no text around the tap. */
    fun at(sentence: String?, sentenceOffset: Int?, languageCode: String): Lookup? {
        if (sentence == null || sentenceOffset == null || !LookupLanguage.isFrench(languageCode)) return null
        if (sentenceOffset !in sentence.indices) return null
        val selection = LookupTextScanner.scan(
            text = sentence,
            tapOffset = sentenceOffset,
            languageCode = languageCode,
            scanAcrossSpaces = true,
            maxCodePoints = 80,
        ) ?: return null
        return Lookup(selection.text, selection.startOffset, sentenceOffset - selection.startOffset)
    }
}

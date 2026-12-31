package chimahon.custom.lookup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PopupTextLookupTest {
    @Test
    fun `a French tap looks up from the word start across the words after it`() {
        val sentence = "voir aujourd'hui encore, demain"
        assertEquals(
            PopupTextLookup.Lookup("aujourd'hui encore", sentenceOffset = 5, movedBack = 8),
            PopupTextLookup.at(sentence, sentence.indexOf("hui"), "fr"),
        )
    }

    @Test
    fun `other languages and taps without text keep upstream's word`() {
        assertNull(PopupTextLookup.at("the word", 4, "en"))
        assertNull(PopupTextLookup.at(null, 0, "fr"))
        assertNull(PopupTextLookup.at("mot", 3, "fr"))
    }
}

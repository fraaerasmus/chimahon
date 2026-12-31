package chimahon.custom.lookup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelLookupStartTest {
    private fun back(before: String, phrase: String) = NovelLookupStart.bytesBack(before, phrase, "fr")

    @Test
    fun `a hyphen or apostrophe inside a word belongs to it`() {
        assertEquals("peut-".length, back("il est peut-", "être là"))
        assertEquals("aujourd'".length, back("c'est aujourd'", "hui que"))
    }

    @Test
    fun `accented letters count as the bytes they take in the source`() {
        assertEquals(9, back("un arrière-", "goût"))
    }

    @Test
    fun `an elided article and the word before a space stay out`() {
        assertEquals(0, back("l'", "homme est"))
        assertEquals(0, back("peut ", "être"))
        assertEquals(0, back("", "homme"))
    }
}

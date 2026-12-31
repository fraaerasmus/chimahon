package chimahon.custom.lookup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DeinflectionGlossaryTest {
    @Test
    fun `deinflection entries become readable text`() {
        assertEquals("""["vendre past participle, plural"]""", DeinflectionGlossary.readable("""["vendre",["past participle","plural"]]"""))
        assertEquals("""["vendre past","voir past"]""", DeinflectionGlossary.readable("""[["vendre",["past"]],["voir",["past"]]]"""))
    }

    @Test
    fun `anything else is left exactly as it was`() {
        listOf("", "plain text", "[1] note", "[]", """["a","b"]""", """["a",[]]""", """[["a",["b"]],"c"]""", """{"type":"text"}""")
            .forEach { assertEquals(it, DeinflectionGlossary.readable(it)) }
    }
}

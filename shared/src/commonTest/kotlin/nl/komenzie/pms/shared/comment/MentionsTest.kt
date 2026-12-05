package nl.komenzie.pms.shared.comment

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class MentionsTest {
    private val anna = Uuid.parse("0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b")
    private val bram = Uuid.parse("0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8c")

    @Test
    fun `finds every mentioned user once`() {
        val text = "${Mentions.macro(anna, "Anna")} en ${Mentions.macro(bram, "Bram")}, en nog eens mention:$anna[Anna]."

        assertEquals(setOf(anna, bram), Mentions.extract(text))
    }

    @Test
    fun `names can't break the macro`() {
        val macro = Mentions.macro(anna, "Anna [techniek]")

        assertEquals("mention:$anna[Anna [techniek\\]]", macro)
        assertEquals(setOf(anna), Mentions.extract(macro))
    }

    @Test
    fun `ignores look-alikes`() {
        assertTrue(Mentions.extract("nomention:$anna mention:geen-id email@example.org").isEmpty())
    }
}

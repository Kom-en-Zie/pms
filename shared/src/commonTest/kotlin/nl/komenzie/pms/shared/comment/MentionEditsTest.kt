package nl.komenzie.pms.shared.comment

import nl.komenzie.pms.shared.comment.MentionEdits.State
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class MentionEditsTest {
    private val anna = Mentions.macro(Uuid.random(), "Anna")
    private val bram = Mentions.macro(Uuid.random(), "Bram [regie]")

    /** What the editor does on Backspace: delete the character before the cursor. */
    private fun backspace(state: State) = State(state.text.removeRange(state.start - 1, state.start), state.start - 1)

    @Test
    fun `backspace right after a mention deletes the whole mention`() {
        val text = "Hoi $anna!"
        val cursor = "Hoi $anna".length
        assertEquals(State("Hoi !", 4), MentionEdits.keepWhole(State(text, cursor), backspace(State(text, cursor))))
    }

    @Test
    fun `delete right before a mention deletes the whole mention`() {
        val text = "Hoi $bram."
        val next = State(text.removeRange(4, 5), 4)
        assertEquals(State("Hoi .", 4), MentionEdits.keepWhole(State(text, 4), next))
    }

    @Test
    fun `deleting a selection that ends inside a mention deletes the mention too`() {
        val text = "Vraag $anna en $bram"
        val from = 2
        val to = text.indexOf(anna) + 3
        val next = State(text.removeRange(from, to), from)
        assertEquals(State("Vr en $bram", 2), MentionEdits.keepWhole(State(text, from, to), next))
    }

    @Test
    fun `typing inside a mention types after it`() {
        val text = "$anna kijk"
        val inside = 5
        val next = State(text.substring(0, inside) + "x" + text.substring(inside), inside + 1)
        assertEquals(State("${anna}x kijk", anna.length + 1), MentionEdits.keepWhole(State(text, inside), next))
    }

    @Test
    fun `ordinary edits and edits beside a mention are left alone`() {
        val text = "$anna kijk"
        val typed = State("$anna kijkt", text.length + 1)
        assertEquals(typed, MentionEdits.keepWhole(State(text, text.length), typed))
        // Backspace on the space after the mention only deletes the space.
        val cursor = anna.length + 1
        assertEquals(State("${anna}kijk", anna.length), MentionEdits.keepWhole(State(text, cursor), backspace(State(text, cursor))))
        // Typing right before a mention.
        assertEquals(State("x$text", 1), MentionEdits.keepWhole(State(text, 0), State("x$text", 1)))
    }

    @Test
    fun `the cursor jumps over a mention in the direction it moves`() {
        val text = "a $anna b"
        val start = 2
        val end = start + anna.length
        assertEquals(State(text, end), MentionEdits.keepWhole(State(text, start), State(text, start + 1)))
        assertEquals(State(text, start), MentionEdits.keepWhole(State(text, end), State(text, end - 1)))
        // A selection grows over the whole mention, and shrinks back over it.
        assertEquals(State(text, 0, end), MentionEdits.keepWhole(State(text, 0, start), State(text, 0, start + 1)))
        assertEquals(State(text, 0, start), MentionEdits.keepWhole(State(text, 0, end), State(text, 0, end - 1)))
    }

    @Test
    fun `a mention is one word for word deletion and movement`() {
        val text = "Hoi $bram  en"
        val afterSpaces = "Hoi $bram  ".length
        // Option+Backspace after the spaces deletes them together with the mention.
        assertEquals(State("Hoi en", 4), MentionEdits.deleteWord(State(text, afterSpaces), forward = false))
        // Option+Delete before it, and right after it.
        assertEquals(State("Hoi   en", 4), MentionEdits.deleteWord(State(text, 4), forward = true))
        assertEquals(State("Hoi   en", 4), MentionEdits.deleteWord(State(text, 4 + bram.length), forward = false))
        // Option+Left and Option+Right jump over it; with Shift they select it.
        assertEquals(State(text, 4), MentionEdits.moveWord(State(text, afterSpaces), forward = false, extend = false))
        assertEquals(State(text, 4 + bram.length), MentionEdits.moveWord(State(text, 4), forward = true, extend = false))
        assertEquals(State(text, afterSpaces, 4), MentionEdits.moveWord(State(text, afterSpaces), forward = false, extend = true))
    }

    @Test
    fun `word keys work on ordinary words like a native editor`() {
        val text = "Kan $anna dit, ophalen?"
        val end = text.length
        // Over the question mark, then the word.
        assertEquals(State("Kan $anna dit, ", end - "ophalen?".length), MentionEdits.deleteWord(State(text, end), forward = false))
        assertEquals(State(text, end - "ophalen?".length), MentionEdits.moveWord(State(text, end), forward = false, extend = false))
        assertEquals(State(text, 3), MentionEdits.moveWord(State(text, 0), forward = true, extend = false))
        // From the end, right stays at the end.
        assertEquals(State(text, end), MentionEdits.moveWord(State(text, end), forward = true, extend = false))
        // A selection is deleted as a whole.
        assertEquals(State("Kan  dit, ophalen?", 4), MentionEdits.deleteWord(State(text, 4, 4 + anna.length), forward = false))
    }

    @Test
    fun `an escaped bracket in a name is part of the mention`() {
        assertEquals(listOf(0 until bram.length), MentionEdits.ranges(bram))
    }
}

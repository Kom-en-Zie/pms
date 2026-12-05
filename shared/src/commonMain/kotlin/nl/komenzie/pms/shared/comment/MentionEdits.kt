package nl.komenzie.pms.shared.comment

/**
 * Editing text with mention macros, for every client: an editor shows a macro as "@Name", so it
 * must behave as one character (and as one word). Deleting into it deletes all of it, text typed
 * into it goes after it, and the cursor and selection never stop halfway through it.
 */
object MentionEdits {
    /** Text being edited, with its selection ([start] after [end] when selecting backwards). */
    data class State(
        val text: String,
        val start: Int,
        val end: Int = start,
    )

    /** Where the macros in [text] are, end exclusive. */
    fun ranges(text: String): List<IntRange> =
        Mentions.MACRO
            .findAll(text)
            .map { it.range.first until it.range.last + 1 }
            .toList()

    /** [next], the editor's result of an edit to [previous], with every mention kept whole. */
    fun keepWhole(
        previous: State,
        next: State,
    ): State {
        val mentions = ranges(previous.text)
        if (mentions.isEmpty()) return next
        if (previous.text == next.text) return snapSelection(previous, next, mentions)

        // What was replaced by what. The edit starts at the cursor (or selection) before or after it,
        // so a repeated character before the cursor doesn't make it look earlier than it was.
        val old = previous.text
        val new = next.text
        val prefix = minOf(old.commonPrefixWith(new).length, minOf(previous.start, previous.end), minOf(next.start, next.end))
        val suffix = minOf(old.commonSuffixWith(new).length, old.length - prefix, new.length - prefix)
        var from = prefix
        var to = old.length - suffix
        val inserted = new.substring(prefix, new.length - suffix)
        var adjusted = false
        for (mention in mentions) {
            val start = mention.first
            val end = mention.last + 1
            if (from < to && from < end && to > start && !(from <= start && to >= end)) {
                // Deleting part of a mention deletes all of it.
                from = minOf(from, start)
                to = maxOf(to, end)
                adjusted = true
            } else if (from == to && from > start && from < end) {
                // Typing inside a mention types after it.
                from = end
                to = end
                adjusted = true
            }
        }
        if (!adjusted) return next
        return State(old.replaceRange(from, to, inserted), from + inserted.length)
    }

    /**
     * Option/Ctrl+Backspace ([forward] false) or +Delete: deletes the selection, or the word before
     * (after) the cursor. A mention is one word.
     */
    fun deleteWord(
        state: State,
        forward: Boolean,
    ): State {
        val from = minOf(state.start, state.end)
        val to = maxOf(state.start, state.end)
        if (from != to) return State(state.text.removeRange(from, to), from)
        val target = wordEdge(state.text, state.end, forward)
        return State(state.text.removeRange(minOf(state.end, target), maxOf(state.end, target)), minOf(state.end, target))
    }

    /**
     * Option/Ctrl+Left ([forward] false) or +Right: to the start (end) of the word, extending the
     * selection when [extend] (Shift). A mention is one word.
     */
    fun moveWord(
        state: State,
        forward: Boolean,
        extend: Boolean,
    ): State {
        val target = wordEdge(state.text, state.end, forward)
        return if (extend) state.copy(end = target) else State(state.text, target)
    }

    /**
     * Where a word-wise move from [offset] ends, like a native editor: over spaces and punctuation,
     * then over the letters of the next word. A mention is one word, so it is jumped over whole.
     */
    private fun wordEdge(
        text: String,
        offset: Int,
        forward: Boolean,
    ): Int {
        val mentions = ranges(text)

        fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '_'
        var at = offset
        if (forward) {
            while (at < text.length) {
                mentions.firstOrNull { it.first == at }?.let { return it.last + 1 }
                if (isWordChar(text[at])) break
                at++
            }
            while (at < text.length && isWordChar(text[at]) && mentions.none { it.first == at }) at++
        } else {
            while (at > 0) {
                mentions.firstOrNull { it.last + 1 == at }?.let { return it.first }
                if (isWordChar(text[at - 1])) break
                at--
            }
            while (at > 0 && isWordChar(text[at - 1]) && mentions.none { it.last + 1 == at }) at--
        }
        return at
    }

    /** Moves each end of the selection that stopped inside a mention to the side it was heading for. */
    private fun snapSelection(
        previous: State,
        next: State,
        mentions: List<IntRange>,
    ): State = next.copy(start = snap(next.start, previous.start, mentions), end = snap(next.end, previous.end, mentions))

    private fun snap(
        offset: Int,
        before: Int,
        mentions: List<IntRange>,
    ): Int {
        val mention = mentions.firstOrNull { offset > it.first && offset <= it.last } ?: return offset
        val start = mention.first
        val end = mention.last + 1
        return when {
            offset < before -> start
            offset > before -> end
            offset - start < end - offset -> start
            else -> end
        }
    }
}

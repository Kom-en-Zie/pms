package nl.komenzie.pms.app.richtext

/** The part of AsciiDoc PMS renders. Unknown syntax is shown as plain text. */
sealed interface AsciiBlock {
    data class Paragraph(
        val text: String,
    ) : AsciiBlock

    data class Heading(
        val level: Int,
        val text: String,
    ) : AsciiBlock

    data class Item(
        val depth: Int,
        val ordered: Boolean,
        val text: String,
    ) : AsciiBlock

    data class Image(
        val target: String,
        val alt: String,
    ) : AsciiBlock

    data class Code(
        val text: String,
    ) : AsciiBlock
}

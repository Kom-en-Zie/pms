package nl.komenzie.pms.app.richtext

object AsciiDoc {
    private val IMAGE = Regex("""^image::(\S+?)\[(.*)]\s*$""")
    private val HEADING = Regex("""^(={1,5})\s+(.*)$""")
    private val BULLET = Regex("""^(\*{1,5}|-)\s+(.*)$""")
    private val NUMBERED = Regex("""^(\.{1,5})\s+(.*)$""")

    /**
     * Splits text into blocks. Unlike strict AsciiDoc, single line breaks are kept: people type
     * comments like chat messages.
     */
    fun parse(source: String): List<AsciiBlock> {
        val blocks = ArrayList<AsciiBlock>()
        val paragraph = ArrayList<String>()
        val code = ArrayList<String>()
        var inCode = false

        fun flush() {
            if (paragraph.isNotEmpty()) blocks += AsciiBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
        for (line in source.replace("\r\n", "\n").lines()) {
            if (line.trim() == "----") {
                if (inCode) blocks += AsciiBlock.Code(code.joinToString("\n")) else flush()
                code.clear()
                inCode = !inCode
                continue
            }
            if (inCode) {
                code += line
                continue
            }
            val image = IMAGE.find(line)
            val heading = HEADING.find(line)
            val bullet = BULLET.find(line)
            val numbered = NUMBERED.find(line)
            when {
                line.isBlank() -> {
                    flush()
                }

                image != null -> {
                    flush()
                    blocks += AsciiBlock.Image(image.groupValues[1], image.groupValues[2])
                }

                heading != null -> {
                    flush()
                    blocks += AsciiBlock.Heading(heading.groupValues[1].length, heading.groupValues[2])
                }

                bullet != null -> {
                    flush()
                    blocks +=
                        AsciiBlock.Item(if (bullet.groupValues[1] == "-") 1 else bullet.groupValues[1].length, false, bullet.groupValues[2])
                }

                numbered != null -> {
                    flush()
                    blocks += AsciiBlock.Item(numbered.groupValues[1].length, true, numbered.groupValues[2])
                }

                else -> {
                    paragraph += line.removeSuffix(" +")
                }
            }
        }
        if (inCode) blocks += AsciiBlock.Code(code.joinToString("\n"))
        flush()
        return blocks
    }
}

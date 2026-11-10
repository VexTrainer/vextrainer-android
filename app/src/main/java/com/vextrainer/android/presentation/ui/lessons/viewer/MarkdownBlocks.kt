package com.vextrainer.android.presentation.ui.lessons.viewer

/**
 * Lesson markdown split into blocks the viewer renders separately:
 * plain markdown, fenced code (horizontally scrollable) and HTML `<details>` sections
 * (collapsible, since Markwon has no support for them).
 */
internal sealed interface MarkdownBlock {
    data class Text(val text: String) : MarkdownBlock
    data class Code(val text: String) : MarkdownBlock

    /** [id] is unique within one document and keeps expand/collapse state across re-renders. */
    data class Details(
        val id: Int,
        val summary: String,
        val initiallyOpen: Boolean,
        val children: List<MarkdownBlock>
    ) : MarkdownBlock
}

private val DETAILS_OPEN  = Regex("""<details(\s[^>]*)?>""", RegexOption.IGNORE_CASE)
private val DETAILS_CLOSE = Regex("""</details\s*>""", RegexOption.IGNORE_CASE)
private val SUMMARY       = Regex("""<summary(\s[^>]*)?>(.*?)</summary\s*>""", RegexOption.IGNORE_CASE)
private val OPEN_ATTR     = Regex("""\bopen\b""", RegexOption.IGNORE_CASE)

private const val DEFAULT_SUMMARY = "Details"

private class OpenDetails(val initiallyOpen: Boolean) {
    var summary: String? = null
    val children = mutableListOf<MarkdownBlock>()
}

internal fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val root      = mutableListOf<MarkdownBlock>()
    val open      = ArrayDeque<OpenDetails>()
    val buffer    = StringBuilder()
    var inCode    = false
    var codeFence = ""
    var nextId    = 0

    fun current() = open.lastOrNull()?.children ?: root

    fun flushText() {
        val text = buffer.toString().trim()
        if (text.isNotEmpty()) current().add(MarkdownBlock.Text(text))
        buffer.clear()
    }

    fun closeDetails() {
        val d = open.removeLast()
        current().add(
            MarkdownBlock.Details(
                id            = nextId++,
                summary       = d.summary?.trim()?.ifEmpty { null } ?: DEFAULT_SUMMARY,
                initiallyOpen = d.initiallyOpen,
                children      = d.children
            )
        )
    }

    for (line in splitDetailsTags(markdown).lines()) {
        val trimmed = line.trim()
        when {
            inCode -> {
                buffer.appendLine(line)
                if (trimmed.startsWith(codeFence)) {
                    current().add(MarkdownBlock.Code(buffer.toString().trim()))
                    buffer.clear()
                    inCode = false
                }
            }
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                flushText()
                inCode    = true
                codeFence = trimmed.take(3)
                buffer.appendLine(line)
            }
            DETAILS_OPEN.matches(trimmed) -> {
                flushText()
                open.addLast(OpenDetails(initiallyOpen = OPEN_ATTR.containsMatchIn(trimmed)))
            }
            DETAILS_CLOSE.matches(trimmed) && open.isNotEmpty() -> {
                flushText()
                closeDetails()
            }
            open.isNotEmpty() && open.last().summary == null && buffer.isBlank()
                && open.last().children.isEmpty() && SUMMARY.matches(trimmed) -> {
                open.last().summary = SUMMARY.matchEntire(trimmed)!!.groupValues[2]
            }
            else -> buffer.appendLine(line)
        }
    }

    if (inCode) {
        val code = buffer.toString().trim()
        if (code.isNotEmpty()) current().add(MarkdownBlock.Code(code))
        buffer.clear()
    } else {
        flushText()
    }
    // Unclosed <details> — close at end of document rather than dropping content
    while (open.isNotEmpty()) closeDetails()

    return root
}

/**
 * Puts `<details>`, `<summary>…</summary>` and `</details>` on lines of their own so the
 * line-based parser can see them, e.g. `<details><summary>Answers</summary>1. x</details>`.
 * Only touches lines that start with one of these tags or end with `</details>`, and never
 * lines inside fenced code, so a tag mentioned mid-sentence or in a code sample is left alone.
 */
private fun splitDetailsTags(markdown: String): String {
    var inCode    = false
    var codeFence = ""
    return markdown.lines().joinToString("\n") { line ->
        val trimmed = line.trim()
        when {
            inCode -> {
                if (trimmed.startsWith(codeFence)) inCode = false
                line
            }
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                inCode    = true
                codeFence = trimmed.take(3)
                line
            }
            trimmed.startsWith("<details", ignoreCase = true)
                || trimmed.startsWith("<summary", ignoreCase = true)
                || trimmed.startsWith("</details", ignoreCase = true)
                || trimmed.endsWith("</details>", ignoreCase = true) -> {
                line
                    .replace(DETAILS_OPEN)  { "\n${it.value}\n" }
                    .replace(SUMMARY)       { "\n${it.value}\n" }
                    .replace(DETAILS_CLOSE) { "\n${it.value}\n" }
            }
            else -> line
        }
    }
}

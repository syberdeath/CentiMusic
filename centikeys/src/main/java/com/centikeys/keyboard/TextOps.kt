package com.centikeys.keyboard

/** Small text helpers used by the keyboard; plain Kotlin so they're easy to test. */
object TextOps {
    /**
     * How many characters to delete so that [count] words before the cursor go, Ctrl+Backspace
     * style: trailing spaces first, then the word; punctuation runs count as a word of their own.
     */
    fun deleteWordsLength(textBeforeCursor: CharSequence, count: Int): Int {
        var i = textBeforeCursor.length
        repeat(count.coerceAtLeast(1)) {
            while (i > 0 && textBeforeCursor[i - 1].isWhitespace()) i--
            if (i == 0) return textBeforeCursor.length
            val wordChar = isWordChar(textBeforeCursor[i - 1])
            while (i > 0 && !textBeforeCursor[i - 1].isWhitespace() && isWordChar(textBeforeCursor[i - 1]) == wordChar) i--
        }
        return textBeforeCursor.length - i
    }

    private fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '\'' || c == '_'
}

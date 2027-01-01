package com.lunchquest.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The `uppercase` + `max_length` decision MobTextField makes on each user
 * edit (mobTextEdit in MobBridge.kt). The same cases as mob's
 * test/native/text_edit_rule_test.swift, so both platforms agree.
 */
class MobTextEditTest {

    @Test
    fun withoutPropsTheEditIsShownAsTyped() {
        assertEquals("abc", mobTextEdit("ab", "abc", uppercase = false, maxLength = 0))
    }

    @Test
    fun uppercaseUppercasesTheWholeTextIncludingAPaste() {
        assertEquals("ABC", mobTextEdit("ab", "abc", uppercase = true, maxLength = 0))
        assertEquals("ABC D", mobTextEdit("", "aBc d", uppercase = true, maxLength = 0))
    }

    @Test
    fun maxLengthRejectsOnlyALengtheningEditPastTheLimit() {
        assertEquals("abcd", mobTextEdit("abc", "abcd", uppercase = false, maxLength = 4))
        assertNull(mobTextEdit("abcd", "abcde", uppercase = false, maxLength = 4))
        // A longer value the screen set can be shortened, not lengthened.
        assertEquals("abcdx", mobTextEdit("abcdef", "abcdx", uppercase = false, maxLength = 4))
        assertNull(mobTextEdit("abcdef", "abcdefg", uppercase = false, maxLength = 4))
    }

    @Test
    fun maxLengthMeasuresTheUppercasedText() {
        assertNull(mobTextEdit("ABCD", "ABCDe", uppercase = true, maxLength = 4))
        assertEquals("ABCE", mobTextEdit("ABC", "ABCe", uppercase = true, maxLength = 4))
        // ß uppercases to SS: decided once, on the expanded text.
        assertNull(mobTextEdit("ABC", "ABCß", uppercase = true, maxLength = 4))
        assertEquals("ABSS", mobTextEdit("AB", "ABß", uppercase = true, maxLength = 4))
        assertEquals("ABCß", mobTextEdit("ABC", "ABCß", uppercase = false, maxLength = 4))
        assertEquals("ABCDESS", mobTextEdit("ABCDEFG", "ABCDEß", uppercase = true, maxLength = 4))
    }

    @Test
    fun composingTextIsNotUppercasedButItsCommitIs() {
        val editor = MobTextEditor()
        assertEquals("ABc", editor.edit("AB", "ABc", composing = true, uppercase = true, maxLength = 0))
        assertEquals("ABCD", editor.edit("ABc", "ABcd", composing = false, uppercase = true, maxLength = 0))
    }

    @Test
    fun aCommitIsJudgedAgainstTheTextBeforeTheComposition() {
        val editor = MobTextEditor()
        // ß fits while composing; committed it becomes SS, past the limit, and
        // the text before the composition comes back.
        assertEquals("ABCß", editor.edit("ABC", "ABCß", composing = true, uppercase = true, maxLength = 4))
        assertEquals("ABC", editor.edit("ABCß", "ABCß", composing = false, uppercase = true, maxLength = 4))
        // The next edit starts from there, with no composition left over.
        assertEquals("ABCD", editor.edit("ABC", "ABCd", composing = false, uppercase = true, maxLength = 4))
    }

    @Test
    fun aRejectedCommitOverUnchangedTextStillEndsTheComposition() {
        val editor = MobTextEditor()
        // The IME recomposes a word already in the field, then commits it as
        // is; uppercased it would be past the limit.
        assertEquals("ABß", editor.edit("ABß", "ABß", composing = true, uppercase = true, maxLength = 3))
        assertEquals("ABß", editor.edit("ABß", "ABß", composing = false, uppercase = true, maxLength = 3))
    }

    @Test
    fun anOverLongEditIsIgnored() {
        val editor = MobTextEditor()
        assertNull(editor.edit("ABCD", "ABCDE", composing = false, uppercase = false, maxLength = 4))
        assertNull(editor.edit("ABCD", "ABCDe", composing = true, uppercase = true, maxLength = 4))
    }

    @Test
    fun resetForgetsACompositionTheScreenReplaced() {
        val editor = MobTextEditor()
        editor.edit("", "ab", composing = true, uppercase = true, maxLength = 4)
        editor.reset()
        // Judged against the screen's value, so ignored, not rolled back to "".
        assertNull(editor.edit("wxyz", "wxyzq", composing = false, uppercase = true, maxLength = 4))
    }

    @Test
    fun theCaretStaysAfterTheSameCharacter() {
        assertEquals(2, mobTextCaret(2, "abc", "ABC"))
        assertEquals(4, mobTextCaret(3, "abß", "ABSS"))
        assertEquals(1, mobTextCaret(1, "xßy", "XSSY"))
        // An edit put back keeps its distance from the end.
        assertEquals(3, mobTextCaret(4, "ABCD", "ABC"))
        assertEquals(2, mobTextCaret(9, "ab", "AB"))
    }

    @Test
    fun maxLengthCountsUtf16Units() {
        assertNull(mobTextEdit("abc", "abc\uD83D\uDE00", uppercase = false, maxLength = 4))
        assertEquals("ab\uD83D\uDE00", mobTextEdit("ab", "ab\uD83D\uDE00", uppercase = false, maxLength = 4))
    }
}

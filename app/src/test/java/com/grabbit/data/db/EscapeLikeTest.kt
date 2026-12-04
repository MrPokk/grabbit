package com.grabbit.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class EscapeLikeTest {
    @Test
    fun leavesPlainTextUntouched() {
        assertEquals("holiday video", escapeLike("holiday video"))
    }

    @Test
    fun escapesPercentSoItCannotMatchEverything() {
        assertEquals("\\%", escapeLike("%"))
        assertEquals("100\\% done", escapeLike("100% done"))
    }

    @Test
    fun escapesUnderscoreSoItCannotMatchAnyCharacter() {
        assertEquals("a\\_b", escapeLike("a_b"))
    }

    @Test
    fun escapesTheEscapeCharacterFirst() {
        assertEquals("\\\\", escapeLike("\\"))
        assertEquals("\\\\\\%", escapeLike("\\%"))
    }

    @Test
    fun escapesAllWildcardsInOneQuery() {
        assertEquals("a\\_b\\\\c\\%d", escapeLike("a_b\\c%d"))
    }

    @Test
    fun emptyQueryStaysEmpty() {
        assertEquals("", escapeLike(""))
    }
}

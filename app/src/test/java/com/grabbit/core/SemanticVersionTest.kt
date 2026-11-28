package com.grabbit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemanticVersionTest {
    @Test
    fun parsesCanonicalAndTagForms() {
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("1.2.3"))
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("v1.2.3"))
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse(" v1.2.3 "))
    }

    @Test
    fun ignoresPreReleaseAndBuildSuffixes() {
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("1.2.3-rc.1"))
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("v1.2.3+build.5"))
    }

    @Test
    fun rejectsMalformed() {
        assertNull(SemanticVersion.parse(""))
        assertNull(SemanticVersion.parse("1.2"))
        assertNull(SemanticVersion.parse("1.2.3.4"))
        assertNull(SemanticVersion.parse("a.b.c"))
        assertNull(SemanticVersion.parse("latest"))
    }

    @Test
    fun ordersByMajorMinorPatch() {
        assertTrue(SemanticVersion(1, 0, 0) < SemanticVersion(1, 0, 1))
        assertTrue(SemanticVersion(1, 0, 1) < SemanticVersion(1, 1, 0))
        assertTrue(SemanticVersion(1, 1, 0) < SemanticVersion(2, 0, 0))
        assertEquals(0, SemanticVersion(1, 2, 3).compareTo(SemanticVersion(1, 2, 3)))
    }

    @Test
    fun isNewerRequiresStrictlyGreaterParseableVersions() {
        assertTrue(SemanticVersion.isNewer("v1.2.4", "1.2.3"))
        assertFalse(SemanticVersion.isNewer("v1.2.3", "1.2.3"))
        assertFalse(SemanticVersion.isNewer("v1.2.2", "1.2.3"))
        assertFalse(SemanticVersion.isNewer("garbage", "1.2.3"))
        assertFalse(SemanticVersion.isNewer("v1.2.4", "garbage"))
    }
}

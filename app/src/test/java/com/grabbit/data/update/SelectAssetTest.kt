package com.grabbit.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectAssetTest {
    private val arm64 = AppReleaseAsset("grabbit-arm64-v8a-release.apk", "u1", 1)
    private val armv7 = AppReleaseAsset("grabbit-armeabi-v7a-release.apk", "u2", 1)
    private val x8664 = AppReleaseAsset("grabbit-x86_64-release.apk", "u3", 1)
    private val universal = AppReleaseAsset("grabbit-universal-release.apk", "u4", 1)
    private val checksums = AppReleaseAsset("sha256sums.txt", "u5", 1)

    @Test
    fun prefersFirstSupportedAbiMatch() {
        val assets = listOf(checksums, universal, armv7, arm64)
        assertEquals(arm64, selectAsset(assets, listOf("arm64-v8a", "armeabi-v7a")))
    }

    @Test
    fun followsDeviceAbiOrder() {
        val assets = listOf(arm64, armv7, universal)
        assertEquals(armv7, selectAsset(assets, listOf("armeabi-v7a", "arm64-v8a")))
    }

    @Test
    fun fallsBackToUniversal() {
        assertEquals(universal, selectAsset(listOf(checksums, universal, arm64), listOf("x86_64")))
    }

    @Test
    fun matchesX86_64WhenPresent() {
        assertEquals(x8664, selectAsset(listOf(universal, x8664), listOf("x86_64")))
    }

    @Test
    fun returnsNullWhenNoInstallableAsset() {
        assertNull(selectAsset(listOf(checksums), listOf("arm64-v8a")))
        assertNull(selectAsset(emptyList(), listOf("arm64-v8a")))
    }
}

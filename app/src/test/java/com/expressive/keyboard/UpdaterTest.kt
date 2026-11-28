package com.expressive.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Обновления идут из своего репозитория по тегам-версиям. Проверяем разбор тегов и
 * сравнение версий — без сети, по тем же правилам, что в [Updater].
 */
class UpdaterTest {

    private fun isReleaseTag(tag: String) = Updater.VERSION_TAG.matches(tag)

    @Test
    fun versionTagsAreReleases() {
        assertTrue(isReleaseTag("v11.2.9"))
        assertTrue(isReleaseTag("11.2.9"))
        assertTrue(isReleaseTag("v11.2.9-beta.1"))
    }

    @Test
    fun serviceTagsAreNotReleases() {
        // старый CI публиковал сборки как build-42 — их нельзя предлагать как обновление
        assertFalse(isReleaseTag("build-42"))
        assertFalse(isReleaseTag("latest"))
        assertFalse(isReleaseTag("v11"))
        assertFalse(isReleaseTag(""))
    }

    @Test
    fun newerComparesNumbersInOrder() {
        assertTrue(Updater.newer("11.2.9", "11.2.8"))
        assertTrue(Updater.newer("11.10.0", "11.9.9"))
        assertTrue(Updater.newer("12.0.0", "11.99.99"))
        assertFalse(Updater.newer("11.2.8", "11.2.9"))
        assertFalse(Updater.newer("11.2.8", "11.2.8"))
    }

    @Test
    fun vPrefixAndSuffixAreIgnored() {
        assertTrue(Updater.newer("v11.3.0", "11.2.9"))
        assertTrue(Updater.newer("11.3.0-beta", "11.2.9"))
        assertEquals("11.2.9", "v11.2.9".removePrefix("v"))
    }
}

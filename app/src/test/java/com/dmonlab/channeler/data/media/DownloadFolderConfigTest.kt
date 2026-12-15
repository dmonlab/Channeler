package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadFolderConfigTest {

    @Test
    fun defaultConfigUsesFourChanSubfolderAndNoTree() {
        val config = DownloadFolderConfig()
        assertFalse(config.hasCustomTree)
        assertNull(config.treeUri)
        assertEquals("4Chan", config.effectiveSubfolder)
    }

    @Test
    fun fromSettingsCarriesCustomTreeUriAndSubfolder() {
        val settings = AppSettings(
            downloadTreeUri = "content://com.android.externalstorage.documents/tree/primary%3APictures%2FChanneler",
            downloadSubfolder = "Channeler Pics",
        )
        val config = DownloadFolderConfig.from(settings)
        assertTrue(config.hasCustomTree)
        assertEquals(settings.downloadTreeUri, config.treeUri)
        assertEquals("Channeler Pics", config.effectiveSubfolder)
    }

    @Test
    fun blankSubfolderFallsBackAndUnsafeCharactersAreStripped() {
        val blank = DownloadFolderConfig.from(AppSettings(downloadSubfolder = "   "))
        assertEquals("4Chan", blank.effectiveSubfolder)

        val unsafe = DownloadFolderConfig.from(AppSettings(downloadSubfolder = "a/b\\c:d"))
        assertEquals("abcd", unsafe.effectiveSubfolder)
        assertFalse(unsafe.effectiveSubfolder.contains("/"))
        assertFalse(unsafe.effectiveSubfolder.contains("\\"))
    }

    @Test
    fun blankTreeUriIsTreatedAsNoCustomFolder() {
        val config = DownloadFolderConfig.from(AppSettings(downloadTreeUri = "   "))
        assertFalse(config.hasCustomTree)
        assertNull(config.treeUri)
    }

    @Test
    fun providerReadsCurrentSettingsAtDownloadTime() {
        var settings = AppSettings(downloadSubfolder = "First")
        val provider = DownloadFolderProvider { DownloadFolderConfig.from(settings) }
        assertEquals("First", provider.current().effectiveSubfolder)

        settings = settings.copy(downloadSubfolder = "Second", downloadTreeUri = "content://tree/1")
        val updated = provider.current()
        assertEquals("Second", updated.effectiveSubfolder)
        assertEquals("content://tree/1", updated.treeUri)
        assertEquals("4Chan", DownloadFolderProvider.Default.current().effectiveSubfolder)
    }
}

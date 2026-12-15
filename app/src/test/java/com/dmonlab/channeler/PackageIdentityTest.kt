package com.dmonlab.channeler

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class PackageIdentityTest {

    @Test
    fun modelsLiveUnderChannelerPackage() {
        assertEquals("com.dmonlab.channeler.data.model", Board::class.java.packageName)
        assertEquals("com.dmonlab.channeler.data.model", ChanThread::class.java.packageName)
        assertEquals("com.dmonlab.channeler.data.settings", AppSettings::class.java.packageName)
    }

    @Test
    fun legacyPocketDevPackageIsGone() {
        val legacyPackages = listOf(
            "com.pocketdev.app_4chan_app.MainActivity",
            "com.pocketdev.app_4chan_app.ui.FourChanApp",
            "com.pocketdev.app_4chan_app.data.model.Board",
        )
        legacyPackages.forEach { legacyClass ->
            try {
                Class.forName(legacyClass)
                fail("Legacy class $legacyClass should not exist after the package migration")
            } catch (_: ClassNotFoundException) {
                // Expected: legacy package classes are no longer present.
            }
        }
    }

    @Test
    fun applicationPackageMatchesNewNamespace() {
        assertEquals("com.dmonlab.channeler", MainActivity::class.java.packageName)
        assertEquals("com.dmonlab.channeler", ChannelerApplication::class.java.packageName)
    }
}

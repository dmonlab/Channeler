package com.dmonlab.channeler.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsSectionTest {
    @Test
    fun routesAreUniqueAndResolveFromSlug() {
        val routes = SettingsSection.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        SettingsSection.entries.forEach { section ->
            assertEquals(section, SettingsSection.fromRoute(section.route))
        }
        assertNull(SettingsSection.fromRoute("unknown"))
        assertNull(SettingsSection.fromRoute(null))
    }
}

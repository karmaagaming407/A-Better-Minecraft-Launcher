package com.abetterminecraftlauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCatalogTest {
    @Test
    fun defaultDashboardContainsUsefulStarterWidgets() {
        val widgets = defaultWidgets()
        assertTrue(widgets.isNotEmpty())
        assertEquals(WidgetKind.GAME_STATUS, widgets.first().kind)
        assertTrue(widgets.any { it.kind == WidgetKind.PERFORMANCE })
    }

    @Test
    fun widgetIdsAreUnique() {
        val ids = defaultWidgets().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}

package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.ui.layout.AdaptiveWindowLayout
import com.example.ui.layout.WindowWidthClass
import com.example.ui.theme.RemansoCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveLayoutAndStringsTest {

    @Test
    fun classifyWidth_mapsPhoneFoldableAndTabletAccurately() {
        assertEquals(WindowWidthClass.COMPACT, AdaptiveWindowLayout.classifyWidth(360f))
        assertEquals(WindowWidthClass.COMPACT, AdaptiveWindowLayout.classifyWidth(412f))
        assertEquals(WindowWidthClass.COMPACT, AdaptiveWindowLayout.classifyWidth(599.9f))

        assertEquals(WindowWidthClass.MEDIUM, AdaptiveWindowLayout.classifyWidth(600f))
        assertEquals(WindowWidthClass.MEDIUM, AdaptiveWindowLayout.classifyWidth(768f))
        assertEquals(WindowWidthClass.MEDIUM, AdaptiveWindowLayout.classifyWidth(839.9f))

        assertEquals(WindowWidthClass.EXPANDED, AdaptiveWindowLayout.classifyWidth(840f))
        assertEquals(WindowWidthClass.EXPANDED, AdaptiveWindowLayout.classifyWidth(1280f))
    }

    @Test
    fun railAndSupportingPane_respectWindowClassThresholds() {
        assertFalse(AdaptiveWindowLayout.usesNavigationRail(WindowWidthClass.COMPACT))
        assertTrue(AdaptiveWindowLayout.usesNavigationRail(WindowWidthClass.MEDIUM))
        assertTrue(AdaptiveWindowLayout.usesNavigationRail(WindowWidthClass.EXPANDED))

        assertFalse(AdaptiveWindowLayout.usesSupportingPane(WindowWidthClass.COMPACT))
        assertFalse(AdaptiveWindowLayout.usesSupportingPane(WindowWidthClass.MEDIUM))
        assertTrue(AdaptiveWindowLayout.usesSupportingPane(WindowWidthClass.EXPANDED))

        assertEquals(0f, AdaptiveWindowLayout.supportingPaneWidthDp(412f), 0.01f)
        assertEquals(0f, AdaptiveWindowLayout.supportingPaneWidthDp(720f), 0.01f)
        assertEquals(380f, AdaptiveWindowLayout.supportingPaneWidthDp(840f), 0.01f)
        assertEquals(400f, AdaptiveWindowLayout.supportingPaneWidthDp(1000f), 0.01f)
        assertEquals(460f, AdaptiveWindowLayout.supportingPaneWidthDp(1400f), 0.01f)
    }

    @Test
    fun centralizedStrings_resolveCleanlyAndStayZeroShame() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ids = listOf(
            R.string.app_name,
            R.string.rail_chat,
            R.string.rail_sigh,
            R.string.rail_search,
            R.string.rail_lock,
            R.string.cd_penumbra_mode,
            R.string.penumbra_title,
            R.string.penumbra_hint,
            R.string.strip_choosing_track,
            R.string.strip_offline_fallback,
            R.string.panel_title,
            R.string.panel_subtitle,
            R.string.panel_tab_notebook,
            R.string.panel_tab_refuge,
            R.string.panel_tab_settings,
            R.string.cd_lock_now,
            R.string.cd_search_history,
            R.string.cd_close_panel,
            R.string.action_close,
            R.string.action_cancel,
            R.string.action_back,
            R.string.action_continue,
            R.string.action_restore,
            R.string.action_wipe_all
        )
        ids.forEach { resId ->
            val value = ctx.getString(resId)
            assertTrue("String resource $resId should not be blank", value.isNotBlank())
            val lower = value.lowercase()
            RemansoCopy.forbiddenTerms.forEach { forbidden ->
                assertFalse(
                    "String '$value' contains forbidden shame term '$forbidden'",
                    lower.contains(forbidden)
                )
            }
        }
    }
}

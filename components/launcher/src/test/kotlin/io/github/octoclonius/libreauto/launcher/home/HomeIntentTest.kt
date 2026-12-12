package io.github.octoclonius.libreauto.launcher.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeIntentTest {

    @Test
    fun theHomeIntentShowsTheHome() {
        assertEquals(HomeIntentAction.SHOW_HOME, homeIntentAction("android.intent.action.MAIN"))
    }

    @Test
    fun theAllAppsIntentTogglesAllApps() {
        assertEquals(
            HomeIntentAction.TOGGLE_ALL_APPS,
            homeIntentAction("android.intent.action.ALL_APPS"),
        )
    }

    @Test
    fun anyOtherIntentShowsTheHome() {
        assertEquals(HomeIntentAction.SHOW_HOME, homeIntentAction(null))
        assertEquals(HomeIntentAction.SHOW_HOME, homeIntentAction("com.example.action.OTHER"))
    }
}

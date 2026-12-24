package io.github.octoclonius.libreauto.launcher.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeIntentTest {

    @Test
    fun theHomeIntentShowsTheHome() {
        assertEquals(HomeIntentAction.ShowHome, homeIntentAction("android.intent.action.MAIN"))
    }

    @Test
    fun theAllAppsIntentTogglesAllApps() {
        assertEquals(
            HomeIntentAction.ToggleAllApps,
            homeIntentAction("android.intent.action.ALL_APPS"),
        )
    }

    @Test
    fun anyOtherIntentShowsTheHome() {
        assertEquals(HomeIntentAction.ShowHome, homeIntentAction(null))
        assertEquals(HomeIntentAction.ShowHome, homeIntentAction("com.example.action.OTHER"))
    }
}

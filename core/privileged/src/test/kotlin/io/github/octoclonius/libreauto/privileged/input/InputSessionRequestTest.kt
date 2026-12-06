package io.github.octoclonius.libreauto.privileged.input

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class InputSessionRequestTest {

    private val app = "io.github.octoclonius.libreauto"
    private val railDisplay = 12

    @Test
    fun theAppsOwnPrivateDisplayIsAccepted() {
        assertNull(inputSessionRequestError(railDisplay, false, app, app))
    }

    @Test
    fun aDisplayTheShellCanSeeIsRefused() {
        assertNotNull(inputSessionRequestError(0, true, app, app))
        assertNotNull(inputSessionRequestError(17, true, app, app))
    }

    @Test
    fun touchesForAnotherPackageAreRefused() {
        assertNotNull(inputSessionRequestError(railDisplay, false, "com.example.other", app))
    }
}

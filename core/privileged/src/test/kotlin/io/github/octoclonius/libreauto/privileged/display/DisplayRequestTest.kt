package io.github.octoclonius.libreauto.privileged.display

import io.github.octoclonius.libreauto.car.api.START_CAR_HOME
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DisplayRequestTest {

    private val homeName = "com.example.launcher/.CarHomeActivity"
    private val home = DeclaredHome(isExported = true, START_CAR_HOME)

    @Test
    fun aDisplayWithAProtectedCarHomeIsAccepted() {
        assertNull(displayRequestError(1280, 720, 160, homeName, home))
    }

    @Test
    fun aHomeThatDoesntExistIsRefused() {
        assertNotNull(displayRequestError(1280, 720, 160, homeName, null))
    }

    @Test
    fun aHomeThatIsntACarHomeIsRefused() {
        assertNotNull(
            displayRequestError(1280, 720, 160, homeName, DeclaredHome(false, START_CAR_HOME))
        )
        assertNotNull(displayRequestError(1280, 720, 160, homeName, DeclaredHome(true, null)))
        assertNotNull(
            displayRequestError(
                1280,
                720,
                160,
                homeName,
                DeclaredHome(true, "android.permission.BIND_WALLPAPER"),
            )
        )
    }

    @Test
    fun anEmptySizeIsRefused() {
        assertNotNull(displayRequestError(0, 720, 160, homeName, home))
        assertNotNull(displayRequestError(1280, -1, 160, homeName, home))
    }

    @Test
    fun aDensityThatIsntPositiveIsRefused() {
        assertNotNull(displayRequestError(1280, 720, 0, homeName, home))
        assertNotNull(displayRequestError(1280, 720, -160, homeName, home))
    }

    @Test
    fun aResizeIsAccepted() {
        assertNull(resizeRequestError(1280, 720, 160))
    }

    @Test
    fun aResizeToAnEmptySizeOrDensityIsRefused() {
        assertNotNull(resizeRequestError(0, 720, 160))
        assertNotNull(resizeRequestError(1280, 720, 0))
    }
}

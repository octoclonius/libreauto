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
        assertNull(displayRequestError(homeName, home))
    }

    @Test
    fun aHomeThatDoesntExistIsRefused() {
        assertNotNull(displayRequestError(homeName, null))
    }

    @Test
    fun aHomeThatIsntACarHomeIsRefused() {
        assertNotNull(displayRequestError(homeName, DeclaredHome(false, START_CAR_HOME)))
        assertNotNull(displayRequestError(homeName, DeclaredHome(true, null)))
        assertNotNull(
            displayRequestError(homeName, DeclaredHome(true, "android.permission.BIND_WALLPAPER"))
        )
    }
}

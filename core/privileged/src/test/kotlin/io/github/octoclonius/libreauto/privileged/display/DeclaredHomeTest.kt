package io.github.octoclonius.libreauto.privileged.display

import io.github.octoclonius.libreauto.car.api.CarLauncherContract
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeclaredHomeTest {

    private val homeName = "com.example.launcher/.CarHomeActivity"
    private val home =
        DeclaredHome(isExported = true, CarLauncherContract.START_CAR_HOME_PERMISSION)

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
        assertNotNull(
            displayRequestError(
                homeName,
                DeclaredHome(false, CarLauncherContract.START_CAR_HOME_PERMISSION),
            )
        )
        assertNotNull(displayRequestError(homeName, DeclaredHome(true, null)))
        assertNotNull(
            displayRequestError(homeName, DeclaredHome(true, "android.permission.BIND_WALLPAPER"))
        )
    }
}

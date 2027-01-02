package io.github.octoclonius.libreauto.projection.roles

import io.github.octoclonius.libreauto.car.api.CarLauncherContract
import io.github.octoclonius.libreauto.car.api.CarSystemUiContract
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeclaredComponentTest {

    companion object {
        private const val STANDARD = 0
        private const val SINGLE_TOP = 1
        private const val SINGLE_TASK = 2
        private const val SINGLE_INSTANCE = 3
        private const val SINGLE_INSTANCE_PER_TASK = 4
    }

    private val home =
        DeclaredComponent(isExported = true, CarLauncherContract.START_CAR_HOME_PERMISSION)

    @Test
    fun anExportedServiceRequiringTheRolesPermissionIsValid() {
        assertNull(
            serviceDeclarationError(
                DeclaredComponent(isExported = true, CarLauncherContract.BIND_PERMISSION),
                CarLauncherContract.BIND_PERMISSION,
            )
        )
        assertNull(
            serviceDeclarationError(
                DeclaredComponent(isExported = true, CarSystemUiContract.BIND_PERMISSION),
                CarSystemUiContract.BIND_PERMISSION,
            )
        )
    }

    @Test
    fun onlyLibreAutoMayBindTheService() {
        for (unprotected in
            listOf(
                DeclaredComponent(isExported = false, CarSystemUiContract.BIND_PERMISSION),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, CarLauncherContract.BIND_PERMISSION),
            )) {
            assertNotNull(serviceDeclarationError(unprotected, CarSystemUiContract.BIND_PERMISSION))
        }
    }

    @Test
    fun aProtectedHomeIsValid() {
        assertNull(carHomeDeclarationError(home, STANDARD))
        assertNull(carHomeDeclarationError(home, SINGLE_TOP))
        assertNull(carHomeDeclarationError(home, SINGLE_INSTANCE_PER_TASK))
    }

    @Test
    fun onlyLibreAutoMayStartTheCarHome() {
        for (unprotected in
            listOf(
                DeclaredComponent(
                    isExported = false,
                    CarLauncherContract.START_CAR_HOME_PERMISSION,
                ),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, CarLauncherContract.BIND_PERMISSION),
            )) {
            assertNotNull(carHomeDeclarationError(unprotected, STANDARD))
        }
    }

    @Test
    fun aCarHomeAndroidWouldReplaceIsRefused() {
        assertNotNull(carHomeDeclarationError(home, SINGLE_TASK))
        assertNotNull(carHomeDeclarationError(home, SINGLE_INSTANCE))
    }
}

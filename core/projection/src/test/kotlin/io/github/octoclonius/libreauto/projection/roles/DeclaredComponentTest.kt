package io.github.octoclonius.libreauto.projection.roles

import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.BIND_CAR_SYSTEM_UI_SERVICE
import io.github.octoclonius.libreauto.car.api.START_CAR_HOME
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

    private val home = DeclaredComponent(isExported = true, START_CAR_HOME)

    @Test
    fun anExportedServiceRequiringTheRolesPermissionIsValid() {
        assertNull(
            serviceDeclarationError(
                DeclaredComponent(isExported = true, BIND_CAR_LAUNCHER_SERVICE),
                BIND_CAR_LAUNCHER_SERVICE,
            )
        )
        assertNull(
            serviceDeclarationError(
                DeclaredComponent(isExported = true, BIND_CAR_SYSTEM_UI_SERVICE),
                BIND_CAR_SYSTEM_UI_SERVICE,
            )
        )
    }

    @Test
    fun onlyLibreAutoMayBindTheService() {
        for (unprotected in
            listOf(
                DeclaredComponent(isExported = false, BIND_CAR_SYSTEM_UI_SERVICE),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, BIND_CAR_LAUNCHER_SERVICE),
            )) {
            assertNotNull(serviceDeclarationError(unprotected, BIND_CAR_SYSTEM_UI_SERVICE))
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
                DeclaredComponent(isExported = false, START_CAR_HOME),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, BIND_CAR_LAUNCHER_SERVICE),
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

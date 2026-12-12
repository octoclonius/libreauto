package io.github.octoclonius.libreauto.projection.roles

import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.START_CAR_HOME
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CarLauncherDeclarationTest {

    private companion object {
        const val STANDARD = 0
        const val SINGLE_TOP = 1
        const val SINGLE_TASK = 2
        const val SINGLE_INSTANCE = 3
        const val SINGLE_INSTANCE_PER_TASK = 4
    }

    private val service = DeclaredComponent(isExported = true, BIND_CAR_LAUNCHER_SERVICE)
    private val home = DeclaredComponent(isExported = true, START_CAR_HOME)

    @Test
    fun aProtectedServiceAndHomeAreValid() {
        assertNull(carLauncherDeclarationError(service, home, STANDARD))
        assertNull(carLauncherDeclarationError(service, home, SINGLE_TOP))
        assertNull(carLauncherDeclarationError(service, home, SINGLE_INSTANCE_PER_TASK))
    }

    @Test
    fun onlyLibreAutoMayBindTheService() {
        for (unprotected in
            listOf(
                DeclaredComponent(isExported = false, BIND_CAR_LAUNCHER_SERVICE),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, START_CAR_HOME),
            )) {
            assertNotNull(carLauncherDeclarationError(unprotected, home, STANDARD))
        }
    }

    @Test
    fun onlyLibreAutoMayStartTheCarHome() {
        for (unprotected in
            listOf(
                DeclaredComponent(isExported = false, START_CAR_HOME),
                DeclaredComponent(isExported = true, null),
                DeclaredComponent(isExported = true, BIND_CAR_LAUNCHER_SERVICE),
            )) {
            assertNotNull(carLauncherDeclarationError(service, unprotected, STANDARD))
        }
    }

    @Test
    fun aCarHomeAndroidWouldReplaceIsRefused() {
        assertNotNull(carLauncherDeclarationError(service, home, SINGLE_TASK))
        assertNotNull(carLauncherDeclarationError(service, home, SINGLE_INSTANCE))
    }
}

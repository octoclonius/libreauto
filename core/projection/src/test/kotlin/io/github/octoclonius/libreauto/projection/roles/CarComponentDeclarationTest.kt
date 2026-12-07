package io.github.octoclonius.libreauto.projection.roles

import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.BIND_CAR_SYSTEM_UI_SERVICE
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CarComponentDeclarationTest {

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
}

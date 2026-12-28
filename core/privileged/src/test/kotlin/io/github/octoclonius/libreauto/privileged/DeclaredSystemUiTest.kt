package io.github.octoclonius.libreauto.privileged

import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.BIND_CAR_SYSTEM_UI_SERVICE
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeclaredSystemUiTest {

    private val packageName = "com.example.systemui"
    private val uid = 10100

    @Test
    fun aServiceOnlyLibreAutoMayBindIsACarSystemUi() {
        assertNull(
            systemUiRequestError(
                packageName,
                DeclaredSystemUi(isExported = true, BIND_CAR_SYSTEM_UI_SERVICE, uid),
            )
        )
    }

    @Test
    fun aServiceOtherAppsMayBindIsRefused() {
        for (unprotected in
            listOf(
                DeclaredSystemUi(isExported = false, BIND_CAR_SYSTEM_UI_SERVICE, uid),
                DeclaredSystemUi(isExported = true, null, uid),
                DeclaredSystemUi(isExported = true, BIND_CAR_LAUNCHER_SERVICE, uid),
            )) {
            assertNotNull(systemUiRequestError(packageName, unprotected))
        }
    }

    @Test
    fun aPackageWithoutTheServiceIsRefused() {
        assertNotNull(systemUiRequestError(packageName, null))
    }
}

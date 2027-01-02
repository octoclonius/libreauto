package io.github.octoclonius.libreauto.privileged

import io.github.octoclonius.libreauto.car.api.CarLauncherContract
import io.github.octoclonius.libreauto.car.api.CarSystemUiContract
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
                DeclaredSystemUi(isExported = true, CarSystemUiContract.BIND_PERMISSION, uid),
            )
        )
    }

    @Test
    fun aServiceOtherAppsMayBindIsRefused() {
        for (unprotected in
            listOf(
                DeclaredSystemUi(isExported = false, CarSystemUiContract.BIND_PERMISSION, uid),
                DeclaredSystemUi(isExported = true, null, uid),
                DeclaredSystemUi(isExported = true, CarLauncherContract.BIND_PERMISSION, uid),
            )) {
            assertNotNull(systemUiRequestError(packageName, unprotected))
        }
    }

    @Test
    fun aPackageWithoutTheServiceIsRefused() {
        assertNotNull(systemUiRequestError(packageName, null))
    }
}

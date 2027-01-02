package io.github.octoclonius.libreauto.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ModuleRulesTest {

    @Test
    fun coreModulesFollowTheTable() {
        assertNull(moduleRuleViolation(":core:projection", ":core:protocol"))
        assertNull(moduleRuleViolation(":core:projection", ":core:privileged-api"))
        assertNull(moduleRuleViolation(":core:privileged", ":core:privileged-api"))
        assertNull(moduleRuleViolation(":core:projection", ":shared:teardown"))
        assertNull(moduleRuleViolation(":core:projection", ":shared:telecom"))
        assertNull(moduleRuleViolation(":core:phone-ui", ":shared:phone-designsystem"))
        assertNull(moduleRuleViolation(":core:projection", ":shared:datastore"))
        assertNull(moduleRuleViolation(":core:projection", ":api:car-api"))
        assertNull(moduleRuleViolation(":core:privileged", ":api:car-api"))
        assertNull(moduleRuleViolation(":core:privileged", ":shared:teardown"))
        assertNull(moduleRuleViolation(":core:privileged", ":shared:bluetooth"))
        assertNull(moduleRuleViolation(":core:projection", ":shared:bluetooth"))
        assertNull(moduleRuleViolation(":core:app", ":core:privileged"))
        assertNull(moduleRuleViolation(":core:protocol", ":core:protocol"))
    }

    @Test
    fun coreModulesMayNotDependUpOrSideways() {
        assertEquals(
            ":core:protocol may not depend on :core:projection",
            moduleRuleViolation(":core:protocol", ":core:projection"),
        )
        assertEquals(
            ":core:phone-ui may not depend on :core:privileged",
            moduleRuleViolation(":core:phone-ui", ":core:privileged"),
        )
        assertEquals(
            ":core:projection may not depend on :core:privileged",
            moduleRuleViolation(":core:projection", ":core:privileged"),
        )
        assertEquals(
            ":core:protocol may not depend on :shared:datastore",
            moduleRuleViolation(":core:protocol", ":shared:datastore"),
        )
    }

    @Test
    fun componentsReachOnlyTheApiAndSharedModules() {
        assertNull(moduleRuleViolation(":components:launcher", ":api:car-component"))
        assertEquals(
            ":components:launcher may not depend on :api:car-api",
            moduleRuleViolation(":components:launcher", ":api:car-api"),
        )
        assertNull(moduleRuleViolation(":components:launcher", ":shared:car-designsystem"))
        assertNull(moduleRuleViolation(":components:systemui", ":shared:telecom"))
        assertEquals(
            ":components:systemui may not depend on :core:projection",
            moduleRuleViolation(":components:systemui", ":core:projection"),
        )
        assertEquals(
            ":components:launcher may not depend on :core:projection",
            moduleRuleViolation(":components:launcher", ":core:projection"),
        )
        assertEquals(
            ":components:launcher may not depend on :components:systemui",
            moduleRuleViolation(":components:launcher", ":components:systemui"),
        )
    }

    @Test
    fun sharedAndApiModulesStayBelowEverythingElse() {
        assertNull(moduleRuleViolation(":shared:car-designsystem", ":shared:datastore"))
        assertNull(moduleRuleViolation(":api:car-component", ":api:car-api"))
        assertEquals(
            ":shared:car-designsystem may not depend on :api:car-api",
            moduleRuleViolation(":shared:car-designsystem", ":api:car-api"),
        )
        assertEquals(
            ":api:car-api may not depend on :shared:datastore",
            moduleRuleViolation(":api:car-api", ":shared:datastore"),
        )
        assertEquals(
            ":api:car-api may not depend on :api:car-component",
            moduleRuleViolation(":api:car-api", ":api:car-component"),
        )
        assertEquals(
            ":core:app may not depend on :components:launcher",
            moduleRuleViolation(":core:app", ":components:launcher"),
        )
    }
}

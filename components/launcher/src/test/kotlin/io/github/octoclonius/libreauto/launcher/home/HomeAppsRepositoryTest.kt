package io.github.octoclonius.libreauto.launcher.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeAppsRepositoryTest {

    private val apps = listOf("maps", "music", "podcasts", "messages")

    @Test
    fun anAddedAppGoesWhereItWasDropped() {
        assertEquals(
            listOf("maps", "phone", "music", "podcasts", "messages"),
            withDropped(apps, "phone", null, 1),
        )
    }

    @Test
    fun anAddedAppPastTheEndIsAppended() {
        assertEquals(apps + "phone", withDropped(apps, "phone", null, 9))
    }

    @Test
    fun theSameAppCanBeAddedTwice() {
        assertEquals(apps + "maps", withDropped(apps, "maps", null, 4))
    }

    @Test
    fun anAppFromAllAppsDroppedOnRemoveChangesNothing() {
        assertEquals(apps, withDropped(apps, "phone", null, null))
    }

    @Test
    fun anAppMovedForwardLandsOnTheTargetCell() {
        assertEquals(
            listOf("music", "podcasts", "maps", "messages"),
            withDropped(apps, "maps", 0, 2),
        )
    }

    @Test
    fun anAppMovedBackLandsOnTheTargetCell() {
        assertEquals(
            listOf("maps", "messages", "music", "podcasts"),
            withDropped(apps, "messages", 3, 1),
        )
    }

    @Test
    fun anAppMovedPastTheEndGoesLast() {
        assertEquals(
            listOf("music", "podcasts", "messages", "maps"),
            withDropped(apps, "maps", 0, 4),
        )
    }

    @Test
    fun aRemovedAppLeavesNoGap() {
        assertEquals(listOf("maps", "podcasts", "messages"), withDropped(apps, "music", 1, null))
    }

    @Test
    fun movingOrRemovingAMissingIndexChangesNothing() {
        assertEquals(apps, withDropped(apps, "maps", 7, 0))
        assertEquals(apps, withDropped(apps, "maps", 7, null))
    }
}

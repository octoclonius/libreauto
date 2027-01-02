package io.github.octoclonius.libreauto.systemui.rail

import android.os.UserHandle
import io.github.octoclonius.libreauto.car.component.CarTask
import io.github.octoclonius.libreauto.systemui.CarTasksState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RailAppsTest {

    private val user = UserHandle.getUserHandleForUid(10_000)
    private val maps = 1
    private val music = 2
    private val podcasts = 3
    private val messages = 4
    private val video = 5

    private fun open(vararg ids: Int, front: Int?, onCluster: Int? = null): CarTasksState =
        CarTasksState(
            ids.map { CarTask(it, "app$it", user, it == onCluster, it == front) },
            isAppInFront = front != null,
        )

    private fun List<CarTask>.ids(): List<Int> = map { it.taskId }

    @Test
    fun aNewAppGoesOnTop() {
        val next = railOrder(listOf(maps), open(music, maps, front = music), MAX_RAIL_APPS)
        assertEquals(listOf(music, maps), next.ids())
    }

    @Test
    fun switchingToAShownAppKeepsTheOrder() {
        val next = railOrder(listOf(music, maps), open(maps, music, front = maps), MAX_RAIL_APPS)
        assertEquals(listOf(music, maps), next.ids())
    }

    @Test
    fun aClosedAppLeavesAndTheRestMoveUp() {
        val next = railOrder(listOf(music, maps, podcasts), open(music, podcasts, front = music), 2)
        assertEquals(listOf(music, podcasts), next.ids())
    }

    @Test
    fun switchingToAnAppBeyondTheShownSlotsMovesItOnTop() {
        val next =
            railOrder(
                listOf(video, messages, podcasts, music, maps),
                open(maps, video, messages, podcasts, music, front = maps),
                MAX_RAIL_APPS,
            )
        assertEquals(listOf(maps, video, messages, podcasts, music), next.ids())
    }

    @Test
    fun theHomeInFrontKeepsTheOrder() {
        val next = railOrder(listOf(music, maps), open(maps, music, front = null), MAX_RAIL_APPS)
        assertEquals(listOf(music, maps), next.ids())
    }

    @Test
    fun aClosedAppLeavesBeforeTheCarReportsIt() {
        val state = withoutClosed(open(maps, music, front = maps), setOf(maps))
        assertEquals(listOf(music), state.tasks.ids())
        assertEquals(null, state.frontTaskId)
    }

    @Test
    fun theSavedOrderComesBackAtPlugIn() {
        val next =
            railOrder(
                listOf(music, maps),
                open(maps, music, front = maps),
                MAX_RAIL_APPS,
            )
        assertEquals(listOf(music, maps), next.ids())
    }

    @Test
    fun savedAppsThatAreGoneAreSkipped() {
        val next =
            railOrder(
                listOf(podcasts, music, maps),
                open(maps, music, front = maps),
                MAX_RAIL_APPS,
            )
        assertEquals(listOf(music, maps), next.ids())
    }

    @Test
    fun anAppKeepsItsPlaceWhenItMovesToTheCluster() {
        val next =
            railOrder(
                listOf(music, maps),
                open(maps, music, front = null, onCluster = maps),
                MAX_RAIL_APPS,
            )
        assertEquals(listOf(music, maps), next.ids())
    }
}

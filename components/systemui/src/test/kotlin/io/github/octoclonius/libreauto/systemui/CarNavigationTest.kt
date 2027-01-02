package io.github.octoclonius.libreauto.systemui

import android.os.UserHandle
import io.github.octoclonius.libreauto.car.component.CarTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CarNavigationTest {

    private val user = UserHandle.getUserHandleForUid(10_000)
    private val video = CarTask(1, "video", user, false, true)
    private val music = CarTask(2, "music", user, false, false)
    private val maps = CarTask(3, "maps", user, true, false)
    private val tasks = CarTasksState(listOf(video, music, maps), isAppInFront = true)

    @Test
    fun tappingTheAppInFrontMovesItToTheCluster() {
        assertTrue(
            movesToCluster(video.taskId, tasks, isAppCovered = false, isClusterProjected = true)
        )
    }

    @Test
    fun tappingAnAppBehindShowsIt() {
        assertFalse(
            movesToCluster(music.taskId, tasks, isAppCovered = false, isClusterProjected = true)
        )
    }

    @Test
    fun tappingTheClustersAppBringsItBack() {
        assertFalse(
            movesToCluster(maps.taskId, tasks, isAppCovered = false, isClusterProjected = true)
        )
    }

    @Test
    fun theAppInFrontStaysWhileTheCarDoesNotShowTheClustersVideo() {
        assertFalse(
            movesToCluster(video.taskId, tasks, isAppCovered = false, isClusterProjected = false)
        )
    }

    @Test
    fun tappingTheAppUnderTheCallScreenOnlyUncoversIt() {
        assertFalse(
            movesToCluster(video.taskId, tasks, isAppCovered = true, isClusterProjected = true)
        )
    }

    @Test
    fun theAppOnTheClusterComesBackWhenAnotherMovesThere() {
        assertEquals(listOf(maps), replacedOnCluster(tasks))
    }

    @Test
    fun theClustersTopAppComesBackLastToEndUpInFront() {
        val weather = CarTask(4, "weather", user, true, false)
        val tasks = CarTasksState(listOf(video, maps, weather), isAppInFront = true)
        assertEquals(listOf(weather, maps), replacedOnCluster(tasks))
    }
}

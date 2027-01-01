package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CarNavigationTest {

    private val video = CarTask(1, "video", 10_001, false, true)
    private val music = CarTask(2, "music", 10_002, false, false)
    private val maps = CarTask(3, "maps", 10_003, true, false)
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
}

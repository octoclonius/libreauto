package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MovesToClusterTest {

    private val video = CarTask(1, "video", false)
    private val music = CarTask(2, "music", false)
    private val maps = CarTask(3, "maps", true)
    private val tasks = CarTasksState(listOf(video, music, maps), video.taskId)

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

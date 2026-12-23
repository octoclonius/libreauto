package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OpenCarTasksTest {

    private val maps = SavedTask(42, "org.example.maps")
    private val music = SavedTask(7, "org.example.music")
    private val video = SavedTask(1300, "org.example.video")

    @Test
    fun openTasksAreKeptAsSaved() {
        val tasks = OpenTasks(listOf(maps, music, video), 7)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun theHomeInFrontIsKept() {
        val tasks = OpenTasks(listOf(maps, music), null)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun repeatedTasksAreKeptOnce() {
        assertEquals(
            OpenTasks(listOf(maps, music), 42),
            OpenTasks(listOf(maps, music, maps), 42).sanitized(),
        )
    }

    @Test
    fun aTaskSavedTwiceKeepsItsFirstPackage() {
        assertEquals(
            OpenTasks(listOf(maps), 42),
            OpenTasks(listOf(maps, SavedTask(42, "org.example.other")), 42).sanitized(),
        )
    }

    @Test
    fun aFrontTaskOutsideTheTasksIsDropped() {
        assertEquals(OpenTasks(listOf(maps), null), OpenTasks(listOf(maps), 9).sanitized())
    }

    @Test
    fun theClustersTaskIsKept() {
        val tasks = OpenTasks(listOf(maps, music), 7, 42)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun aClusterTaskOutsideTheTasksIsDropped() {
        assertEquals(
            OpenTasks(listOf(maps), 42, null),
            OpenTasks(listOf(maps), 42, 9).sanitized(),
        )
    }

    @Test
    fun theAppOnTheClusterIsSaved() {
        val state = CarTasksState(listOf(CarTask(42, maps.packageName, true)), null)
        assertEquals(OpenTasks(listOf(maps), null, 42), openTasks(state, null))
    }

    @Test
    fun theClustersAppIsRememberedUntilTheCarShowsTheCluster() {
        val behindTheHome = CarTasksState(listOf(CarTask(42, maps.packageName, false)), null)
        assertEquals(OpenTasks(listOf(maps), null, 42), openTasks(behindTheHome, 42))
    }

    @Test
    fun anotherAppOnTheClusterReplacesTheRememberedOne() {
        val state =
            CarTasksState(
                listOf(
                    CarTask(42, maps.packageName, false),
                    CarTask(7, music.packageName, true),
                ),
                42,
            )
        assertEquals(7, openTasks(state, 42).clusterTaskId)
    }

    @Test
    fun aRememberedClusterAppThatWasClosedIsForgotten() {
        val state = CarTasksState(listOf(CarTask(7, music.packageName, false)), null)
        assertEquals(null, openTasks(state, 42).sanitized().clusterTaskId)
    }
}

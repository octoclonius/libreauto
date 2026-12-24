package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SavedTasksTest {

    private val maps = SavedTask(42, "org.example.maps")
    private val music = SavedTask(7, "org.example.music")
    private val video = SavedTask(1300, "org.example.video")

    @Test
    fun savedTasksAreReadBackAsSaved() {
        val tasks = SavedTasks(listOf(maps, music, video), 7)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun theHomeInFrontIsKept() {
        val tasks = SavedTasks(listOf(maps, music), null)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun repeatedTasksAreKeptOnce() {
        assertEquals(
            SavedTasks(listOf(maps, music), 42),
            SavedTasks(listOf(maps, music, maps), 42).sanitized(),
        )
    }

    @Test
    fun aTaskSavedTwiceKeepsItsFirstPackage() {
        assertEquals(
            SavedTasks(listOf(maps), 42),
            SavedTasks(listOf(maps, SavedTask(42, "org.example.other")), 42).sanitized(),
        )
    }

    @Test
    fun aFrontTaskOutsideTheTasksIsDropped() {
        assertEquals(SavedTasks(listOf(maps), null), SavedTasks(listOf(maps), 9).sanitized())
    }

    @Test
    fun theClustersTaskIsKept() {
        val tasks = SavedTasks(listOf(maps, music), 7, 42)
        assertEquals(tasks, tasks.sanitized())
    }

    @Test
    fun aClusterTaskOutsideTheTasksIsDropped() {
        assertEquals(
            SavedTasks(listOf(maps), 42, null),
            SavedTasks(listOf(maps), 42, 9).sanitized(),
        )
    }

    @Test
    fun theAppOnTheClusterIsSaved() {
        val state = CarTasksState(listOf(CarTask(42, maps.packageName, true, false)), false)
        assertEquals(SavedTasks(listOf(maps), null, 42), savedTasks(state, null))
    }

    @Test
    fun theClustersAppIsSavedUntilTheCarShowsTheCluster() {
        val behindTheHome =
            CarTasksState(listOf(CarTask(42, maps.packageName, false, false)), false)
        assertEquals(SavedTasks(listOf(maps), null, 42), savedTasks(behindTheHome, 42))
    }

    @Test
    fun anotherAppOnTheClusterReplacesTheSavedOne() {
        val state =
            CarTasksState(
                listOf(
                    CarTask(42, maps.packageName, false, true),
                    CarTask(7, music.packageName, true, false),
                ),
                true,
            )
        assertEquals(SavedTasks(listOf(maps, music), 42, 7), savedTasks(state, 42))
    }

    @Test
    fun aSavedClusterAppThatWasClosedIsForgotten() {
        val state = CarTasksState(listOf(CarTask(7, music.packageName, false, false)), false)
        assertEquals(null, savedTasks(state, 42).sanitized().clusterTaskId)
    }
}

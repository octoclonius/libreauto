package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SavedTasksTest {

    private val maps = SavedTask(42, "org.example.maps")
    private val music = SavedTask(7, "org.example.music")

    @Test
    fun theAppOnTheClusterIsSaved() {
        val state = CarTasksState(listOf(CarTask(42, maps.packageName, 10_042, true, false)), false)
        assertEquals(SavedTasks(listOf(maps), null, 42), savedTasks(state, null))
    }

    @Test
    fun theClustersAppIsSavedUntilTheCarShowsTheCluster() {
        val behindTheHome =
            CarTasksState(listOf(CarTask(42, maps.packageName, 10_042, false, false)), false)
        assertEquals(SavedTasks(listOf(maps), null, 42), savedTasks(behindTheHome, 42))
    }

    @Test
    fun anotherAppOnTheClusterReplacesTheSavedOne() {
        val state =
            CarTasksState(
                listOf(
                    CarTask(42, maps.packageName, 10_042, false, true),
                    CarTask(7, music.packageName, 10_007, true, false),
                ),
                true,
            )
        assertEquals(SavedTasks(listOf(maps, music), 42, 7), savedTasks(state, 42))
    }
}

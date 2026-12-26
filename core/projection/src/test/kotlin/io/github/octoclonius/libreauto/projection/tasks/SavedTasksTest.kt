package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SavedTasksTest {

    private val maps = SavedTask(42, "org.example.maps")
    private val music = SavedTask(7, "org.example.music")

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
}

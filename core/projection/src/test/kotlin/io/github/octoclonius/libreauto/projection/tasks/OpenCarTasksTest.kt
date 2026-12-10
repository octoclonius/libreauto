package io.github.octoclonius.libreauto.projection.tasks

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
}

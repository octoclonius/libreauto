package io.github.octoclonius.libreauto.privileged.tasks

import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.NO_TASK
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TaskRequestTest {

    @Test
    fun aTaskOnTheCarDisplayIsAccepted() {
        assertNull(taskRequestError(42, setOf(41, 42)))
    }

    @Test
    fun aTaskThatIsNotOnTheCarDisplayIsRefused() {
        assertNotNull(taskRequestError(43, setOf(41, 42)))
    }

    @Test
    fun tasksToBringBackAreAccepted() {
        assertNull(restoreRequestError(listOf(41, 42), 41))
    }

    @Test
    fun tasksWithoutAFrontTaskAreAccepted() {
        assertNull(restoreRequestError(listOf(41, 42), NO_TASK))
    }

    @Test
    fun noTasksAreAccepted() {
        assertNull(restoreRequestError(emptyList(), NO_TASK))
    }

    @Test
    fun repeatedTasksAreRefused() {
        assertNotNull(restoreRequestError(listOf(41, 41), NO_TASK))
    }

    @Test
    fun aFrontTaskOutsideTheTasksIsRefused() {
        assertNotNull(restoreRequestError(listOf(41, 42), 43))
    }

    @Test
    fun tasksThatStillBelongToTheirAppsAreBroughtBack() {
        assertEquals(
            setOf(41, 42),
            restorableTaskIds(
                listOf(DisplayTask(41, "org.example.maps"), DisplayTask(42, "org.example.music")),
                mapOf(
                    41 to "org.example.maps",
                    42 to "org.example.music",
                    43 to "org.example.bank",
                ),
            ),
        )
    }

    @Test
    fun aTaskNowHeldByAnotherAppIsNotBroughtBack() {
        assertEquals(
            setOf(42),
            restorableTaskIds(
                listOf(DisplayTask(41, "org.example.maps"), DisplayTask(42, "org.example.music")),
                mapOf(41 to "org.example.bank", 42 to "org.example.music"),
            ),
        )
    }

    @Test
    fun aTaskThatIsGoneIsNotBroughtBack() {
        assertEquals(
            emptySet<Int>(),
            restorableTaskIds(listOf(DisplayTask(41, "org.example.maps")), emptyMap()),
        )
    }

    @Test
    fun anAppMovedToTheClusterReplacesTheOneThere() {
        val tasks = listOf(DisplayTask(41, "maps", isOnCluster = true), DisplayTask(42, "music"))
        assertEquals(listOf(41), replacedOnCluster(tasks, 42))
    }

    @Test
    fun theClustersTopTaskIsReplacedLastToEndUpInFront() {
        val tasks =
            listOf(
                DisplayTask(41, "browser", isOnCluster = true),
                DisplayTask(42, "maps", isOnCluster = true),
                DisplayTask(43, "music"),
            )
        assertEquals(listOf(42, 41), replacedOnCluster(tasks, 43))
    }

    @Test
    fun anAppAlreadyOnTheClusterReplacesNothing() {
        val tasks = listOf(DisplayTask(41, "maps", isOnCluster = true))
        assertEquals(emptyList<Int>(), replacedOnCluster(tasks, 41))
    }
}

package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CarTasksTest {

    private val home = "io.github.octoclonius.libreauto"
    private val systemUi = "io.github.octoclonius.libreauto.systemui"
    private val maps = DisplayTask(1, "maps", uid = 10_001)

    private val CarTasksState.frontTaskId: Int?
        get() = tasks.singleOrNull { it.isInFront }?.taskId

    @Test
    fun theHomeIsLeftOut() {
        val state = carTasks(listOf(maps, DisplayTask(2, home)), home, systemUi)
        assertEquals(listOf(CarTask(1, "maps", 10_001, false, true)), state.tasks)
    }

    @Test
    fun theSystemUiIsLeftOut() {
        val state = carTasks(listOf(DisplayTask(3, systemUi), maps), home, systemUi)
        assertEquals(listOf(CarTask(1, "maps", 10_001, false, true)), state.tasks)
    }

    @Test
    fun theTopAppIsInFront() {
        val state =
            carTasks(listOf(DisplayTask(1, "maps"), DisplayTask(2, "music")), home, systemUi)
        assertEquals(1, state.frontTaskId)
        assertEquals(true, state.isAppInFront)
    }

    @Test
    fun theAppUnderTheSystemUiIsInFront() {
        val state =
            carTasks(
                listOf(DisplayTask(3, systemUi), DisplayTask(1, "maps"), DisplayTask(2, home)),
                home,
                systemUi,
            )
        assertEquals(1, state.frontTaskId)
        assertEquals(true, state.isAppInFront)
    }

    @Test
    fun nothingIsInFrontWhileTheHomeIsOnTop() {
        val state = carTasks(listOf(DisplayTask(2, home), DisplayTask(1, "maps")), home, systemUi)
        assertEquals(null, state.frontTaskId)
        assertEquals(false, state.isAppInFront)
    }

    @Test
    fun nothingIsInFrontWhileTheHomeIsUnderTheSystemUi() {
        val state =
            carTasks(
                listOf(DisplayTask(3, systemUi), DisplayTask(2, home), DisplayTask(1, "maps")),
                home,
                systemUi,
            )
        assertEquals(null, state.frontTaskId)
        assertEquals(false, state.isAppInFront)
    }

    @Test
    fun nothingIsInFrontWhileTheHomeIsOnTopOfALauncherThatIsAlsoTheSystemUi() {
        val state = carTasks(listOf(DisplayTask(2, home), DisplayTask(1, "maps")), home, home)
        assertEquals(null, state.frontTaskId)
        assertEquals(false, state.isAppInFront)
    }

    @Test
    fun noTasksMeansNothingInFront() {
        assertEquals(CarTasksState.NONE, carTasks(emptyList(), home, systemUi))
    }

    @Test
    fun onlyTheSystemUiMeansNothingInFront() {
        assertEquals(CarTasksState.NONE, carTasks(listOf(DisplayTask(3, systemUi)), home, systemUi))
    }

    @Test
    fun theHomeIsStartedOnceItsTaskIsThere() {
        val restored = listOf(DisplayTask(1, "maps"), DisplayTask(2, home))
        assertEquals(true, carTasks(restored, home, systemUi).isHomeStarted)
        assertEquals(false, carTasks(listOf(DisplayTask(1, "maps")), home, systemUi).isHomeStarted)
    }

    @Test
    fun aTaskExcludedFromRecentsIsInFrontButNotListed() {
        val state =
            carTasks(
                listOf(
                    DisplayTask(5, "android", isExcludedFromRecents = true),
                    maps,
                    DisplayTask(2, home),
                ),
                home,
                systemUi,
            )
        assertEquals(listOf(CarTask(1, "maps", 10_001, false, false)), state.tasks)
        assertEquals(true, state.isAppInFront)
    }

    @Test
    fun anAppOnTheClusterIsListedButNeverInFront() {
        val state =
            carTasks(
                listOf(maps.copy(isOnCluster = true), DisplayTask(4, "music", uid = 10_004)),
                home,
                systemUi,
            )
        assertEquals(
            listOf(
                CarTask(1, "maps", 10_001, true, false),
                CarTask(4, "music", 10_004, false, true),
            ),
            state.tasks,
        )
        assertEquals(4, state.frontTaskId)
        assertEquals(true, state.isAppInFront)
    }

    @Test
    fun nothingIsInFrontWhileTheOnlyAppIsOnTheCluster() {
        val state =
            carTasks(
                listOf(DisplayTask(1, "maps", isOnCluster = true), DisplayTask(2, home)),
                home,
                systemUi,
            )
        assertEquals(null, state.frontTaskId)
        assertEquals(false, state.isAppInFront)
    }

    @Test
    fun theAppUnderTheSystemUiIsInFrontAlsoWithAnAppOnTheCluster() {
        val state =
            carTasks(
                listOf(
                    DisplayTask(1, "maps", isOnCluster = true),
                    DisplayTask(3, systemUi),
                    DisplayTask(4, "music"),
                    DisplayTask(2, home),
                ),
                home,
                systemUi,
            )
        assertEquals(4, state.frontTaskId)
        assertEquals(true, state.isAppInFront)
    }
}

package io.github.octoclonius.libreauto.privileged.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MotionActionTest {

    private val down = 0
    private val up = 1
    private val move = 2
    private val pointerDown = 5
    private val pointerUp = 6

    @Test
    fun singlePointerActionsStayAsTheyAre() {
        assertEquals(down, motionAction(down, 0))
        assertEquals(up, motionAction(up, 0))
        assertEquals(move, motionAction(move, 1))
    }

    @Test
    fun pointerActionsCarryTheirPointerIndex() {
        assertEquals(0x0105, motionAction(pointerDown, 1))
        assertEquals(0x0206, motionAction(pointerUp, 2))
    }
}

package com.iboard.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardStateMachineTest {

    private val stdConfig = InputFieldClassifier.classify(null)

    @Test
    fun `double tap shift activates caps lock and next tap turns off`() {
        val sm = KeyboardStateMachine()
        sm.onStartInput(stdConfig, "hello ", autoCapEnabled = true)
        assertEquals(ShiftState.OFF, sm.shiftState)

        assertEquals(ShiftState.ON, sm.onShiftTap(1000L))
        assertEquals(ShiftState.CAPS_LOCK, sm.onShiftTap(1200L))
        assertEquals(ShiftState.OFF, sm.onShiftTap(1500L))
    }

    @Test
    fun `auto capitalization turns on at start and after sentence ending`() {
        val sm = KeyboardStateMachine()
        sm.onStartInput(stdConfig, "", autoCapEnabled = true)
        assertEquals(ShiftState.ON, sm.shiftState)

        sm.onCharacterCommitted("H", stdConfig, "H", autoCapEnabled = true)
        assertEquals(ShiftState.OFF, sm.shiftState)

        sm.onCursorOrTextUpdated(stdConfig, "Hello. ", autoCapEnabled = true)
        assertEquals(ShiftState.ON, sm.shiftState)
    }

    @Test
    fun `double space inserts period when tapped quickly after word`() {
        val sm = KeyboardStateMachine()
        assertFalse(sm.shouldInsertDoubleSpacePeriod(1000L, "hello", doubleSpaceEnabled = true))
        assertTrue(sm.shouldInsertDoubleSpacePeriod(1250L, "hello ", doubleSpaceEnabled = true))
    }
}

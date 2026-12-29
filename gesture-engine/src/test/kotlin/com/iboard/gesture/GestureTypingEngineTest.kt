package com.iboard.gesture

import com.iboard.suggestion.SuggestionEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureTypingEngineTest {

    @Test
    fun `decodes swipe path across hello keys`() {
        val centers = buildMap {
            "qwertyuiop".forEachIndexed { idx, c -> put(c, KeyPoint(idx * 100f + 50f, 50f)) }
            "asdfghjkl".forEachIndexed { idx, c -> put(c, KeyPoint(idx * 100f + 100f, 150f)) }
            "zxcvbnm".forEachIndexed { idx, c -> put(c, KeyPoint(idx * 100f + 200f, 250f)) }
        }

        val engine = GestureTypingEngine(SuggestionEngine())
        val path = listOf(
            centers['h']!!,
            centers['e']!!,
            centers['l']!!,
            centers['o']!!
        )
        val decoded = engine.decodeGesture(
            rawPath = path,
            keyCenters = centers,
            keyUnitWidth = 100f,
            activeLanguage = "en",
            multilingualEnabled = false
        )
        assertTrue("Expected 'hello' in $decoded", decoded.any { it.equals("hello", ignoreCase = true) })
    }
}

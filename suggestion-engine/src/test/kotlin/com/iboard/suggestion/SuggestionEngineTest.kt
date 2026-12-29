package com.iboard.suggestion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    private val engine = SuggestionEngine()

    @Test
    fun `suggests autocorrect for common typo teh to the`() {
        val res = engine.suggest(
            currentWord = "teh",
            previousWord = null,
            activeLanguage = "en",
            multilingualEnabled = false,
            autocorrectEnabled = true
        )
        assertTrue(res.any { it.text.equals("the", ignoreCase = true) })
    }

    @Test
    fun `suggests indonesian bigram after terima`() {
        val res = engine.suggest(
            currentWord = "",
            previousWord = "terima",
            activeLanguage = "id",
            multilingualEnabled = true,
            autocorrectEnabled = true
        )
        assertEquals("kasih", res.first().text)
    }

    @Test
    fun `quick translator translates common phrases`() {
        assertEquals("selamat pagi", QuickTranslator.translate("good morning", "en", "id"))
        assertEquals("thank you", QuickTranslator.translate("terima kasih", "id", "en"))
    }
}

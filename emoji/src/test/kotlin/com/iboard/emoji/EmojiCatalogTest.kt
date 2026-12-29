package com.iboard.emoji

import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    @Test
    fun `search supports indonesian and english keywords`() {
        val idHits = EmojiCatalog.search("makasih")
        assertTrue(idHits.any { it.unicode == "🙏" })

        val enHits = EmojiCatalog.search("coffee")
        assertTrue(enHits.any { it.unicode == "☕" })
    }
}

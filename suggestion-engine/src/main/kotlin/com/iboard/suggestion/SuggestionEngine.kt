package com.iboard.suggestion

import kotlin.math.abs
import kotlin.math.min

data class SuggestionResult(
    val text: String,
    val isAutocorrectCandidate: Boolean = false,
    val isEmoji: Boolean = false
)

/**
 * Fast, offline-first multilingual (EN + ID) suggestion, prediction, and autocorrect engine.
 */
class SuggestionEngine(
    private val personalizedDictionary: PersonalizedDictionary? = null
) {

    private val enFreqMap: Map<String, Int> = BuiltInDictionaries.englishWords.toMap()
    private val idFreqMap: Map<String, Int> = BuiltInDictionaries.indonesianWords.toMap()

    // Approximate QWERTY layout coordinates for keyboard-proximity typo weighting
    private val keyCoords: Map<Char, Pair<Float, Float>> = buildMap {
        "qwertyuiop".forEachIndexed { idx, c -> put(c, idx.toFloat() to 0f) }
        "asdfghjkl".forEachIndexed { idx, c -> put(c, (idx + 0.5f) to 1f) }
        "zxcvbnm".forEachIndexed { idx, c -> put(c, (idx + 1.5f) to 2f) }
    }

    fun suggest(
        currentWord: String,
        previousWord: String?,
        activeLanguage: String,
        multilingualEnabled: Boolean,
        autocorrectEnabled: Boolean,
        maxSuggestions: Int = 3
    ): List<SuggestionResult> {
        val cleanCurrent = currentWord.trim()
        val lowerCurrent = cleanCurrent.lowercase()

        if (lowerCurrent.isEmpty()) {
            return predictNextWord(
                previousWord = previousWord,
                activeLanguage = activeLanguage,
                multilingualEnabled = multilingualEnabled,
                maxSuggestions = maxSuggestions
            )
        }

        val candidates = LinkedHashMap<String, Float>()
        val learned = personalizedDictionary?.words?.value.orEmpty()

        // 1. Exact & Prefix matches across active languages + learned dictionary
        fun scoreDictionaries(dict: Map<String, Int>, langBoost: Float) {
            for ((word, freq) in dict) {
                if (word.startsWith(lowerCurrent)) {
                    val exactBonus = if (word == lowerCurrent) 1.5f else 1.0f
                    val lengthPenalty = 1f / (1f + 0.08f * (word.length - lowerCurrent.length))
                    val score = freq * langBoost * exactBonus * lengthPenalty
                    candidates[word] = maxOf(candidates[word] ?: 0f, score)
                }
            }
        }

        scoreDictionaries(learned, 1.35f)
        if (activeLanguage == "id") {
            scoreDictionaries(idFreqMap, 1.25f)
            if (multilingualEnabled) scoreDictionaries(enFreqMap, 0.90f)
        } else {
            scoreDictionaries(enFreqMap, 1.25f)
            if (multilingualEnabled) scoreDictionaries(idFreqMap, 0.90f)
        }

        // 2. Autocorrect fuzzy candidates when word isn't an exact match or has few prefix hits
        var topAutocorrect: String? = null
        val primaryDict = if (activeLanguage == "id") idFreqMap else enFreqMap
        val secondaryDict = if (activeLanguage == "id") enFreqMap else idFreqMap
        val isKnownExact = learned.containsKey(lowerCurrent) ||
            primaryDict.containsKey(lowerCurrent) ||
            (multilingualEnabled && secondaryDict.containsKey(lowerCurrent))

        if (autocorrectEnabled && !isKnownExact && lowerCurrent.length >= 2) {
            var bestCorrection: String? = null
            var bestCorrectionScore = 0f

            fun checkFuzzy(dict: Map<String, Int>, langBoost: Float) {
                val maxDist = if (lowerCurrent.length <= 4) 1 else 2
                for ((word, freq) in dict) {
                    if (abs(word.length - lowerCurrent.length) > maxDist) continue
                    val dist = weightedEditDistance(lowerCurrent, word)
                    if (dist <= maxDist + 0.35f) {
                        val score = (freq * langBoost) / (1f + dist * 4.0f)
                        candidates[word] = maxOf(candidates[word] ?: 0f, score)
                        if (score > bestCorrectionScore) {
                            bestCorrectionScore = score
                            bestCorrection = word
                        }
                    }
                }
            }

            checkFuzzy(learned, 1.3f)
            if (activeLanguage == "id") {
                checkFuzzy(idFreqMap, 1.2f)
                if (multilingualEnabled) checkFuzzy(enFreqMap, 0.85f)
            } else {
                checkFuzzy(enFreqMap, 1.2f)
                if (multilingualEnabled) checkFuzzy(idFreqMap, 0.85f)
            }

            if (bestCorrection != null && bestCorrection != lowerCurrent) {
                topAutocorrect = bestCorrection
            }
        }

        val sorted = candidates.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .toMutableList()

        val results = mutableListOf<SuggestionResult>()
        val preserveUpper = cleanCurrent.firstOrNull()?.isUpperCase() == true
        val allUpper = cleanCurrent.length > 1 && cleanCurrent.all { it.isUpperCase() }

        fun formatCase(word: String): String = when {
            allUpper -> word.uppercase()
            preserveUpper -> word.replaceFirstChar { it.uppercase() }
            else -> word
        }

        // Put autocorrect candidate prominently if present
        if (topAutocorrect != null) {
            val formatted = formatCase(topAutocorrect!!)
            results += SuggestionResult(formatted, isAutocorrectCandidate = true)
            sorted.remove(topAutocorrect)
        }

        // Emoji quick hint if typed word matches an emoji trigger
        val emojiHit = BuiltInDictionaries.emojiKeywordMap[lowerCurrent]
        if (emojiHit != null && results.size < maxSuggestions) {
            results += SuggestionResult(emojiHit, isEmoji = true)
        }

        for (word in sorted) {
            if (results.size >= maxSuggestions) break
            val formatted = formatCase(word)
            if (results.none { it.text.equals(formatted, ignoreCase = true) }) {
                results += SuggestionResult(formatted)
            }
        }

        // Ensure current verbatim word appears as an option if nothing matched
        if (results.isEmpty()) {
            results += SuggestionResult(cleanCurrent)
        }

        return results.take(maxSuggestions)
    }

    fun findAutocorrectReplacement(
        word: String,
        activeLanguage: String,
        multilingualEnabled: Boolean
    ): String? {
        val clean = word.trim()
        if (clean.length < 2) return null
        val lower = clean.lowercase()
        val learned = personalizedDictionary?.words?.value.orEmpty()
        val primaryDict = if (activeLanguage == "id") idFreqMap else enFreqMap
        val secondaryDict = if (activeLanguage == "id") enFreqMap else idFreqMap
        if (learned.containsKey(lower) ||
            primaryDict.containsKey(lower) ||
            (multilingualEnabled && secondaryDict.containsKey(lower))
        ) {
            return null
        }
        val hits = suggest(
            currentWord = clean,
            previousWord = null,
            activeLanguage = activeLanguage,
            multilingualEnabled = multilingualEnabled,
            autocorrectEnabled = true,
            maxSuggestions = 1
        )
        val first = hits.firstOrNull() ?: return null
        return if (first.isAutocorrectCandidate && !first.text.equals(clean, ignoreCase = true)) {
            first.text
        } else {
            null
        }
    }

    private fun predictNextWord(
        previousWord: String?,
        activeLanguage: String,
        multilingualEnabled: Boolean,
        maxSuggestions: Int
    ): List<SuggestionResult> {
        val prev = previousWord?.trim()?.lowercase().orEmpty()
        val hits = mutableListOf<String>()

        if (prev.isNotEmpty()) {
            if (activeLanguage == "id") {
                BuiltInDictionaries.indonesianBigrams[prev]?.let { hits.addAll(it) }
                if (multilingualEnabled) {
                    BuiltInDictionaries.englishBigrams[prev]?.let { hits.addAll(it) }
                }
            } else {
                BuiltInDictionaries.englishBigrams[prev]?.let { hits.addAll(it) }
                if (multilingualEnabled) {
                    BuiltInDictionaries.indonesianBigrams[prev]?.let { hits.addAll(it) }
                }
            }
        }

        val defaults = if (activeLanguage == "id") {
            listOf("aku", "kamu", "yang", "terima", "selamat", "oke")
        } else {
            listOf("I", "the", "thank", "yes", "okay", "how")
        }

        for (d in defaults) {
            if (hits.size >= maxSuggestions) break
            if (hits.none { it.equals(d, ignoreCase = true) }) hits.add(d)
        }
        return hits.distinct().take(maxSuggestions).map { SuggestionResult(it) }
    }

    fun getAllDictionaryWords(activeLanguage: String, multilingualEnabled: Boolean): List<Pair<String, Int>> {
        val combined = LinkedHashMap<String, Int>()
        personalizedDictionary?.words?.value?.forEach { (w, f) -> combined[w] = f + 200 }
        if (activeLanguage == "id") {
            idFreqMap.forEach { (w, f) -> combined[w] = maxOf(combined[w] ?: 0, f) }
            if (multilingualEnabled) {
                enFreqMap.forEach { (w, f) -> combined[w] = maxOf(combined[w] ?: 0, (f * 0.85f).toInt()) }
            }
        } else {
            enFreqMap.forEach { (w, f) -> combined[w] = maxOf(combined[w] ?: 0, f) }
            if (multilingualEnabled) {
                idFreqMap.forEach { (w, f) -> combined[w] = maxOf(combined[w] ?: 0, (f * 0.85f).toInt()) }
            }
        }
        return combined.entries.map { it.key to it.value }
    }

    /**
     * Weighted Damerau-Levenshtein distance giving lower penalty to adjacent QWERTY keys
     * and transpositions.
     */
    private fun weightedEditDistance(a: String, b: String): Float {
        val n = a.length
        val m = b.length
        if (n == 0) return m.toFloat()
        if (m == 0) return n.toFloat()

        val dp = Array(n + 1) { FloatArray(m + 1) }
        for (i in 0..n) dp[i][0] = i.toFloat()
        for (j in 0..m) dp[0][j] = j.toFloat()

        for (i in 1..n) {
            for (j in 1..m) {
                val ca = a[i - 1]
                val cb = b[j - 1]
                val subCost = if (ca == cb) {
                    0f
                } else {
                    val pa = keyCoords[ca]
                    val pb = keyCoords[cb]
                    if (pa != null && pb != null) {
                        val dx = pa.first - pb.first
                        val dy = pa.second - pb.second
                        val distSq = dx * dx + dy * dy
                        if (distSq <= 1.6f) 0.55f else 1.0f
                    } else 1.0f
                }

                var best = min(
                    min(dp[i - 1][j] + 1f, dp[i][j - 1] + 1f),
                    dp[i - 1][j - 1] + subCost
                )

                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 0.65f)
                }
                dp[i][j] = best
            }
        }
        return dp[n][m]
    }
}

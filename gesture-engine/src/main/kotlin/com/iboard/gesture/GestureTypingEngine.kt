package com.iboard.gesture

import com.iboard.suggestion.SuggestionEngine
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class KeyPoint(
    val x: Float,
    val y: Float
)

data class TrailPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

/**
 * Continuous swipe/gesture typing decoder using polyline resampling and spatial key-path matching.
 */
class GestureTypingEngine(
    private val suggestionEngine: SuggestionEngine
) {

    fun decodeGesture(
        rawPath: List<KeyPoint>,
        keyCenters: Map<Char, KeyPoint>,
        keyUnitWidth: Float,
        activeLanguage: String,
        multilingualEnabled: Boolean,
        maxResults: Int = 3
    ): List<String> {
        if (rawPath.size < 3 || keyCenters.isEmpty() || keyUnitWidth <= 1f) return emptyList()

        val totalLength = pathLength(rawPath)
        if (totalLength < keyUnitWidth * 0.65f) return emptyList()

        val startPoint = rawPath.first()
        val endPoint = rawPath.last()

        // Find top-2 nearest starting keys and top-2 nearest ending keys for fast pruning
        val startCandidates = nearestKeys(startPoint, keyCenters, 3, keyUnitWidth * 1.65f)
        val endCandidates = nearestKeys(endPoint, keyCenters, 3, keyUnitWidth * 1.65f)
        if (startCandidates.isEmpty() || endCandidates.isEmpty()) return emptyList()

        val startChars = startCandidates.map { it.first }.toSet()
        val endChars = endCandidates.map { it.first }.toSet()

        val resampledInput = resample(rawPath, SAMPLE_POINTS)
        val dictionary = suggestionEngine.getAllDictionaryWords(activeLanguage, multilingualEnabled)

        val scored = ArrayList<Pair<String, Float>>()

        for ((word, freq) in dictionary) {
            if (word.length < 2) continue
            val clean = word.filter { it.isLetter() }
            if (clean.length < 2) continue

            val firstCh = clean.first().lowercaseChar()
            val lastCh = clean.last().lowercaseChar()
            if (firstCh !in startChars || lastCh !in endChars) continue

            val idealPoints = buildIdealWordPath(clean, keyCenters) ?: continue
            val resampledIdeal = resample(idealPoints, SAMPLE_POINTS)

            val shapeDist = meanPointDistance(resampledInput, resampledIdeal) / keyUnitWidth
            val startDist = distance(startPoint, keyCenters[firstCh]!!) / keyUnitWidth
            val endDist = distance(endPoint, keyCenters[lastCh]!!) / keyUnitWidth

            val totalError = shapeDist * 1.0f + startDist * 0.7f + endDist * 0.7f
            if (totalError > 3.6f) continue

            // Higher score = better match
            val freqWeight = 1f + (freq.toFloat() / 1200f) * 0.35f
            val score = freqWeight / (0.25f + totalError)
            scored += word to score
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(maxResults)
    }

    private fun buildIdealWordPath(word: String, keyCenters: Map<Char, KeyPoint>): List<KeyPoint>? {
        val pts = ArrayList<KeyPoint>(word.length)
        for (c in word) {
            val pt = keyCenters[c.lowercaseChar()] ?: return null
            if (pts.isEmpty() || pts.last() != pt) {
                pts += pt
            }
        }
        return if (pts.size == 1) listOf(pts.first(), pts.first()) else pts
    }

    private fun nearestKeys(
        point: KeyPoint,
        keyCenters: Map<Char, KeyPoint>,
        limit: Int,
        maxDist: Float
    ): List<Pair<Char, Float>> {
        return keyCenters.entries
            .map { (ch, center) -> ch to distance(point, center) }
            .filter { it.second <= maxDist }
            .sortedBy { it.second }
            .take(limit)
    }

    private fun resample(points: List<KeyPoint>, count: Int): List<KeyPoint> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1) return List(count) { points.first() }

        val totalLen = pathLength(points)
        if (totalLen < 1e-3f) return List(count) { points.first() }

        val step = totalLen / (count - 1)
        val result = ArrayList<KeyPoint>(count)
        result += points.first()

        var accumulated = 0f
        var i = 1
        var prev = points.first()
        while (i < points.size) {
            val curr = points[i]
            val segLen = distance(prev, curr)
            if (accumulated + segLen >= step) {
                val t = ((step - accumulated) / max(segLen, 1e-4f)).coerceIn(0f, 1f)
                val nx = prev.x + t * (curr.x - prev.x)
                val ny = prev.y + t * (curr.y - prev.y)
                val newPt = KeyPoint(nx, ny)
                result += newPt
                prev = newPt
                accumulated = 0f
            } else {
                accumulated += segLen
                prev = curr
                i++
            }
        }
        while (result.size < count) {
            result += points.last()
        }
        return result.take(count)
    }

    private fun meanPointDistance(a: List<KeyPoint>, b: List<KeyPoint>): Float {
        val n = min(a.size, b.size)
        if (n == 0) return Float.MAX_VALUE
        var sum = 0f
        for (i in 0 until n) {
            sum += distance(a[i], b[i])
        }
        return sum / n
    }

    private fun pathLength(points: List<KeyPoint>): Float {
        var len = 0f
        for (i in 1 until points.size) {
            len += distance(points[i - 1], points[i])
        }
        return len
    }

    private fun distance(a: KeyPoint, b: KeyPoint): Float = hypot(a.x - b.x, a.y - b.y)

    companion object {
        private const val SAMPLE_POINTS = 24
    }
}

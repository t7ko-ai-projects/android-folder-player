package t7helpers.folderplayer

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekTest {
    private val hour = 3_600_000L

    @Test
    fun randomPositionCoversTheFileButNotItsLastSeconds() {
        val random = Random(1)
        val positions = List(2000) { Seek.randomPosition(hour, random) }
        assertTrue(positions.all { it in 0 until hour - Seek.RANDOM_END_MARGIN_MS })
        // Spread over the whole file: every tenth of it is hit.
        assertEquals(10, positions.map { it * 10 / hour }.toSet().size)
        // Files shorter than the margin start from the beginning.
        assertEquals(0L, Seek.randomPosition(3_000, random))
    }

    @Test
    fun randomIndexPicksAnotherFileEvenly() {
        val random = Random(2)
        val picks = List(3000) { Seek.randomIndex(current = 2, count = 4, random = random) }
        assertEquals(setOf(0, 1, 3), picks.toSet())
        assertTrue(picks.groupingBy { it }.eachCount().values.all { it in 850..1150 })
        assertEquals(1, Seek.randomIndex(current = 0, count = 2, random = random))
        // A queue of one file: that file, from its start.
        assertEquals(0, Seek.randomIndex(current = 0, count = 1, random = random))
    }

    @Test
    fun labels() {
        assertEquals(listOf("30s", "1m", "5m", "10m", "30m", "2h"), Seek.JUMPS_MS.map(Seek::label))
    }

    @Test
    fun jumpsStayWithinTheFile() {
        assertEquals(90_000L, Seek.target(60_000, 30_000, hour))
        assertEquals(0L, Seek.target(20_000, -30_000, hour))
        assertEquals(hour, Seek.target(50 * 60_000L, 2 * hour, hour))
        // Duration not known yet: only the start limits.
        assertEquals(2 * hour + 1000, Seek.target(1000, 2 * hour, -1))
    }

    @Test
    fun scrubMovesTwoMinutesPerWidth() {
        assertEquals(0L, Seek.scrubDelta(0f))
        assertEquals(120_000L, Seek.scrubDelta(1f))
        assertEquals(-120_000L, Seek.scrubDelta(-1f))
        assertEquals(-120_000L, Seek.scrubDelta(-3f))
        assertEquals(12_000L, Seek.scrubDelta(0.1f))
        assertEquals(-60_000L, Seek.scrubDelta(-0.5f))
        // From near the end of a file, a drag stops at its end.
        assertEquals(hour, Seek.target(hour - 30_000, Seek.scrubDelta(1f), hour))
    }

    @Test
    fun formatting() {
        assertEquals("0:00", Seek.format(0))
        assertEquals("0:00", Seek.format(-5))
        assertEquals("4:05", Seek.format(245_999))
        assertEquals("1:02:03", Seek.format(3_723_000))
        assertEquals("+1:30", Seek.formatDelta(90_000))
        assertEquals("−0:05", Seek.formatDelta(-5_000))
    }
}

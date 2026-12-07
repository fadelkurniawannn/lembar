package id.target.harian

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PeriodsTest {
    private val mon = LocalDate.of(2026, 12, 7)
    private val sun = LocalDate.of(2026, 12, 13)

    @Test fun keys() {
        assertEquals("2026", Periods.key(Period.YEAR, mon))
        assertEquals("2026-12", Periods.key(Period.MONTH, mon))
        assertEquals("2026-12-07", Periods.key(Period.WEEK, mon))
        assertEquals("2026-12-07", Periods.key(Period.WEEK, sun)) // Minggu ikut minggu Senin-nya
        assertEquals("2026-12-13", Periods.key(Period.DAY, sun))
    }

    @Test fun shiftCrossesYear() {
        assertEquals("2027-01", Periods.key(Period.MONTH, Periods.shift(Period.MONTH, mon, 1)))
        assertEquals("2026-12-14", Periods.key(Period.WEEK, Periods.shift(Period.WEEK, sun, 1)))
    }
}

class MarksTest {
    @Test fun dayTasksAndDueDatesMarked() {
        val m = calendarMarks(listOf(
            Task(1, "a", Period.DAY, "2026-12-07", null, true),
            Task(2, "b", Period.MONTH, "2026-12", "2026-12-07", false),
            Task(3, "c", Period.WEEK, "2026-12-07", null, false), // kunci minggu bukan tanggal tenggat
        ))
        assertEquals(mapOf(LocalDate.of(2026, 12, 7) to true), m)
    }
}

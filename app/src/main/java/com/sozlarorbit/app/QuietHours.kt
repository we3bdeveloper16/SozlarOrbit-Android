package com.sozlarorbit.app

import android.content.Context
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** Local wall-clock quiet hours. Re-evaluated with the device's current timezone on every alarm. */
object QuietHours {
    private fun prefs(c: Context) = c.getSharedPreferences("orbit_quiet", Context.MODE_PRIVATE)

    fun set(c: Context, enabled: Boolean, start: Int, end: Int): Boolean {
        require(start in 0..1439 && end in 0..1439)
        val p = prefs(c)
        if (p.getBoolean("on", true) == enabled && p.getInt("start", 1380) == start && p.getInt("end", 600) == end) return false
        p.edit().putBoolean("on", enabled).putInt("start", start).putInt("end", end).apply()
        return true
    }

    /** If [at] falls inside quiet hours, returns the next local end time (e.g. 10:00). */
    fun shift(c: Context, at: Long): Long {
        val p = prefs(c)
        if (!p.getBoolean("on", true)) return at
        val start = p.getInt("start", 1380).coerceIn(0, 1439)
        val end = p.getInt("end", 600).coerceIn(0, 1439)
        if (start == end) return at

        // Read TimeZone.getDefault() at call time: TIMEZONE_CHANGED must not leave a stale zone.
        val zone = TimeZone.getDefault()
        val cal = GregorianCalendar(zone).apply { timeInMillis = at }
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val quiet = if (start < end) minute >= start && minute < end else minute >= start || minute < end
        if (!quiet) return at

        cal.set(Calendar.HOUR_OF_DAY, end / 60)
        cal.set(Calendar.MINUTE, end % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= at) cal.add(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    fun currentZoneId(): String = TimeZone.getDefault().id
}

package com.volthere.chargecanvas

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import kotlin.math.abs

/** A small, local-only data source. No battery details leave the handset. */
class BatteryTelemetry(private val context: Context) {
    private val manager = context.getSystemService(BatteryManager::class.java)
    private var previous: TimedPercent? = null
    private var ratePercentPerHour: Double? = null

    fun read(intent: Intent): ChargeReading {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val charging = plugged || status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        // Android's public battery percentage is often reported in whole steps. Formatting
        // to two decimals keeps a stable display without inventing unsupported precision.
        val percentage = level.toDouble() * 100.0 / scale
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0).takeIf { it > 0 }
        val temperatureC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            .takeUnless { it == Int.MIN_VALUE }
            ?.div(10.0)
        val rawCurrent = manager.intPropertyOrNull(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentUa = rawCurrent?.let(::normalizeCurrentToMicroamps)
        val watts = if (voltageMv != null && currentUa != null) {
            voltageMv.toDouble() * currentUa / 1_000_000_000.0
        } else null

        val now = SystemClock.elapsedRealtime()
        updateRate(percentage, now, charging)
        val remaining = when {
            status == BatteryManager.BATTERY_STATUS_FULL || percentage >= 99.95 -> "Full"
            !charging -> "—"
            ratePercentPerHour != null && ratePercentPerHour!! > 0.05 ->
                formatDuration(((100.0 - percentage) / ratePercentPerHour!! * 3600).toLong())
            else -> "Learning…"
        }
        return ChargeReading(charging, percentage, voltageMv, temperatureC, currentUa, watts, remaining)
    }

    /** Reads the latest sticky battery broadcast while this dashboard is visible. */
    fun readLatest(): ChargeReading? {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        return read(batteryIntent)
    }

    private fun normalizeCurrentToMicroamps(rawCurrent: Int): Int {
        val magnitude = abs(rawCurrent.toLong())
        // BatteryManager documents microamps, but this Oppo device reports small values in
        // milliamps (for example, -170 while charging). Normalize that vendor value first.
        val microamps = if (magnitude in 1L..999L) magnitude * 1_000L else magnitude
        return microamps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun updateRate(percent: Double, now: Long, charging: Boolean) {
        if (!charging) { previous = null; ratePercentPerHour = null; return }
        val old = previous
        if (old != null) {
            val elapsed = now - old.elapsed
            val delta = percent - old.percent
            // Wait for a meaningful time delta: battery drivers generally publish integer steps.
            if (elapsed >= 90_000 && delta > 0.0) {
                val observed = delta * 3_600_000.0 / elapsed
                ratePercentPerHour = ratePercentPerHour?.let { it * 0.7 + observed * 0.3 } ?: observed
                previous = TimedPercent(percent, now)
            }
        } else previous = TimedPercent(percent, now)
    }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds.coerceAtLeast(0) / 3600
        val minutes = (seconds.coerceAtLeast(0) % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes.toString().padStart(2, '0')}m" else "${minutes} min"
    }

    private fun BatteryManager.intPropertyOrNull(property: Int): Int? {
        val value = getIntProperty(property)
        return value.takeUnless { it == Int.MIN_VALUE }
    }

    private data class TimedPercent(val percent: Double, val elapsed: Long)
}

data class ChargeReading(
    val isCharging: Boolean,
    val percentage: Double,
    val voltageMv: Int?,
    val temperatureC: Double?,
    val currentUa: Int?,
    val watts: Double?,
    val timeRemaining: String
)

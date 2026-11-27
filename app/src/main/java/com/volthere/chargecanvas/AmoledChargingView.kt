package com.volthere.chargecanvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

class AmoledChargingView(context: Context) : View(context) {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val shape = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clockFormat = SimpleDateFormat("h:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private var reading: ChargeReading? = null
    private var updatedAt = Date()

    init {
        setBackgroundColor(Color.BLACK)
        contentDescription = "Charging dashboard"
    }

    fun render(newReading: ChargeReading) {
        reading = newReading
        updatedAt = Date()
        contentDescription = if (newReading.isCharging) {
            "Charging, " + newReading.percentage.toInt() + " percent"
        } else {
            "Not charging, " + newReading.percentage.toInt() + " percent"
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val screenWidth = width.toFloat()
        val screenHeight = height.toFloat()
        val accent = Color.rgb(255, 0, 88)
        val current = reading
        val percent = current?.percentage?.coerceIn(0.0, 100.0) ?: 0.0

        canvas.drawColor(Color.BLACK)
        drawText(canvas, clockFormat.format(updatedAt), screenWidth / 2f, screenHeight * 0.15f, 78f, Color.WHITE)
        drawText(canvas, dateFormat.format(updatedAt), screenWidth / 2f, screenHeight * 0.215f, 23f, Color.rgb(178, 178, 184))

        val centerX = screenWidth / 2f
        val centerY = screenHeight * 0.49f
        val radius = min(screenWidth * 0.37f, screenHeight * 0.175f)
        val arcBounds = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        shape.style = Paint.Style.STROKE
        shape.strokeWidth = dp(10f)
        shape.strokeCap = Paint.Cap.ROUND
        shape.color = Color.rgb(34, 34, 34)
        canvas.drawArc(arcBounds, 135f, 270f, false, shape)
        shape.color = accent
        canvas.drawArc(arcBounds, 135f, (270f * (percent / 100.0)).toFloat(), false, shape)

        drawBolt(canvas, centerX, centerY - radius * 0.42f, accent)
        drawText(canvas, String.format(Locale.getDefault(), "%.0f%%", percent), centerX, centerY + dp(20f), 64f, Color.WHITE)
        drawText(canvas, if (current?.isCharging == true) "CHARGING" else "NOT CHARGING", centerX, centerY + dp(56f), 20f, Color.rgb(180, 180, 186))

        val cardsTop = screenHeight * 0.67f
        val outer = dp(26f)
        val gap = dp(12f)
        val cardWidth = (screenWidth - outer * 2f - gap * 2f) / 3f
        val cardHeight = min(screenHeight * 0.13f, dp(142f))
        drawMetricCard(canvas, outer, cardsTop, cardWidth, cardHeight, current?.voltageMv?.let { String.format(Locale.getDefault(), "%.3f V", it / 1000.0) } ?: "—", "Voltage", accent)
        drawMetricCard(canvas, outer + cardWidth + gap, cardsTop, cardWidth, cardHeight, current?.temperatureC?.let { String.format(Locale.getDefault(), "%.1f°C", it) } ?: "—", "Temp", accent)
        drawMetricCard(canvas, outer + (cardWidth + gap) * 2f, cardsTop, cardWidth, cardHeight, current?.timeRemaining ?: "—", "Estimate", accent)

        drawText(canvas, current?.watts?.let { String.format(Locale.getDefault(), "%.3f W", it) } ?: "— W", centerX, screenHeight * 0.91f, 28f, Color.WHITE)
    }

    private fun drawMetricCard(canvas: Canvas, left: Float, top: Float, cardWidth: Float, cardHeight: Float, value: String, label: String, accent: Int) {
        shape.style = Paint.Style.FILL
        shape.color = Color.rgb(5, 5, 5)
        val rect = RectF(left, top, left + cardWidth, top + cardHeight)
        canvas.drawRoundRect(rect, dp(20f), dp(20f), shape)
        shape.style = Paint.Style.STROKE
        shape.strokeWidth = dp(1.5f)
        shape.color = Color.argb(150, Color.red(accent), 0, 60)
        canvas.drawRoundRect(rect, dp(20f), dp(20f), shape)
        drawText(canvas, value, rect.centerX(), top + cardHeight * 0.47f, 25f, Color.WHITE)
        drawText(canvas, label, rect.centerX(), top + cardHeight * 0.73f, 17f, Color.rgb(170, 170, 176))
    }

    private fun drawBolt(canvas: Canvas, centerX: Float, top: Float, color: Int) {
        val size = dp(24f)
        val path = Path().apply {
            moveTo(centerX + size * 0.1f, top)
            lineTo(centerX - size * 0.62f, top + size * 1.1f)
            lineTo(centerX - size * 0.1f, top + size * 1.1f)
            lineTo(centerX - size * 0.34f, top + size * 2.1f)
            lineTo(centerX + size * 0.68f, top + size * 0.75f)
            lineTo(centerX + size * 0.14f, top + size * 0.75f)
            close()
        }
        shape.style = Paint.Style.FILL
        shape.color = color
        canvas.drawPath(path, shape)
    }

    private fun drawText(canvas: Canvas, value: String, centerX: Float, baseline: Float, sp: Float, color: Int) {
        text.color = color
        text.textSize = sp * resources.displayMetrics.scaledDensity
        canvas.drawText(value, centerX, baseline, text)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}

package com.volthere.chargecanvas

import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService

/** System-launched charging screen saver. Enable it from Android's Screen saver settings. */
class ChargingDreamService : DreamService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var telemetry: BatteryTelemetry
    private lateinit var dashboard: AmoledChargingView

    private val refresh = object : Runnable {
        override fun run() {
            telemetry.readLatest()?.let(dashboard::render)
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isFullscreen = true
        isInteractive = false
        setScreenBright(false)
        telemetry = BatteryTelemetry(this)
        dashboard = AmoledChargingView(this)
        setContentView(dashboard)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.post(refresh)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(refresh)
        super.onDreamingStopped()
    }
}

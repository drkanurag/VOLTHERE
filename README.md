# Charge Canvas

A native Android charging dashboard for a phone or tablet. It automatically attempts to open when external power is connected and shows:

- live battery voltage, current, calculated battery-side charging power and battery level (`xx.xx%`);
- a locally learned time-to-full estimate (it becomes available after the battery percentage advances while charging);
- current date and time; and
- a dock-friendly, lock-screen-visible display that remains awake while open.

## Build

Open this folder in Android Studio (Ladybug or newer), allow Gradle to sync, then run `app` on an Android 8.0+ phone or tablet. Launch it once and allow notifications so Android has a fallback entry point if it prevents an automatic activity launch.

## Platform boundaries

This is deliberately a device-local app: charge telemetry is read from Android's `BatteryManager`; there is no account, server, network permission, or unnecessary microservice.

Android and device makers control background-launch and always-on-display policy. The app requests an automatic activity launch on power connection, turns the normal display on, stays visible over the lock screen, and posts a tap-to-open fallback. A third-party app cannot replace the system's low-power Always-On Display or guarantee background activity launches on every OEM build. Android's standard API reports battery-side, rather than USB-PD negotiated adapter-side, voltage/current. Decimal capacity precision is likewise limited by the battery driver; unavailable readings are honestly shown as `—`.

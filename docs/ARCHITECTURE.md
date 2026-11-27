# Charge Canvas architecture

```
Android power-connect broadcast
          |
          v
ChargingReceiver ----> system notification fallback
          |
          v
ChargingDashboardActivity (lock-screen visible, keeps normal screen on)
          |
          v
BatteryTelemetry <---- ACTION_BATTERY_CHANGED + BatteryManager
          |
          v
local dashboard state and time-to-full estimator
```

The architecture has intentionally only one process and no network boundary:

- **Event boundary:** `ChargingReceiver` reacts to a physical power event and rechecks charging state after boot.
- **Presentation boundary:** `ChargingDashboardActivity` owns the display lifecycle, clock repaint and lock-screen behavior.
- **Domain boundary:** `BatteryTelemetry` converts Android framework data into a typed `ChargeReading` and smooths a local percentage-per-hour estimate.
- **Reliability boundary:** a high-priority notification is the supported fallback when a device policy blocks an app from foregrounding itself.

For this local, latency-sensitive hardware display, microservices would create operational risk without a user benefit: they would require internet, an account and background synchronization to retrieve information already present on the device. If a future version adds fleet/device management, sync should be an optional, consented API outside this real-time path.

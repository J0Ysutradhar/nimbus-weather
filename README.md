# Nimbus Weather

A detailed, liquid-glass weather app for Android — built for Joy Sutradhar.

- **Runs on Android 10 (API 29) and every version after it**, on any device
  (no Google Play Services required).
- **Live data, free forever:** [Open-Meteo](https://open-meteo.com) forecast,
  air-quality and geocoding APIs. No API key, no account, no signup.
- **Liquid-glass UI:** real backdrop blur (Haze) on Android 12+, layered
  translucent glass with specular edges on Android 10/11. The sky behind the
  glass animates with the actual weather — rain streaks, snow, twinkling
  stars, drifting clouds — and changes colour with the time of day.
- **Three appearances:** Auto (follows the sky), White, and AMOLED pure black.
- **Everything about the weather:** current conditions, feels-like, 24-hour
  forecast with temperature curve and rain probability, 16-day forecast,
  UV index, wind compass + gusts, humidity + dew point, sunrise/sunset arc,
  pressure, visibility, cloud cover, precipitation, and full air quality
  (US AQI, PM2.5, PM10, ozone, NO₂, CO, SO₂).
- **Significant-weather notifications:** a background check every 3 hours
  alerts you only for storms, heavy rain, dangerous wind, extreme heat/cold,
  unhealthy air, very high UV or dense fog — never spam, never repeats.
- **City search worldwide**, popular Bangladeshi cities built in, GPS location,
  °C/°F, pull-to-refresh, and an offline cache so it opens instantly.
- **Home-screen widget** in three resizable sizes (small, medium, and large
  with the next 5 hours), painted sky matching the real weather, tap to open,
  refresh button, auto-updates with the app and every 30 minutes.

## Privacy & safety

Only four permissions, each with a clear purpose:

| Permission | Why |
|---|---|
| Internet | Fetch the forecast |
| Coarse + fine location | Local forecast for where you are (optional — search works without it) |
| Notifications | Significant-weather alerts |

No SMS, contacts, accessibility, background location, ads, analytics or
tracking. Nothing is uploaded anywhere except the coordinates needed to fetch
your forecast from Open-Meteo.

## Building

Open the project in Android Studio (Ladybug or newer) and press Run, or:

```bash
./gradlew assembleRelease
```

Release builds are signed with a private keystore (`nimbus-release.jks` +
`keystore.properties`) that is **not** in this repository — both are
git-ignored. Android only accepts updates signed with the same key, so the
keystore is kept backed up privately. Without `keystore.properties`, the
build falls back to the debug key, which is fine for development.

## Tech

Kotlin + Jetpack Compose + Material 3, Haze backdrop blur, WorkManager for
background checks, `HttpURLConnection` + `org.json` (no networking library —
the APK stays tiny), custom Canvas charts/gauges/compass. Min SDK 29,
target SDK 35.

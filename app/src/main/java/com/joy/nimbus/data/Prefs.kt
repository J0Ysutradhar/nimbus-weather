package com.joy.nimbus.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode { AUTO, LIGHT, AMOLED }

object Prefs {
    private const val NAME = "nimbus_prefs"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun themeMode(context: Context): ThemeMode =
        try {
            ThemeMode.valueOf(prefs(context).getString("theme", ThemeMode.AUTO.name)!!)
        } catch (e: Exception) {
            ThemeMode.AUTO
        }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString("theme", mode.name).apply()
    }

    fun tempUnit(context: Context): TempUnit =
        try {
            TempUnit.valueOf(prefs(context).getString("unit", TempUnit.CELSIUS.name)!!)
        } catch (e: Exception) {
            TempUnit.CELSIUS
        }

    fun setTempUnit(context: Context, unit: TempUnit) {
        prefs(context).edit().putString("unit", unit.name).apply()
    }

    fun notificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean("notifications", true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("notifications", enabled).apply()
    }

    fun place(context: Context): Place {
        val p = prefs(context)
        val name = p.getString("place_name", null) ?: return Place.DHAKA
        return Place(
            name = name,
            admin = p.getString("place_admin", "") ?: "",
            country = p.getString("place_country", "") ?: "",
            latitude = p.getFloat("place_lat", Place.DHAKA.latitude.toFloat()).toDouble(),
            longitude = p.getFloat("place_lon", Place.DHAKA.longitude.toFloat()).toDouble(),
        )
    }

    fun setPlace(context: Context, place: Place) {
        prefs(context).edit()
            .putString("place_name", place.name)
            .putString("place_admin", place.admin)
            .putString("place_country", place.country)
            .putFloat("place_lat", place.latitude.toFloat())
            .putFloat("place_lon", place.longitude.toFloat())
            .apply()
    }

    fun hasChosenPlace(context: Context): Boolean =
        prefs(context).contains("place_name")

    // Offline cache of the last successful response, so the app opens
    // instantly with real data even before the network answers.
    fun saveCache(context: Context, forecastJson: String, airJson: String?) {
        prefs(context).edit()
            .putString("cache_forecast", forecastJson)
            .putString("cache_air", airJson)
            .putLong("cache_time", System.currentTimeMillis())
            .apply()
    }

    fun cachedWeather(context: Context): WeatherData? {
        val p = prefs(context)
        val forecast = p.getString("cache_forecast", null) ?: return null
        return try {
            WeatherApi.parse(place(context), forecast, p.getString("cache_air", null))
                .copy(fetchedAtMillis = p.getLong("cache_time", 0L))
        } catch (e: Exception) {
            null
        }
    }

    // Notification de-duplication: remember the last alert we sent.
    fun lastAlertKey(context: Context): String =
        prefs(context).getString("last_alert_key", "") ?: ""

    fun lastAlertTime(context: Context): Long =
        prefs(context).getLong("last_alert_time", 0L)

    fun saveAlert(context: Context, key: String) {
        prefs(context).edit()
            .putString("last_alert_key", key)
            .putLong("last_alert_time", System.currentTimeMillis())
            .apply()
    }
}

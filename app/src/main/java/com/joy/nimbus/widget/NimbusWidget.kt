package com.joy.nimbus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.widget.RemoteViews
import com.joy.nimbus.MainActivity
import com.joy.nimbus.R
import com.joy.nimbus.data.Condition
import com.joy.nimbus.data.Prefs
import com.joy.nimbus.data.WeatherApi
import com.joy.nimbus.data.WeatherData
import com.joy.nimbus.data.aqiLabel
import com.joy.nimbus.data.formatHour
import com.joy.nimbus.data.formatTemp
import com.joy.nimbus.data.formatTime
import kotlin.math.cos
import kotlin.math.sin

/**
 * Home-screen widget. Three sizes (small / medium / large with the next
 * hours), a painted sky that matches the real weather, tap to open the app,
 * a refresh button, and automatic updates whenever the app or the
 * background checker fetches fresh data.
 */
class NimbusWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        Thread {
            try {
                refresh(context, forceFetch = true)
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val pending = goAsync()
            Thread {
                try {
                    refresh(context, forceFetch = true)
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.joy.nimbus.WIDGET_REFRESH"

        /** Re-render every widget from the cached forecast (no network). */
        fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NimbusWidget::class.java)
            )
            if (ids.isEmpty()) return
            val data = Prefs.cachedWeather(context)
            for (id in ids) {
                try {
                    manager.updateAppWidget(id, buildViews(context, manager, id, data))
                } catch (e: Exception) {
                    // A widget update must never crash the app.
                }
            }
        }

        /** Fetch fresh data (if needed) then re-render. Call off the main thread. */
        fun refresh(context: Context, forceFetch: Boolean = false) {
            val cached = Prefs.cachedWeather(context)
            val stale = cached == null ||
                System.currentTimeMillis() - cached.fetchedAtMillis > 45 * 60 * 1000L
            if (forceFetch || stale) {
                try {
                    val result = WeatherApi.fetch(Prefs.place(context))
                    Prefs.saveCache(context, result.forecastJson, result.airJson)
                } catch (e: Exception) {
                    // Keep showing the cached forecast.
                }
            }
            renderAll(context)
        }

        private fun buildViews(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            data: WeatherData?,
        ): RemoteViews {
            val options = manager.getAppWidgetOptions(widgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val layout = when {
                minWidth >= 300 && minHeight >= 230 -> R.layout.widget_large
                minWidth < 230 -> R.layout.widget_small
                else -> R.layout.widget_medium
            }
            val views = RemoteViews(context.packageName, layout)
            val unit = Prefs.tempUnit(context)

            val condition = data?.current?.condition ?: Condition.PARTLY_CLOUDY
            val isDay = data?.current?.isDay ?: true
            views.setImageViewBitmap(R.id.widget_bg, skyBitmap(condition, isDay))
            views.setImageViewBitmap(R.id.widget_icon, iconBitmap(condition, isDay))

            if (data != null) {
                val cur = data.current
                views.setTextViewText(R.id.widget_city, data.place.name)
                views.setTextViewText(R.id.widget_temp, formatTemp(cur.temperature, unit))
                views.setTextViewText(R.id.widget_condition, cur.label)
                val details = buildString {
                    data.today?.let {
                        append("H ${formatTemp(it.tempMax, unit)}  L ${formatTemp(it.tempMin, unit)}")
                    }
                    append("  ·  Feels ${formatTemp(cur.feelsLike, unit)}")
                }
                views.setTextViewText(R.id.widget_details, details)
                if (layout != R.layout.widget_small) {
                    val meta = data.air?.let { "AQI ${it.usAqi} · ${aqiLabel(it.usAqi)}" }
                        ?: "${cur.humidity}% humidity"
                    views.setTextViewText(R.id.widget_meta, meta)
                    views.setTextViewText(
                        R.id.widget_updated, "Updated ${formatTime(cur.time)}"
                    )
                }
                if (layout == R.layout.widget_large) {
                    val hourIds = listOf(
                        Triple(R.id.widget_hour1_time, R.id.widget_hour1_temp, R.id.widget_hour1_rain),
                        Triple(R.id.widget_hour2_time, R.id.widget_hour2_temp, R.id.widget_hour2_rain),
                        Triple(R.id.widget_hour3_time, R.id.widget_hour3_temp, R.id.widget_hour3_rain),
                        Triple(R.id.widget_hour4_time, R.id.widget_hour4_temp, R.id.widget_hour4_rain),
                        Triple(R.id.widget_hour5_time, R.id.widget_hour5_temp, R.id.widget_hour5_rain),
                    )
                    data.next24Hours.take(5).forEachIndexed { index, hour ->
                        val (timeId, tempId, rainId) = hourIds[index]
                        views.setTextViewText(
                            timeId, if (index == 0) "Now" else formatHour(hour.time)
                        )
                        views.setTextViewText(tempId, formatTemp(hour.temperature, unit))
                        views.setTextViewText(rainId, "${hour.precipProbability}% rain")
                    }
                }
            } else {
                views.setTextViewText(R.id.widget_city, Prefs.place(context).name)
                views.setTextViewText(R.id.widget_temp, "--°")
                views.setTextViewText(R.id.widget_condition, "Tap to load weather")
                views.setTextViewText(R.id.widget_details, "")
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, widgetId, openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            val refreshIntent = Intent(context, NimbusWidget::class.java).apply {
                action = ACTION_REFRESH
            }
            views.setOnClickPendingIntent(
                R.id.widget_refresh,
                PendingIntent.getBroadcast(
                    context, widgetId + 100_000, refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            return views
        }

        // -- painted sky --------------------------------------------------------

        private fun skyColors(condition: Condition, isDay: Boolean): Triple<Int, Int, Int> =
            when {
                !isDay && (condition == Condition.CLEAR || condition == Condition.MAINLY_CLEAR) ->
                    Triple(0xFF07122B.toInt(), 0xFF10264A.toInt(), 0xFF1D4070.toInt())
                condition == Condition.THUNDERSTORM || condition == Condition.HAIL ->
                    Triple(0xFF141A30.toInt(), 0xFF232B47.toInt(), 0xFF39466E.toInt())
                condition == Condition.RAIN || condition == Condition.HEAVY_RAIN ||
                    condition == Condition.DRIZZLE || condition == Condition.FREEZING_RAIN ->
                    Triple(0xFF16303C.toInt(), 0xFF22485A.toInt(), 0xFF35687C.toInt())
                condition == Condition.SNOW ->
                    Triple(0xFF27435E.toInt(), 0xFF3E648A.toInt(), 0xFF5E8AB2.toInt())
                condition == Condition.OVERCAST || condition == Condition.FOG ->
                    Triple(0xFF2B3B49.toInt(), 0xFF42586B.toInt(), 0xFF5E7A8C.toInt())
                !isDay ->
                    Triple(0xFF0A1B38.toInt(), 0xFF16305C.toInt(), 0xFF26508C.toInt())
                condition == Condition.PARTLY_CLOUDY ->
                    Triple(0xFF2568A8.toInt(), 0xFF3E86C4.toInt(), 0xFF6FA8D8.toInt())
                else ->
                    Triple(0xFF1D6FB4.toInt(), 0xFF3590D4.toInt(), 0xFF6FB6E8.toInt())
            }

        private fun skyBitmap(condition: Condition, isDay: Boolean): Bitmap {
            // Kept small + RGB_565: RemoteViews bitmaps travel over Binder,
            // and oversized ones throw TransactionTooLargeException.
            val w = 600
            val h = 374
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val (top, mid, bottom) = skyColors(condition, isDay)
            val radius = 56f
            val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
            canvas.clipPath(clip)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(top, mid, bottom), floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)

            // Warm glow top-right, cool glow bottom-left — the glass light.
            paint.shader = RadialGradient(
                w * 0.85f, h * 0.05f, w * 0.65f,
                intArrayOf(0x66FFD98A, 0x00FFD98A), null, Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)
            paint.shader = RadialGradient(
                w * 0.05f, h * 0.95f, w * 0.7f,
                intArrayOf(0x4D7FC4E8, 0x007FC4E8), null, Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)
            paint.shader = null

            // Soft cloud masses.
            paint.color = Color.WHITE
            val clouds = listOf(
                Triple(0.18f, 0.22f, 150f), Triple(0.55f, 0.12f, 190f),
                Triple(0.82f, 0.35f, 130f), Triple(0.35f, 0.85f, 210f),
                Triple(0.75f, 0.92f, 170f),
            )
            for ((fx, fy, r) in clouds) {
                paint.alpha = 22
                canvas.drawCircle(w * fx, h * fy, r, paint)
                paint.alpha = 16
                canvas.drawCircle(w * fx + r * 0.6f, h * fy + r * 0.15f, r * 0.7f, paint)
            }

            // Specular edge.
            paint.alpha = 90
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = Color.WHITE
            canvas.drawRoundRect(
                RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), radius, radius, paint
            )
            return bitmap
        }

        // -- painted condition icon ----------------------------------------------

        private fun iconBitmap(condition: Condition, isDay: Boolean): Bitmap {
            val size = 200
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(size / 280f, size / 280f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val cx = 140f
            val cy = 140f

            when (condition) {
                Condition.CLEAR, Condition.MAINLY_CLEAR ->
                    if (isDay) drawSun(canvas, paint, cx, cy, 52f)
                    else drawMoon(canvas, paint, cx, cy, 62f)
                Condition.PARTLY_CLOUDY -> {
                    if (isDay) drawSun(canvas, paint, cx - 42f, cy - 42f, 38f)
                    else drawMoon(canvas, paint, cx - 46f, cy - 46f, 42f)
                    drawCloud(canvas, paint, cx + 18f, cy + 34f, 1.05f, 0xFFF4F9FF.toInt())
                }
                Condition.OVERCAST ->
                    drawCloud(canvas, paint, cx, cy + 6f, 1.35f, 0xFFE2ECF4.toInt())
                Condition.FOG -> {
                    drawCloud(canvas, paint, cx, cy - 22f, 1.2f, 0xFFE2ECF4.toInt())
                    paint.color = 0xFFB9D2E4.toInt()
                    paint.strokeWidth = 11f
                    paint.strokeCap = Paint.Cap.ROUND
                    for (i in 0..2) {
                        val y = cy + 58f + i * 30f
                        canvas.drawLine(cx - 62f + i * 14f, y, cx + 62f - i * 8f, y, paint)
                    }
                    paint.style = Paint.Style.FILL
                }
                Condition.DRIZZLE, Condition.RAIN, Condition.HEAVY_RAIN,
                Condition.FREEZING_RAIN -> {
                    drawCloud(canvas, paint, cx, cy - 26f, 1.25f, 0xFFF4F9FF.toInt())
                    paint.color = 0xFF5EB1E8.toInt()
                    paint.strokeWidth = 11f
                    paint.strokeCap = Paint.Cap.ROUND
                    val drops = when (condition) {
                        Condition.DRIZZLE -> listOf(-44f, 0f, 44f)
                        Condition.HEAVY_RAIN -> listOf(-64f, -32f, 0f, 32f, 64f)
                        else -> listOf(-52f, -18f, 18f, 52f)
                    }
                    val len = if (condition == Condition.DRIZZLE) 26f else 40f
                    for (dx in drops) {
                        canvas.drawLine(
                            cx + dx, cy + 48f, cx + dx - 10f, cy + 48f + len, paint
                        )
                    }
                    paint.style = Paint.Style.FILL
                }
                Condition.SNOW -> {
                    drawCloud(canvas, paint, cx, cy - 26f, 1.25f, 0xFFF4F9FF.toInt())
                    paint.color = Color.WHITE
                    for (dx in listOf(-52f, -18f, 18f, 52f)) {
                        canvas.drawCircle(cx + dx, cy + 62f, 9f, paint)
                        canvas.drawCircle(cx + dx + 12f, cy + 92f, 7f, paint)
                    }
                }
                Condition.THUNDERSTORM, Condition.HAIL -> {
                    drawCloud(canvas, paint, cx, cy - 30f, 1.25f, 0xFFD8E4F0.toInt())
                    val bolt = Path().apply {
                        moveTo(cx + 14f, cy + 34f)
                        lineTo(cx - 26f, cy + 96f)
                        lineTo(cx + 2f, cy + 96f)
                        lineTo(cx - 14f, cy + 140f)
                        lineTo(cx + 34f, cy + 72f)
                        lineTo(cx + 6f, cy + 72f)
                        close()
                    }
                    paint.color = 0xFFFFC94D.toInt()
                    canvas.drawPath(bolt, paint)
                }
            }
            return bitmap
        }

        private fun drawSun(canvas: Canvas, paint: Paint, cx: Float, cy: Float, r: Float) {
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(
                cx, cy, r * 2.1f,
                intArrayOf(0x59FFC24D, 0x00FFC24D), null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, r * 2.1f, paint)
            paint.shader = null
            paint.color = 0xFFFFB340.toInt()
            paint.strokeWidth = 11f
            paint.strokeCap = Paint.Cap.ROUND
            for (i in 0 until 8) {
                val angle = i * Math.PI / 4
                canvas.drawLine(
                    cx + (cos(angle) * (r + 16f)).toFloat(),
                    cy + (sin(angle) * (r + 16f)).toFloat(),
                    cx + (cos(angle) * (r + 38f)).toFloat(),
                    cy + (sin(angle) * (r + 38f)).toFloat(),
                    paint,
                )
            }
            paint.style = Paint.Style.FILL
            paint.color = 0xFFFFC24D.toInt()
            canvas.drawCircle(cx, cy, r, paint)
            paint.color = 0xFFFFD98A.toInt()
            canvas.drawCircle(cx - r * 0.25f, cy - r * 0.25f, r * 0.55f, paint)
        }

        private fun drawMoon(canvas: Canvas, paint: Paint, cx: Float, cy: Float, r: Float) {
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(
                cx, cy, r * 2f,
                intArrayOf(0x40B9D2F2, 0x00B9D2F2), null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, r * 2f, paint)
            paint.shader = null
            paint.color = 0xFFF2E9C9.toInt()
            canvas.drawCircle(cx, cy, r, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            canvas.drawCircle(cx + r * 0.55f, cy - r * 0.35f, r * 0.82f, paint)
            paint.xfermode = null
            // Stars
            paint.color = Color.WHITE
            canvas.drawCircle(cx + r * 0.95f, cy + r * 0.55f, 6f, paint)
            canvas.drawCircle(cx + r * 0.65f, cy + r * 1.05f, 4.5f, paint)
            canvas.drawCircle(cx - r * 0.15f, cy - r * 1.15f, 5f, paint)
        }

        private fun drawCloud(
            canvas: Canvas, paint: Paint,
            cx: Float, cy: Float, scale: Float, color: Int,
        ) {
            paint.style = Paint.Style.FILL
            // Soft shadow
            paint.color = 0x33000000
            drawCloudShape(canvas, paint, cx, cy + 8f * scale, scale)
            paint.color = color
            drawCloudShape(canvas, paint, cx, cy, scale)
            // Highlight
            paint.color = 0x66FFFFFF
            canvas.drawCircle(cx - 26f * scale, cy - 30f * scale, 30f * scale, paint)
        }

        private fun drawCloudShape(canvas: Canvas, paint: Paint, cx: Float, cy: Float, s: Float) {
            canvas.drawCircle(cx - 52f * s, cy + 12f * s, 40f * s, paint)
            canvas.drawCircle(cx - 8f * s, cy - 18f * s, 52f * s, paint)
            canvas.drawCircle(cx + 46f * s, cy + 8f * s, 42f * s, paint)
            canvas.drawRoundRect(
                RectF(cx - 88f * s, cy + 2f * s, cx + 86f * s, cy + 48f * s),
                24f * s, 24f * s, paint,
            )
        }
    }
}

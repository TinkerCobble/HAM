package com.tinkercobble.ham

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import kotlin.math.roundToInt

class DateIconWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            manager.updateAppWidget(id, remoteViews(context, manager.getAppWidgetOptions(id)))
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        manager.updateAppWidget(id, remoteViews(context, options))
    }

    companion object {
        internal fun remoteViews(context: Context, options: Bundle = Bundle.EMPTY): RemoteViews {
            if (Build.VERSION.SDK_INT >= 31) {
                val sizes = hostSizes(options).filter { it.width > 0 && it.height > 0 }.distinct()
                if (sizes.isNotEmpty()) return RemoteViews(sizes.associateWith { squareTile(context, it) })
            }

            // Traditional hosts report the portrait and landscape cell bounds separately.
            val portrait = SizeF(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat(),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat())
            val landscape = SizeF(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat(),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat())
            return if (minOf(portrait.width, portrait.height, landscape.width, landscape.height) > 0) {
                RemoteViews(squareTile(context, landscape), squareTile(context, portrait))
            } else createTile(context, R.layout.cinderdiem_date_preview)
        }

        @RequiresApi(31)
        @Suppress("DEPRECATION")
        private fun hostSizes(options: Bundle): List<SizeF> =
            if (Build.VERSION.SDK_INT >= 33) {
                options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java).orEmpty()
            } else options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty()

        private fun squareTile(context: Context, size: SizeF): RemoteViews {
            val density = context.resources.displayMetrics.density
            val horizontal = ((size.width - size.height).coerceAtLeast(0f) * density).roundToInt()
            val vertical = ((size.height - size.width).coerceAtLeast(0f) * density).roundToInt()
            return createTile(context, R.layout.cinderdiem_date_widget).apply {
                setViewPadding(R.id.date_icon_slot, horizontal / 2, vertical / 2,
                    horizontal - horizontal / 2, vertical - vertical / 2)
            }
        }

        // TextClock runs in the launcher and follows the device's local clock and zone.
        private fun createTile(context: Context, layout: Int): RemoteViews {
            val open = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val click = PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE)
            return RemoteViews(context.packageName, layout).apply {
                setOnClickPendingIntent(android.R.id.background, click)
            }
        }

        fun requestPin(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < 26) return false
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, DateIconWidget::class.java)
            return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(provider, null, null)
        }
    }
}

package com.tinkercobble.ham

import android.content.Context
import android.widget.RemoteViews
import com.tinkercobble.ham.data.ScheduleWidget
import java.time.LocalDate

class CalendarMonthWidget : CalendarGridWidget() {
    internal override val widget = ScheduleWidget.MONTH
    internal override val layout = R.layout.calendar_month_widget

    internal fun monthViews(context: Context, snapshot: CalendarWidgetSnapshot?, width: Int, height: Int,
        today: LocalDate = LocalDate.now()): RemoteViews = gridViews(context, snapshot, width, height, today)
}

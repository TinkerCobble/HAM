package com.tinkercobble.ham

import com.tinkercobble.ham.data.ScheduleWidget

class CalendarWeeksWidget : CalendarGridWidget() {
    internal override val widget = ScheduleWidget.WEEKS
    internal override val layout = R.layout.calendar_weeks_widget
}

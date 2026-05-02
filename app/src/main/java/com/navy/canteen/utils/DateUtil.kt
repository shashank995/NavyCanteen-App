package com.navy.canteen.utils

import java.util.Calendar
import java.util.Date
import java.util.TimeZone

fun Date.withoutTimeUTC(): Date {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")) // [1]
    calendar.time = this
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.time
}

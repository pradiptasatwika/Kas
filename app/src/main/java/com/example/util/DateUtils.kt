package com.example.util

import com.example.data.local.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.INDONESIAN

    private val isoFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val timeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm", Locale.US)
    }
    private val indonesianLocale = Locale.forLanguageTag("id-ID")
    private val monthNamesShortId = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val monthNamesShortEn = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val monthNamesFullId = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val monthNamesFullEn = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val dayNamesShortId = arrayOf(
        "", "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"
    )
    private val dayNamesShortEn = arrayOf(
        "", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    private val monthNamesShort: Array<String>
        get() = if (currentLanguage == AppLanguage.ENGLISH) monthNamesShortEn else monthNamesShortId

    private val monthNamesFull: Array<String>
        get() = if (currentLanguage == AppLanguage.ENGLISH) monthNamesFullEn else monthNamesFullId

    private val dayNamesShort: Array<String>
        get() = if (currentLanguage == AppLanguage.ENGLISH) dayNamesShortEn else dayNamesShortId

    fun todayIso(): String = formatIso(Calendar.getInstance())

    fun offsetDaysIso(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return formatIso(cal)
    }

    fun formatIso(cal: Calendar): String = isoFormat.get()!!.format(cal.time)

    fun millisToIso(millis: Long): String = isoFormat.get()!!.format(Date(millis))

    fun isoToMillis(isoDate: String): Long {
        val parts = isoDate.split("-")
        if (parts.size != 3) return System.currentTimeMillis()
        val year = parts[0].toIntOrNull() ?: return System.currentTimeMillis()
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        val day = parts[2].toIntOrNull() ?: 1
        val cal = Calendar.getInstance()
        cal.set(year, month, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isValidIsoDate(isoDate: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(isoDate)) return false
        return try {
            isoFormat.get()!!.parse(isoDate) != null
        } catch (_: Exception) {
            false
        }
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun weekRangeIso(): Pair<String, String> {
        val endCal = Calendar.getInstance()
        val startCal = Calendar.getInstance()
        startCal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = startCal.get(Calendar.DAY_OF_WEEK)
        val diffToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        startCal.add(Calendar.DAY_OF_YEAR, diffToMonday)
        return formatIso(startCal) to formatIso(endCal)
    }

    fun monthRangeIso(year: Int, month1Based: Int): Pair<String, String> {
        val startCal = Calendar.getInstance()
        startCal.set(year, month1Based - 1, 1, 0, 0, 0)
        val lastDay = startCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val endCal = Calendar.getInstance()
        endCal.set(year, month1Based - 1, lastDay, 23, 59, 59)
        return formatIso(startCal) to formatIso(endCal)
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        cal.set(year, month1Based - 1, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun formatMonthLabel(year: Int, month1Based: Int): String {
        val safeIdx = (month1Based - 1).coerceIn(0, 11)
        return "${monthNamesFull[safeIdx]} $year"
    }

    fun formatMonthShortLabel(year: Int, month1Based: Int): String {
        val safeIdx = (month1Based - 1).coerceIn(0, 11)
        return "${monthNamesShort[safeIdx]} $year"
    }

    fun formatShortDate(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val day = parts[2].toIntOrNull() ?: return isoDate
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val monthName = monthNamesShort.getOrElse(monthIdx) { "" }
        return "$day $monthName"
    }

    fun formatFriendlyDateHeader(isoDate: String): String {
        val today = todayIso()
        val yesterday = offsetDaysIso(-1)
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0].toIntOrNull() ?: return isoDate
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        val day = parts[2].toIntOrNull() ?: return isoDate

        val cal = Calendar.getInstance()
        cal.set(year, month, day)
        val dayOfWeekName = dayNamesShort.getOrElse(cal.get(Calendar.DAY_OF_WEEK)) { "" }
        val monthName = monthNamesShort.getOrElse(month) { "" }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val baseDate = if (year == currentYear) {
            "$dayOfWeekName, $day $monthName"
        } else {
            "$dayOfWeekName, $day $monthName $year"
        }

        val todayLabel = if (currentLanguage == AppLanguage.ENGLISH) "Today" else "Hari Ini"
        val yesterdayLabel = if (currentLanguage == AppLanguage.ENGLISH) "Yesterday" else "Kemarin"
        return when (isoDate) {
            today -> "$todayLabel • $baseDate"
            yesterday -> "$yesterdayLabel • $baseDate"
            else -> baseDate
        }
    }

    fun formatFullDate(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0].toIntOrNull() ?: return isoDate
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        val day = parts[2].toIntOrNull() ?: return isoDate
        val monthName = monthNamesFull.getOrElse(month) { "" }
        return "$day $monthName $year"
    }

    fun formatTime(millis: Long): String = timeFormat.get()!!.format(Date(millis))

    fun yearMonthFromIso(isoDate: String): Pair<Int, Int> {
        val parts = isoDate.split("-")
        if (parts.size != 3) return currentYearMonth()
        val year = parts[0].toIntOrNull() ?: return currentYearMonth()
        val month = parts[1].toIntOrNull() ?: return currentYearMonth()
        return year to month
    }

    fun timestampFileSuffix(): String {
        return SimpleDateFormat("yyyyMMdd_HHmm", indonesianLocale).format(Date())
    }
}

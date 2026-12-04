package com.example.domain

import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import java.util.Calendar

data class ScheduledLessonItem(
  val lesson: LessonEntity,
  val bell: BellSlotEntity,
  val startEpochMillis: Long,
  val endEpochMillis: Long,
)

sealed interface ScheduleStatus {
  val todaySchedule: List<ScheduledLessonItem>
  val nextUpdateEpochMillis: Long?

  data class InLesson(
    val current: ScheduledLessonItem,
    val next: ScheduledLessonItem?,
    val nextBreakMinutes: Int?,
    val nextBreakDurationMillis: Long?,
    val remainingMillis: Long,
    val totalMillis: Long,
    val endEpochMillis: Long,
    override val todaySchedule: List<ScheduledLessonItem>,
  ) : ScheduleStatus {
    override val nextUpdateEpochMillis: Long = endEpochMillis
    val progress: Float
      get() =
        if (totalMillis <= 0L) 0f
        else ((totalMillis - remainingMillis).toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
  }

  data class InBreak(
    val previous: ScheduledLessonItem,
    val next: ScheduledLessonItem,
    val breakMinutes: Int,
    val remainingMillis: Long,
    val totalMillis: Long,
    val endEpochMillis: Long,
    override val todaySchedule: List<ScheduledLessonItem>,
  ) : ScheduleStatus {
    override val nextUpdateEpochMillis: Long = endEpochMillis
    val progress: Float
      get() =
        if (totalMillis <= 0L) 0f
        else ((totalMillis - remainingMillis).toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
  }

  data class BeforeSchool(
    val first: ScheduledLessonItem,
    val remainingMillis: Long,
    val startEpochMillis: Long,
    override val todaySchedule: List<ScheduledLessonItem>,
  ) : ScheduleStatus {
    override val nextUpdateEpochMillis: Long = startEpochMillis
  }

  data class AfterSchool(
    val nextDayLabel: String,
    val nextDayFirstLesson: LessonEntity?,
    val nextDayFirstBell: BellSlotEntity?,
    val isDayOff: Boolean,
    override val todaySchedule: List<ScheduledLessonItem>,
    override val nextUpdateEpochMillis: Long? = null,
  ) : ScheduleStatus
}

object ScheduleTimeCalculator {

  fun dayOfWeekFromCalendar(calendar: Calendar): Int =
    when (calendar.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 1
      Calendar.TUESDAY -> 2
      Calendar.WEDNESDAY -> 3
      Calendar.THURSDAY -> 4
      Calendar.FRIDAY -> 5
      Calendar.SATURDAY -> 6
      Calendar.SUNDAY -> 7
      else -> 1
    }

  fun dayNameShort(dayOfWeek: Int): String =
    when (dayOfWeek) {
      1 -> "Пн"
      2 -> "Вт"
      3 -> "Ср"
      4 -> "Чт"
      5 -> "Пт"
      6 -> "Сб"
      7 -> "Вс"
      else -> ""
    }

  fun dayNameFull(dayOfWeek: Int): String =
    when (dayOfWeek) {
      1 -> "Понедельник"
      2 -> "Вторник"
      3 -> "Среда"
      4 -> "Четверг"
      5 -> "Пятница"
      6 -> "Суббота"
      7 -> "Воскресенье"
      else -> ""
    }

  fun computeStatus(
    nowMillis: Long,
    allLessons: List<LessonEntity>,
    bellSlots: List<BellSlotEntity>,
  ): ScheduleStatus {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val today = dayOfWeekFromCalendar(cal)
    val bellMap = bellSlots.associateBy { it.lessonNumber }

    val todayItems =
      allLessons
        .filter { it.dayOfWeek == today }
        .sortedBy { it.lessonNumber }
        .mapNotNull { lesson ->
          val bell = bellMap[lesson.lessonNumber] ?: return@mapNotNull null
          val startMillis =
            epochForTimeOnDate(cal, bell.startHour, bell.startMinute, bell.startSecond)
          val endMillis =
            epochForTimeOnDate(cal, bell.endHour, bell.endMinute, bell.endSecond)
          ScheduledLessonItem(
            lesson = lesson,
            bell = bell,
            startEpochMillis = startMillis,
            endEpochMillis = endMillis,
          )
        }

    if (todayItems.isNotEmpty()) {
      for (i in todayItems.indices) {
        val item = todayItems[i]
        if (nowMillis in item.startEpochMillis until item.endEpochMillis) {
          val next = todayItems.getOrNull(i + 1)
          val breakDur =
            next?.let { (it.startEpochMillis - item.endEpochMillis).coerceAtLeast(1000L) }
          val breakMins =
            breakDur?.let { (it / 60_000L).toInt().coerceAtLeast(1) }
          return ScheduleStatus.InLesson(
            current = item,
            next = next,
            nextBreakMinutes = breakMins,
            nextBreakDurationMillis = breakDur,
            remainingMillis = (item.endEpochMillis - nowMillis).coerceAtLeast(0L),
            totalMillis = (item.endEpochMillis - item.startEpochMillis).coerceAtLeast(1L),
            endEpochMillis = item.endEpochMillis,
            todaySchedule = todayItems,
          )
        }
      }

      for (i in 0 until todayItems.size - 1) {
        val prev = todayItems[i]
        val next = todayItems[i + 1]
        if (nowMillis in prev.endEpochMillis until next.startEpochMillis) {
          val totalBreak = (next.startEpochMillis - prev.endEpochMillis).coerceAtLeast(1L)
          val breakMins = (totalBreak / 60_000L).toInt().coerceAtLeast(1)
          return ScheduleStatus.InBreak(
            previous = prev,
            next = next,
            breakMinutes = breakMins,
            remainingMillis = (next.startEpochMillis - nowMillis).coerceAtLeast(0L),
            totalMillis = totalBreak,
            endEpochMillis = next.startEpochMillis,
            todaySchedule = todayItems,
          )
        }
      }

      val first = todayItems.first()
      if (nowMillis < first.startEpochMillis) {
        return ScheduleStatus.BeforeSchool(
          first = first,
          remainingMillis = (first.startEpochMillis - nowMillis).coerceAtLeast(0L),
          startEpochMillis = first.startEpochMillis,
          todaySchedule = todayItems,
        )
      }
    }

    val midnightNextDay = nextMidnightMillis(cal)

    for (offset in 1..7) {
      val candidateDay = ((today - 1 + offset) % 7) + 1
      val dayLessons =
        allLessons.filter { it.dayOfWeek == candidateDay }.sortedBy { it.lessonNumber }
      if (dayLessons.isNotEmpty()) {
        val firstLesson = dayLessons.first()
        val label =
          when (offset) {
            1 -> "Завтра"
            else -> dayNameFull(candidateDay)
          }
        return ScheduleStatus.AfterSchool(
          nextDayLabel = label,
          nextDayFirstLesson = firstLesson,
          nextDayFirstBell = bellMap[firstLesson.lessonNumber],
          isDayOff = todayItems.isEmpty(),
          todaySchedule = todayItems,
          nextUpdateEpochMillis = midnightNextDay,
        )
      }
    }

    return ScheduleStatus.AfterSchool(
      nextDayLabel = "Пн",
      nextDayFirstLesson = null,
      nextDayFirstBell = null,
      isDayOff = todayItems.isEmpty(),
      todaySchedule = todayItems,
      nextUpdateEpochMillis = midnightNextDay,
    )
  }

  private fun nextMidnightMillis(baseCal: Calendar): Long {
    val c = baseCal.clone() as Calendar
    c.add(Calendar.DAY_OF_YEAR, 1)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 5)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
  }

  private fun epochForTimeOnDate(
    baseCal: Calendar,
    hour: Int,
    minute: Int,
    second: Int,
  ): Long {
    val c = baseCal.clone() as Calendar
    c.set(Calendar.HOUR_OF_DAY, hour)
    c.set(Calendar.MINUTE, minute)
    c.set(Calendar.SECOND, second.coerceIn(0, 59))
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
  }

  fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
      "%02d:%02d".format(minutes, seconds)
    }
  }

  fun formatBreakDuration(secondsTotal: Int): String {
    val safe = secondsTotal.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return when {
      secs == 0 -> "$mins мин"
      mins == 0 -> "$secs сек"
      else -> "$mins мин $secs сек"
    }
  }
}

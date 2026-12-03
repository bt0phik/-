package com.example.domain

import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import java.util.Calendar

data class ParsedScheduleResult(
  val lessons: List<LessonEntity>,
  val bells: List<BellSlotEntity>,
  val detectedDays: Set<Int>,
  val summary: String,
)

object MoyaShkolaParser {

  private val timeRangeRegex =
    Regex("""(\d{1,2})[:.](\d{2})(?:[:.](\d{2}))?\s*[-–—]\s*(\d{1,2})[:.](\d{2})(?:[:.](\d{2}))?""")
  private val leadingNumberRegex = Regex("""^\s*(\d{1,2})\s*[.):\-]\s*(.+)$""")
  private val roomRegex =
    Regex("""(?i)(?:каб\.?|кабинет|к\.|ауд\.?)\s*([а-яa-z0-9\-/]+)""")

  private val standaloneLessonNumRegex = Regex("""^(?:(\d{1,2})\s*(?:урок|пара)|(?:урок|пара)\s*(\d{1,2})|(\d{1,2}))$""", RegexOption.IGNORE_CASE)

  fun parse(rawText: String, fallbackDayOfWeek: Int = 1): ParsedScheduleResult {
    val initial = rawText.trim()
    if (initial.isEmpty()) {
      return ParsedScheduleResult(emptyList(), emptyList(), emptySet(), "Пустой текст")
    }

    if (
      initial.contains("BEGIN:VCALENDAR", ignoreCase = true) ||
        initial.contains("BEGIN:VEVENT", ignoreCase = true)
    ) {
      return parseIcs(initial)
    }

    val trimmed =
      if (initial.contains("<html", ignoreCase = true) || initial.contains("<div", ignoreCase = true) || initial.contains("<tr", ignoreCase = true)) {
        stripHtmlToLines(initial)
      } else {
        initial
      }

    val lessons = mutableListOf<LessonEntity>()
    val bellsMap = linkedMapOf<Int, BellSlotEntity>()
    var currentDay = fallbackDayOfWeek.coerceIn(1, 6)
    var autoLessonCounter = 1
    var pendingTimeSlot: BellSlotEntity? = null
    var pendingLessonNumber: Int? = null
    var pendingRoom: String = ""

    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
    for (line in lines) {
      val detectedDay = detectDayHeader(line)
      if (detectedDay != null) {
        currentDay = detectedDay
        autoLessonCounter = 1
        pendingTimeSlot = null
        pendingLessonNumber = null
        pendingRoom = ""
        continue
      }

      if (isNoiseUiLine(line)) continue

      // Standalone "1", "1 урок", "Урок 1"
      val standaloneNum = standaloneLessonNumRegex.find(line)
      if (standaloneNum != null) {
        val n =
          (standaloneNum.groupValues[1].ifEmpty {
            standaloneNum.groupValues[2].ifEmpty { standaloneNum.groupValues[3] }
          }).toIntOrNull()
        if (n != null && n in 1..10) {
          pendingLessonNumber = n
        }
        continue
      }

      val timeMatch = timeRangeRegex.find(line)
      var cleaned =
        if (timeMatch != null) {
          line.replace(timeMatch.value, " ").trim()
        } else {
          line
        }

      var lessonNum: Int? = null
      val numMatch = leadingNumberRegex.find(cleaned)
      if (numMatch != null) {
        val parsedNum = numMatch.groupValues[1].toIntOrNull()
        if (parsedNum != null && parsedNum in 1..10) {
          lessonNum = parsedNum
          cleaned = numMatch.groupValues[2].trim()
        }
      }

      var room = ""
      val roomMatch = roomRegex.find(cleaned)
      if (roomMatch != null) {
        room = roomMatch.groupValues[1].trim()
        cleaned = cleaned.replace(roomMatch.value, " ").trim()
      }

      val subject =
        cleaned
          .replace(Regex("""[•|;,]+"""), " ")
          .replace(Regex("""\s{2,}"""), " ")
          .trim(' ', '-', '–', '.', ':')

      val effectiveNumHint = lessonNum ?: pendingLessonNumber ?: autoLessonCounter

      val parsedTimeBell =
        timeMatch?.let { tm ->
          val sh = tm.groupValues[1].toIntOrNull() ?: 8
          val sm = tm.groupValues[2].toIntOrNull() ?: 30
          val ss = tm.groupValues[3].toIntOrNull() ?: 0
          val eh = tm.groupValues[4].toIntOrNull() ?: 9
          val em = tm.groupValues[5].toIntOrNull() ?: 15
          val es = tm.groupValues[6].toIntOrNull() ?: 0
          if (sh in 7..21 && eh in 7..22 && sm in 0..59 && em in 0..59 && ss in 0..59 && es in 0..59) {
            BellSlotEntity(
              lessonNumber = effectiveNumHint.coerceIn(1, 10),
              startHour = sh,
              startMinute = sm,
              endHour = eh,
              endMinute = em,
              startSecond = ss,
              endSecond = es,
            )
          } else null
        }

      // If the line had only time/room/number without a subject name
      if (subject.length < 2) {
        if (parsedTimeBell != null) {
          pendingTimeSlot = parsedTimeBell
        }
        if (lessonNum != null) {
          pendingLessonNumber = lessonNum
        }
        if (room.isNotBlank()) {
          val last = lessons.lastOrNull()
          if (last != null && last.dayOfWeek == currentDay && last.room.isBlank() && pendingTimeSlot == null) {
            lessons[lessons.lastIndex] = last.copy(room = room)
          } else {
            pendingRoom = room
          }
        }
        continue
      }

      val resolvedNumber = effectiveNumHint.coerceIn(1, 10)
      autoLessonCounter = (resolvedNumber + 1).coerceAtMost(10)

      val effectiveBell = parsedTimeBell ?: pendingTimeSlot?.copy(lessonNumber = resolvedNumber)
      val effectiveRoom = room.ifBlank { pendingRoom }
      pendingTimeSlot = null
      pendingLessonNumber = null
      pendingRoom = ""

      if (effectiveBell != null) {
        val existing = bellsMap[resolvedNumber]
        val hasMorePrecision =
          existing != null &&
            existing.startSecond == 0 &&
            existing.endSecond == 0 &&
            (effectiveBell.startSecond != 0 || effectiveBell.endSecond != 0)
        if (existing == null || hasMorePrecision) {
          bellsMap[resolvedNumber] = effectiveBell
        }
      }

      lessons.add(
        LessonEntity(
          dayOfWeek = currentDay,
          lessonNumber = resolvedNumber,
          subject = subject.replaceFirstChar { it.uppercaseChar() },
          room = effectiveRoom,
          teacher = "",
        )
      )
    }

    val days = lessons.map { it.dayOfWeek }.toSet()
    val summary =
      if (lessons.isEmpty()) {
        "Не удалось распознать уроки. Проверьте формат текста."
      } else {
        "Распознано уроков: ${lessons.size}, дней: ${days.size}" +
          if (bellsMap.isNotEmpty()) ", звонков: ${bellsMap.size}" else ""
      }
    return ParsedScheduleResult(
      lessons = lessons,
      bells = bellsMap.values.sortedBy { it.lessonNumber },
      detectedDays = days,
      summary = summary,
    )
  }

  private fun stripHtmlToLines(html: String): String {
    return html
      .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), "\n")
      .replace(Regex("(?i)</(tr|div|p|li|h1|h2|h3|h4|section|article|br)>"), "\n")
      .replace(Regex("(?i)<td[^>]*>"), " ")
      .replace(Regex("<[^>]+>"), " ")
      .replace("&nbsp;", " ")
      .replace("&ndash;", "-")
      .replace("&mdash;", "-")
      .replace("&amp;", "&")
  }

  private fun isNoiseUiLine(line: String): Boolean {
    val l = line.lowercase()
    return l == "расписание" ||
      l == "расписание уроков" ||
      l == "урок" ||
      l == "уроки" ||
      l == "домашнее задание" ||
      l == "д/з" ||
      l == "оценки" ||
      l == "звонки" ||
      l == "подробнее" ||
      l == "сегодня" ||
      l.startsWith("перемена") ||
      l.startsWith("текущая неделя")
  }

  private fun detectDayHeader(line: String): Int? {
    val lower = line.lowercase().trim(' ', ':', '-', '—', '.')
    if (lower.length > 42) return null
    return when {
      lower.contains("понедельник") || lower == "пн" || lower.startsWith("пн,") || lower.startsWith("пн ") -> 1
      lower.contains("вторник") || lower == "вт" || lower.startsWith("вт,") || lower.startsWith("вт ") -> 2
      lower.contains("среда") || lower.contains("среду") || lower == "ср" || lower.startsWith("ср,") || lower.startsWith("ср ") -> 3
      lower.contains("четверг") || lower == "чт" || lower.startsWith("чт,") || lower.startsWith("чт ") -> 4
      lower.contains("пятница") || lower.contains("пятницу") || lower == "пт" || lower.startsWith("пт,") || lower.startsWith("пт ") -> 5
      lower.contains("суббота") || lower.contains("субботу") || lower == "сб" || lower.startsWith("сб,") || lower.startsWith("сб ") -> 6
      else -> null
    }
  }

  private fun parseIcs(icsText: String): ParsedScheduleResult {
    val events = icsText.split(Regex("(?i)BEGIN:VEVENT"))
    val lessonsByDay = linkedMapOf<Int, MutableList<Triple<Int, Int, Pair<String, String>>>>()
    val bellsMap = linkedMapOf<Int, BellSlotEntity>()

    for (rawEvent in events.drop(1)) {
      val summaryLine =
        Regex("(?m)^SUMMARY[^:]*:(.+)$").find(rawEvent)?.groupValues?.get(1)?.trim() ?: continue
      val dtStart =
        Regex("(?m)^DTSTART[^:]*:(\\d{8}T\\d{4,6})").find(rawEvent)?.groupValues?.get(1)
          ?: continue
      val dtEnd =
        Regex("(?m)^DTEND[^:]*:(\\d{8}T\\d{4,6})").find(rawEvent)?.groupValues?.get(1)
      val location =
        Regex("(?m)^LOCATION[^:]*:(.*)$").find(rawEvent)?.groupValues?.get(1)?.trim().orEmpty()

      val year = dtStart.substring(0, 4).toIntOrNull() ?: continue
      val month = dtStart.substring(4, 6).toIntOrNull() ?: continue
      val day = dtStart.substring(6, 8).toIntOrNull() ?: continue
      val startHour = dtStart.substring(9, 11).toIntOrNull() ?: continue
      val startMin = dtStart.substring(11, 13).toIntOrNull() ?: continue
      val startSec = if (dtStart.length >= 15) dtStart.substring(13, 15).toIntOrNull() ?: 0 else 0

      val endHour = dtEnd?.substring(9, 11)?.toIntOrNull() ?: startHour
      val endMin = dtEnd?.substring(11, 13)?.toIntOrNull() ?: ((startMin + 45) % 60)
      val endSec =
        if (dtEnd != null && dtEnd.length >= 15) dtEnd.substring(13, 15).toIntOrNull() ?: 0 else 0

      val cal =
        Calendar.getInstance().apply {
          set(year, month - 1, day, startHour, startMin, startSec)
        }
      val dow = ScheduleTimeCalculator.dayOfWeekFromCalendar(cal)
      if (dow > 6) continue

      val list = lessonsByDay.getOrPut(dow) { mutableListOf() }
      list.add(
        Triple(
          startHour * 3600 + startMin * 60 + startSec,
          endHour * 3600 + endMin * 60 + endSec,
          summaryLine to location,
        )
      )
    }

    val lessons = mutableListOf<LessonEntity>()
    for ((dow, dayEvents) in lessonsByDay) {
      dayEvents
        .sortedBy { it.first }
        .distinctBy { it.first }
        .take(8)
        .forEachIndexed { idx, (startTotalSec, endTotalSec, info) ->
          val num = idx + 1
          lessons.add(
            LessonEntity(
              dayOfWeek = dow,
              lessonNumber = num,
              subject = info.first,
              room = info.second,
            )
          )
          bellsMap[num] =
            BellSlotEntity(
              lessonNumber = num,
              startHour = startTotalSec / 3600,
              startMinute = (startTotalSec % 3600) / 60,
              endHour = endTotalSec / 3600,
              endMinute = (endTotalSec % 3600) / 60,
              startSecond = startTotalSec % 60,
              endSecond = endTotalSec % 60,
            )
        }
    }

    val days = lessons.map { it.dayOfWeek }.toSet()
    val summary =
      if (lessons.isEmpty()) "В файле .ics не найдено уроков"
      else "Импортировано из календаря: ${lessons.size} уроков (${days.size} дн.)"
    return ParsedScheduleResult(lessons, bellsMap.values.toList(), days, summary)
  }
}

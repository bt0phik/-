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
    Regex("""(\d{1,2})[:.](\d{2})\s*[-–—]\s*(\d{1,2})[:.](\d{2})""")
  private val leadingNumberRegex = Regex("""^\s*(\d{1,2})\s*[.):\-]\s*(.+)$""")
  private val roomRegex =
    Regex("""(?i)(?:каб\.?|кабинет|к\.|ауд\.?)\s*([а-яa-z0-9\-/]+)""")

  fun parse(rawText: String, fallbackDayOfWeek: Int = 1): ParsedScheduleResult {
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) {
      return ParsedScheduleResult(emptyList(), emptyList(), emptySet(), "Пустой текст")
    }

    if (trimmed.contains("BEGIN:VCALENDAR", ignoreCase = true) ||
      trimmed.contains("BEGIN:VEVENT", ignoreCase = true)
    ) {
      return parseIcs(trimmed)
    }

    val lessons = mutableListOf<LessonEntity>()
    val bellsMap = linkedMapOf<Int, BellSlotEntity>()
    var currentDay = fallbackDayOfWeek.coerceIn(1, 6)
    var autoLessonCounter = 1

    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
    for (line in lines) {
      val detectedDay = detectDayHeader(line)
      if (detectedDay != null) {
        currentDay = detectedDay
        autoLessonCounter = 1
        continue
      }

      // Extract time range if present
      val timeMatch = timeRangeRegex.find(line)
      var cleaned =
        if (timeMatch != null) {
          line.replace(timeMatch.value, " ").trim()
        } else {
          line
        }

      // Extract leading lesson number if present
      var lessonNum: Int? = null
      val numMatch = leadingNumberRegex.find(cleaned)
      if (numMatch != null) {
        val parsedNum = numMatch.groupValues[1].toIntOrNull()
        if (parsedNum != null && parsedNum in 1..10) {
          lessonNum = parsedNum
          cleaned = numMatch.groupValues[2].trim()
        }
      }

      // Extract room number
      var room = ""
      val roomMatch = roomRegex.find(cleaned)
      if (roomMatch != null) {
        room = roomMatch.groupValues[1].trim()
        cleaned = cleaned.replace(roomMatch.value, " ").trim()
      }

      // Clean separators and noise
      val subject =
        cleaned
          .replace(Regex("""[•|;,]+"""), " ")
          .replace(Regex("""\s{2,}"""), " ")
          .trim(' ', '-', '–', '.', ':')

      if (subject.length < 2) continue

      val resolvedNumber =
        (lessonNum ?: autoLessonCounter).coerceIn(1, 8)
      autoLessonCounter = (resolvedNumber + 1).coerceAtMost(8)

      if (timeMatch != null) {
        val sh = timeMatch.groupValues[1].toIntOrNull() ?: 8
        val sm = timeMatch.groupValues[2].toIntOrNull() ?: 30
        val eh = timeMatch.groupValues[3].toIntOrNull() ?: 9
        val em = timeMatch.groupValues[4].toIntOrNull() ?: 15
        if (sh in 7..21 && eh in 7..22 && sm in 0..59 && em in 0..59) {
          bellsMap[resolvedNumber] =
            BellSlotEntity(
              lessonNumber = resolvedNumber,
              startHour = sh,
              startMinute = sm,
              endHour = eh,
              endMinute = em,
            )
        }
      }

      lessons.add(
        LessonEntity(
          dayOfWeek = currentDay,
          lessonNumber = resolvedNumber,
          subject = subject.replaceFirstChar { it.uppercaseChar() },
          room = room,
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

  private fun detectDayHeader(line: String): Int? {
    val lower = line.lowercase().trim(' ', ':', '-', '—', '.')
    return when {
      lower.startsWith("понедельник") || lower == "пн" -> 1
      lower.startsWith("вторник") || lower == "вт" -> 2
      lower.startsWith("среда") || lower == "ср" -> 3
      lower.startsWith("четверг") || lower == "чт" -> 4
      lower.startsWith("пятница") || lower == "пт" -> 5
      lower.startsWith("суббота") || lower == "сб" -> 6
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

      val endHour = dtEnd?.substring(9, 11)?.toIntOrNull() ?: startHour
      val endMin = dtEnd?.substring(11, 13)?.toIntOrNull() ?: ((startMin + 45) % 60)

      val cal =
        Calendar.getInstance().apply {
          set(year, month - 1, day, startHour, startMin, 0)
        }
      val dow = ScheduleTimeCalculator.dayOfWeekFromCalendar(cal)
      if (dow > 6) continue

      val list = lessonsByDay.getOrPut(dow) { mutableListOf() }
      list.add(
        Triple(
          startHour * 60 + startMin,
          endHour * 60 + endMin,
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
        .forEachIndexed { idx, (startTotal, endTotal, info) ->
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
              startHour = startTotal / 60,
              startMinute = startTotal % 60,
              endHour = endTotal / 60,
              endMinute = endTotal % 60,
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

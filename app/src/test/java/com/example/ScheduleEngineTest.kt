package com.example

import com.example.data.local.DefaultEighthGradeData
import com.example.domain.MoyaShkolaParser
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleEngineTest {

  private fun mondayAt(hour: Int, minute: Int, second: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, second)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  @Test
  fun `detects active 8th grade lesson and break duration`() {
    val status =
      ScheduleTimeCalculator.computeStatus(
        nowMillis = mondayAt(9, 40, 0),
        allLessons = DefaultEighthGradeData.defaultLessons,
        bellSlots = DefaultEighthGradeData.defaultBells,
      )
    assertTrue(status is ScheduleStatus.InLesson)
    val inLesson = status as ScheduleStatus.InLesson
    assertEquals("Алгебра", inLesson.current.lesson.subject)
    assertEquals("Русский язык", inLesson.next?.lesson?.subject)
    assertEquals(20, inLesson.nextBreakMinutes)
    assertEquals(30 * 60_000L, inLesson.remainingMillis)
  }

  @Test
  fun `detects active break and exact remaining countdown`() {
    val status =
      ScheduleTimeCalculator.computeStatus(
        nowMillis = mondayAt(10, 15, 30),
        allLessons = DefaultEighthGradeData.defaultLessons,
        bellSlots = DefaultEighthGradeData.defaultBells,
      )
    assertTrue(status is ScheduleStatus.InBreak)
    val inBreak = status as ScheduleStatus.InBreak
    assertEquals(20, inBreak.breakMinutes)
    assertEquals("Русский язык", inBreak.next.lesson.subject)
    assertEquals("14:30", ScheduleTimeCalculator.formatCountdown(inBreak.remainingMillis))
  }

  @Test
  fun `parses copied moya shkola schedule text with days times and rooms`() {
    val raw =
      """
      Понедельник
      1. 08:30-09:15 Алгебра каб. 304
      2. 09:25-10:10 Физика каб. 402
      Вторник
      1. 08:30-09:15 Химия к. 410
      """
        .trimIndent()

    val parsed = MoyaShkolaParser.parse(raw)
    assertEquals(3, parsed.lessons.size)
    assertEquals(setOf(1, 2), parsed.detectedDays)
    assertEquals("Алгебра", parsed.lessons[0].subject)
    assertEquals("304", parsed.lessons[0].room)
    assertEquals("Химия", parsed.lessons[2].subject)
    assertEquals("410", parsed.lessons[2].room)
    assertEquals(2, parsed.bells.size)
  }
}

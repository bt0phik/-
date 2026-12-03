package com.example

import com.example.data.local.BellSlotEntity
import com.example.data.local.DefaultEighthGradeData
import com.example.data.local.LessonEntity
import com.example.data.model.BlockAlignment
import com.example.data.model.WidgetBlockType
import com.example.data.model.WidgetStyleConfig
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
  fun `supports bell seconds and never goes negative at exact lesson end`() {
    val bellsWithSeconds =
      listOf(
        BellSlotEntity(1, 8, 30, 9, 15, startSecond = 15, endSecond = 45),
        BellSlotEntity(2, 9, 25, 10, 10, startSecond = 10, endSecond = 0),
      )
    val lessons =
      listOf(
        LessonEntity(dayOfWeek = 1, lessonNumber = 1, subject = "Физика", room = "202"),
        LessonEntity(dayOfWeek = 1, lessonNumber = 2, subject = "Химия", room = "305"),
      )

    // At 09:15:30 lesson 1 is still active (ends at 09:15:45)
    val almostDone =
      ScheduleTimeCalculator.computeStatus(
        nowMillis = mondayAt(9, 15, 30),
        allLessons = lessons,
        bellSlots = bellsWithSeconds,
      )
    assertTrue(almostDone is ScheduleStatus.InLesson)
    assertEquals(15_000L, (almostDone as ScheduleStatus.InLesson).remainingMillis)

    // Exactly at 09:15:45 it transitions immediately to InBreak with non-negative countdown
    val justEnded =
      ScheduleTimeCalculator.computeStatus(
        nowMillis = mondayAt(9, 15, 45),
        allLessons = lessons,
        bellSlots = bellsWithSeconds,
      )
    assertTrue(justEnded is ScheduleStatus.InBreak)
    val br = justEnded as ScheduleStatus.InBreak
    assertTrue(br.remainingMillis >= 0L)
    assertEquals("09:25", ScheduleTimeCalculator.formatCountdown(br.remainingMillis))
    assertEquals("08:30:15–09:15:45", bellsWithSeconds[0].formattedRange())
    assertEquals("9 мин 25 сек", ScheduleTimeCalculator.formatBreakDuration((br.totalMillis / 1000L).toInt()))
  }

  @Test
  fun `parses copied moya shkola schedule text with days times and rooms`() {
    val raw =
      """
      Понедельник
      1. 08:30:10-09:15:20 Алгебра каб. 304
      2. 09:25-10:10 Физика каб. 402
      Вторник
      08:30-09:15
      Химия к. 410
      """
        .trimIndent()

    val parsed = MoyaShkolaParser.parse(raw)
    assertEquals(3, parsed.lessons.size)
    assertEquals(setOf(1, 2), parsed.detectedDays)
    assertEquals("Алгебра", parsed.lessons[0].subject)
    assertEquals("304", parsed.lessons[0].room)
    assertEquals(10, parsed.bells[0].startSecond)
    assertEquals(20, parsed.bells[0].endSecond)
    assertEquals("Химия", parsed.lessons[2].subject)
    assertEquals("410", parsed.lessons[2].room)
    assertEquals(2, parsed.bells.size)
  }

  @Test
  fun `parses multiline portal blocks with standalone numbers rooms and dates`() {
    val raw =
      """
      Понедельник, 14 октября
      1 урок
      08:30 – 09:15
      Алгебра
      каб. 304
      2 урок
      09:25 – 10:10
      Физика
      каб. 402
      """
        .trimIndent()

    val parsed = MoyaShkolaParser.parse(raw)
    assertEquals(2, parsed.lessons.size)
    assertEquals("Алгебра", parsed.lessons[0].subject)
    assertEquals("304", parsed.lessons[0].room)
    assertEquals(1, parsed.lessons[0].lessonNumber)
    assertEquals("Физика", parsed.lessons[1].subject)
    assertEquals("402", parsed.lessons[1].room)
    assertEquals(2, parsed.lessons[1].lessonNumber)
    assertEquals(2, parsed.bells.size)
  }
}

package com.example

import com.example.data.local.BellSlotEntity
import com.example.data.local.DefaultEighthGradeData
import com.example.data.local.LessonEntity
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
  fun `after school schedules automatic refresh for next day`() {
    val now = mondayAt(18, 0, 0)
    val status =
      ScheduleTimeCalculator.computeStatus(
        nowMillis = now,
        allLessons = DefaultEighthGradeData.defaultLessons,
        bellSlots = DefaultEighthGradeData.defaultBells,
      )
    assertTrue(status is ScheduleStatus.AfterSchool)
    val nextUpdate = status.nextUpdateEpochMillis
    assertNotNull(nextUpdate)
    assertTrue(nextUpdate!! > now)
  }
}

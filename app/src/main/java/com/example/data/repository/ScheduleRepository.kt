package com.example.data.repository

import android.content.Context
import com.example.data.local.BellSlotEntity
import com.example.data.local.DefaultEighthGradeData
import com.example.data.local.LessonEntity
import com.example.data.local.ScheduleDao
import com.example.data.local.SchoolDatabase
import com.example.data.local.WidgetStyleRepository
import com.example.data.model.WidgetStyleConfig
import kotlinx.coroutines.flow.Flow

class ScheduleRepository(
  private val dao: ScheduleDao,
  private val styleRepository: WidgetStyleRepository,
) {
  val allLessons: Flow<List<LessonEntity>> = dao.observeAllLessons()
  val bellSlots: Flow<List<BellSlotEntity>> = dao.observeBellSlots()
  val widgetStyle: Flow<WidgetStyleConfig> = styleRepository.styleFlow
  val lastImportInfo: Flow<String> = styleRepository.lastImportInfoFlow

  suspend fun ensureSeeded() {
    if (dao.countBellSlots() == 0) {
      dao.insertBellSlots(DefaultEighthGradeData.defaultBells)
    }
    if (dao.countLessons() == 0) {
      dao.insertLessons(DefaultEighthGradeData.defaultLessons)
    }
  }

  suspend fun getLessonsSync(): List<LessonEntity> {
    ensureSeeded()
    return dao.getAllLessonsSync()
  }

  suspend fun getBellSlotsSync(): List<BellSlotEntity> {
    ensureSeeded()
    return dao.getBellSlotsSync()
  }

  suspend fun getWidgetStyleSync(): WidgetStyleConfig = styleRepository.getStyleSync()

  suspend fun saveWidgetStyle(config: WidgetStyleConfig) = styleRepository.saveStyle(config)

  suspend fun upsertLesson(lesson: LessonEntity) {
    dao.insertLesson(lesson)
  }

  suspend fun deleteLesson(id: Long) {
    dao.deleteLessonById(id)
  }

  suspend fun upsertBellSlot(slot: BellSlotEntity) {
    dao.insertBellSlot(slot)
  }

  suspend fun applyShiftPreset(secondShift: Boolean) {
    val bells =
      if (secondShift) DefaultEighthGradeData.secondShiftBells
      else DefaultEighthGradeData.defaultBells
    dao.insertBellSlots(bells)
  }

  suspend fun resetToDefault8thGrade() {
    dao.deleteAllLessons()
    dao.insertBellSlots(DefaultEighthGradeData.defaultBells)
    dao.insertLessons(DefaultEighthGradeData.defaultLessons)
  }

  suspend fun applyImportedSchedule(
    lessons: List<LessonEntity>,
    bells: List<BellSlotEntity>,
    replaceExistingDays: Boolean,
    sourceLabel: String,
  ) {
    if (bells.isNotEmpty()) {
      dao.insertBellSlots(bells)
    }
    if (lessons.isNotEmpty()) {
      if (replaceExistingDays) {
        val days = lessons.map { it.dayOfWeek }.distinct()
        days.forEach { day -> dao.deleteLessonsForDay(day) }
      }
      dao.insertLessons(lessons)
    }
    styleRepository.saveImportNote(sourceLabel)
  }

  suspend fun applySharedBundle(
    style: WidgetStyleConfig?,
    bells: List<BellSlotEntity>?,
    lessons: List<LessonEntity>?,
  ) {
    if (style != null) {
      styleRepository.saveStyle(style)
    }
    if (!bells.isNullOrEmpty()) {
      dao.deleteAllBellSlots()
      dao.insertBellSlots(bells)
    }
    if (!lessons.isNullOrEmpty()) {
      dao.deleteAllLessons()
      dao.insertLessons(lessons)
    }
  }

  companion object {
    @Volatile private var INSTANCE: ScheduleRepository? = null

    fun getInstance(context: Context): ScheduleRepository {
      return INSTANCE
        ?: synchronized(this) {
          val appCtx = context.applicationContext
          INSTANCE
            ?: ScheduleRepository(
                dao = SchoolDatabase.getInstance(appCtx).scheduleDao(),
                styleRepository = WidgetStyleRepository(appCtx),
              )
              .also { INSTANCE = it }
        }
    }
  }
}

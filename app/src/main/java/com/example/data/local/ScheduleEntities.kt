package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lessons")
data class LessonEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dayOfWeek: Int, // 1 = Пн .. 7 = Вс
  val lessonNumber: Int, // 1..8
  val subject: String,
  val room: String = "",
  val teacher: String = "",
)

@Entity(tableName = "bell_slots")
data class BellSlotEntity(
  @PrimaryKey val lessonNumber: Int,
  val startHour: Int,
  val startMinute: Int,
  val endHour: Int,
  val endMinute: Int,
  val startSecond: Int = 0,
  val endSecond: Int = 0,
) {
  fun formattedStart(): String =
    if (startSecond != 0) "%02d:%02d:%02d".format(startHour, startMinute, startSecond)
    else "%02d:%02d".format(startHour, startMinute)

  fun formattedEnd(): String =
    if (endSecond != 0) "%02d:%02d:%02d".format(endHour, endMinute, endSecond)
    else "%02d:%02d".format(endHour, endMinute)

  fun formattedRange(): String = "${formattedStart()}–${formattedEnd()}"
}

@Dao
interface ScheduleDao {
  @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, lessonNumber ASC")
  fun observeAllLessons(): Flow<List<LessonEntity>>

  @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, lessonNumber ASC")
  suspend fun getAllLessonsSync(): List<LessonEntity>

  @Query("SELECT * FROM lessons WHERE dayOfWeek = :day ORDER BY lessonNumber ASC")
  suspend fun getLessonsForDaySync(day: Int): List<LessonEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLesson(lesson: LessonEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLessons(lessons: List<LessonEntity>)

  @Query("DELETE FROM lessons WHERE id = :id")
  suspend fun deleteLessonById(id: Long)

  @Query("DELETE FROM lessons WHERE dayOfWeek = :day")
  suspend fun deleteLessonsForDay(day: Int)

  @Query("DELETE FROM lessons")
  suspend fun deleteAllLessons()

  @Query("SELECT COUNT(*) FROM lessons")
  suspend fun countLessons(): Int

  @Query("SELECT * FROM bell_slots ORDER BY lessonNumber ASC")
  fun observeBellSlots(): Flow<List<BellSlotEntity>>

  @Query("SELECT * FROM bell_slots ORDER BY lessonNumber ASC")
  suspend fun getBellSlotsSync(): List<BellSlotEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBellSlot(slot: BellSlotEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBellSlots(slots: List<BellSlotEntity>)

  @Query("DELETE FROM bell_slots")
  suspend fun deleteAllBellSlots()

  @Query("SELECT COUNT(*) FROM bell_slots")
  suspend fun countBellSlots(): Int
}

package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [LessonEntity::class, BellSlotEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class SchoolDatabase : RoomDatabase() {
  abstract fun scheduleDao(): ScheduleDao

  companion object {
    @Volatile private var INSTANCE: SchoolDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE bell_slots ADD COLUMN startSecond INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE bell_slots ADD COLUMN endSecond INTEGER NOT NULL DEFAULT 0")
        }
      }

    fun getInstance(context: Context): SchoolDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SchoolDatabase::class.java,
                "school_widget_db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}

object DefaultEighthGradeData {
  val defaultBells: List<BellSlotEntity> =
    listOf(
      BellSlotEntity(lessonNumber = 1, startHour = 8, startMinute = 30, endHour = 9, endMinute = 15),
      BellSlotEntity(lessonNumber = 2, startHour = 9, startMinute = 25, endHour = 10, endMinute = 10),
      BellSlotEntity(lessonNumber = 3, startHour = 10, startMinute = 30, endHour = 11, endMinute = 15),
      BellSlotEntity(lessonNumber = 4, startHour = 11, startMinute = 35, endHour = 12, endMinute = 20),
      BellSlotEntity(lessonNumber = 5, startHour = 12, startMinute = 35, endHour = 13, endMinute = 20),
      BellSlotEntity(lessonNumber = 6, startHour = 13, startMinute = 30, endHour = 14, endMinute = 15),
      BellSlotEntity(lessonNumber = 7, startHour = 14, startMinute = 25, endHour = 15, endMinute = 10),
      BellSlotEntity(lessonNumber = 8, startHour = 15, startMinute = 20, endHour = 16, endMinute = 5),
    )

  val secondShiftBells: List<BellSlotEntity> =
    listOf(
      BellSlotEntity(lessonNumber = 1, startHour = 13, startMinute = 30, endHour = 14, endMinute = 15),
      BellSlotEntity(lessonNumber = 2, startHour = 14, startMinute = 25, endHour = 15, endMinute = 10),
      BellSlotEntity(lessonNumber = 3, startHour = 15, startMinute = 25, endHour = 16, endMinute = 10),
      BellSlotEntity(lessonNumber = 4, startHour = 16, startMinute = 25, endHour = 17, endMinute = 10),
      BellSlotEntity(lessonNumber = 5, startHour = 17, startMinute = 20, endHour = 18, endMinute = 5),
      BellSlotEntity(lessonNumber = 6, startHour = 18, startMinute = 15, endHour = 19, endMinute = 0),
      BellSlotEntity(lessonNumber = 7, startHour = 19, startMinute = 10, endHour = 19, endMinute = 55),
    )

  // Стандартная учебная неделя 8 класса (ФГОС)
  val defaultLessons: List<LessonEntity> =
    listOf(
      // Понедельник (1)
      LessonEntity(dayOfWeek = 1, lessonNumber = 1, subject = "Разговоры о важном", room = "304", teacher = "Кл. рук."),
      LessonEntity(dayOfWeek = 1, lessonNumber = 2, subject = "Алгебра", room = "304", teacher = "Смирнова О.В."),
      LessonEntity(dayOfWeek = 1, lessonNumber = 3, subject = "Русский язык", room = "215", teacher = "Волкова И.Н."),
      LessonEntity(dayOfWeek = 1, lessonNumber = 4, subject = "Физика", room = "402", teacher = "Козлов А.П."),
      LessonEntity(dayOfWeek = 1, lessonNumber = 5, subject = "История", room = "208", teacher = "Морозов Д.С."),
      LessonEntity(dayOfWeek = 1, lessonNumber = 6, subject = "Английский язык", room = "112", teacher = "Петрова Е.А."),
      // Вторник (2)
      LessonEntity(dayOfWeek = 2, lessonNumber = 1, subject = "Геометрия", room = "304", teacher = "Смирнова О.В."),
      LessonEntity(dayOfWeek = 2, lessonNumber = 2, subject = "Химия", room = "410", teacher = "Белова Н.К."),
      LessonEntity(dayOfWeek = 2, lessonNumber = 3, subject = "Литература", room = "215", teacher = "Волкова И.Н."),
      LessonEntity(dayOfWeek = 2, lessonNumber = 4, subject = "Биология", room = "318", teacher = "Зайцева М.И."),
      LessonEntity(dayOfWeek = 2, lessonNumber = 5, subject = "Информатика", room = "205", teacher = "Орлов Р.В."),
      LessonEntity(dayOfWeek = 2, lessonNumber = 6, subject = "Физкультура", room = "Спортзал", teacher = "Титов С.Г."),
      // Среда (3)
      LessonEntity(dayOfWeek = 3, lessonNumber = 1, subject = "Алгебра", room = "304", teacher = "Смирнова О.В."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 2, subject = "Русский язык", room = "215", teacher = "Волкова И.Н."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 3, subject = "Физика", room = "402", teacher = "Козлов А.П."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 4, subject = "География", room = "311", teacher = "Соколова Т.Ю."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 5, subject = "Обществознание", room = "208", teacher = "Морозов Д.С."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 6, subject = "Английский язык", room = "112", teacher = "Петрова Е.А."),
      LessonEntity(dayOfWeek = 3, lessonNumber = 7, subject = "ОБЗР", room = "105", teacher = "Громов В.А."),
      // Четверг (4)
      LessonEntity(dayOfWeek = 4, lessonNumber = 1, subject = "Вероятность и статистика", room = "304", teacher = "Смирнова О.В."),
      LessonEntity(dayOfWeek = 4, lessonNumber = 2, subject = "Химия", room = "410", teacher = "Белова Н.К."),
      LessonEntity(dayOfWeek = 4, lessonNumber = 3, subject = "История", room = "208", teacher = "Морозов Д.С."),
      LessonEntity(dayOfWeek = 4, lessonNumber = 4, subject = "Литература", room = "215", teacher = "Волкова И.Н."),
      LessonEntity(dayOfWeek = 4, lessonNumber = 5, subject = "Английский язык", room = "112", teacher = "Петрова Е.А."),
      LessonEntity(dayOfWeek = 4, lessonNumber = 6, subject = "Труд (технология)", room = "103", teacher = "Егоров И.Л."),
      // Пятница (5)
      LessonEntity(dayOfWeek = 5, lessonNumber = 1, subject = "Геометрия", room = "304", teacher = "Смирнова О.В."),
      LessonEntity(dayOfWeek = 5, lessonNumber = 2, subject = "Русский язык", room = "215", teacher = "Волкова И.Н."),
      LessonEntity(dayOfWeek = 5, lessonNumber = 3, subject = "Биология", room = "318", teacher = "Зайцева М.И."),
      LessonEntity(dayOfWeek = 5, lessonNumber = 4, subject = "География", room = "311", teacher = "Соколова Т.Ю."),
      LessonEntity(dayOfWeek = 5, lessonNumber = 5, subject = "Информатика", room = "205", teacher = "Орлов Р.В."),
      LessonEntity(dayOfWeek = 5, lessonNumber = 6, subject = "Физкультура", room = "Спортзал", teacher = "Титов С.Г."),
    )
}

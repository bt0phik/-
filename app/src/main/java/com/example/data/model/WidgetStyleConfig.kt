package com.example.data.model

enum class CornerStyle(val displayName: String, val defaultRadiusDp: Float) {
  SHARP("Острые", 4f),
  SOFT("Мягкие", 14f),
  ROUNDED("Скруглённые", 24f),
  PILL("Капсула", 34f),
  CUT("Скошенные", 18f),
}

enum class BorderStyle(val displayName: String) {
  SOLID("Сплошная"),
  DASHED("Пунктир"),
  DOUBLE("Двойная"),
  GLOW("Свечение"),
}

enum class CountdownFocus(val displayName: String, val subtitle: String) {
  AUTO("Умный режим", "Урок -> конец урока, перемена -> конец перемены"),
  BREAK_PRIORITY("Фокус на перемене", "Всегда выделяет перерыв и время до звонка"),
}

enum class WidgetBlockType(val title: String, val subtitle: String) {
  HEADER("Шапка и статус", "8 класс • День недели и кнопка обновления"),
  SUBJECT("Предмет и кабинет", "Название текущего урока и номер кабинета"),
  TIMER("Таймер отсчёта", "Обратный отсчёт до конца перемены или урока"),
  PROGRESS("Полоса прогресса", "Визуальный прогресс урока или перемены"),
  NEXT_LESSON("Следующий урок", "Что будет дальше и длительность перемены"),
  UPCOMING_LIST("Список уроков", "Ближайшие уроки при увеличении виджета"),
}

enum class BlockAlignment(val displayName: String) {
  START("Слева"),
  CENTER("По центру"),
  END("Справа"),
}

val DefaultBlockOrder: List<WidgetBlockType> =
  listOf(
    WidgetBlockType.HEADER,
    WidgetBlockType.SUBJECT,
    WidgetBlockType.TIMER,
    WidgetBlockType.PROGRESS,
    WidgetBlockType.NEXT_LESSON,
    WidgetBlockType.UPCOMING_LIST,
  )

data class WidgetStyleConfig(
  val presetId: String = "obsidian",
  val backgroundColor: Long = 0xFF131826L,
  val secondaryColor: Long = 0xFF1E293BL,
  val useGradient: Boolean = true,
  val gradientAngleDeg: Int = 135,
  val opacity: Float = 0.96f,
  val accentColor: Long = 0xFF10B981L,
  val breakAccentColor: Long = 0xFFF59E0BL,
  val textColor: Long = 0xFFF8FAFCL,
  val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
  val cornerRadiusDp: Float = 24f,
  val borderWidthDp: Float = 2f,
  val borderColor: Long = 0xFF334155L,
  val borderStyle: BorderStyle = BorderStyle.SOLID,
  val contentPaddingDp: Float = 14f,
  val showProgressBar: Boolean = true,
  val showNextLesson: Boolean = true,
  val showRoomNumber: Boolean = true,
  val showUpcomingList: Boolean = true,
  val countdownFocus: CountdownFocus = CountdownFocus.AUTO,
  val gradeLabel: String = "8 класс",
  val blockOrder: List<WidgetBlockType> = DefaultBlockOrder,
  val hiddenBlocks: Set<WidgetBlockType> = emptySet(),
  val contentAlignment: BlockAlignment = BlockAlignment.START,
  val textScale: Float = 1.0f,
  val blockSpacingDp: Float = 6f,
) {
  fun isBlockVisible(block: WidgetBlockType): Boolean {
    if (block in hiddenBlocks) return false
    return when (block) {
      WidgetBlockType.PROGRESS -> showProgressBar
      WidgetBlockType.NEXT_LESSON -> showNextLesson
      WidgetBlockType.UPCOMING_LIST -> showUpcomingList
      else -> true
    }
  }
}

data class WidgetPreset(
  val id: String,
  val title: String,
  val config: WidgetStyleConfig,
)

object WidgetPresets {
  val all: List<WidgetPreset> =
    listOf(
      WidgetPreset(
        id = "obsidian",
        title = "Обсидиан",
        config =
          WidgetStyleConfig(
            presetId = "obsidian",
            backgroundColor = 0xFF131826L,
            secondaryColor = 0xFF1E293BL,
            useGradient = true,
            gradientAngleDeg = 135,
            opacity = 0.96f,
            accentColor = 0xFF10B981L,
            breakAccentColor = 0xFFF59E0BL,
            textColor = 0xFFF8FAFCL,
            cornerStyle = CornerStyle.ROUNDED,
            cornerRadiusDp = 24f,
            borderWidthDp = 1.5f,
            borderColor = 0xFF334155L,
            borderStyle = BorderStyle.SOLID,
          ),
      ),
      WidgetPreset(
        id = "aurora",
        title = "Аврора",
        config =
          WidgetStyleConfig(
            presetId = "aurora",
            backgroundColor = 0xFF0F172AL,
            secondaryColor = 0xFF1E1B4BL,
            useGradient = true,
            gradientAngleDeg = 45,
            opacity = 0.92f,
            accentColor = 0xFF38BDF8L,
            breakAccentColor = 0xFFF472B6L,
            textColor = 0xFFF8FAFCL,
            cornerStyle = CornerStyle.PILL,
            cornerRadiusDp = 30f,
            borderWidthDp = 2.5f,
            borderColor = 0xFF38BDF8L,
            borderStyle = BorderStyle.GLOW,
          ),
      ),
      WidgetPreset(
        id = "paper",
        title = "Тетрадь",
        config =
          WidgetStyleConfig(
            presetId = "paper",
            backgroundColor = 0xFFFDFBF7L,
            secondaryColor = 0xFFF1F5F9L,
            useGradient = false,
            gradientAngleDeg = 90,
            opacity = 1.0f,
            accentColor = 0xFF059669L,
            breakAccentColor = 0xFFD97706L,
            textColor = 0xFF0F172AL,
            cornerStyle = CornerStyle.SOFT,
            cornerRadiusDp = 14f,
            borderWidthDp = 2f,
            borderColor = 0xFFCBD5E1L,
            borderStyle = BorderStyle.DOUBLE,
          ),
      ),
      WidgetPreset(
        id = "cyber",
        title = "Кибер",
        config =
          WidgetStyleConfig(
            presetId = "cyber",
            backgroundColor = 0xFF09090BL,
            secondaryColor = 0xFF18181BL,
            useGradient = true,
            gradientAngleDeg = 0,
            opacity = 0.95f,
            accentColor = 0xFFA3E635L,
            breakAccentColor = 0xFFFB923CL,
            textColor = 0xFFFAFAFAL,
            cornerStyle = CornerStyle.CUT,
            cornerRadiusDp = 18f,
            borderWidthDp = 2.5f,
            borderColor = 0xFFA3E635L,
            borderStyle = BorderStyle.DASHED,
          ),
      ),
      WidgetPreset(
        id = "sunset",
        title = "Закат",
        config =
          WidgetStyleConfig(
            presetId = "sunset",
            backgroundColor = 0xFF4C1D95L,
            secondaryColor = 0xFFBE185DL,
            useGradient = true,
            gradientAngleDeg = 135,
            opacity = 0.94f,
            accentColor = 0xFFFDE047L,
            breakAccentColor = 0xFF67E8F9L,
            textColor = 0xFFFFFFFFL,
            cornerStyle = CornerStyle.ROUNDED,
            cornerRadiusDp = 26f,
            borderWidthDp = 2f,
            borderColor = 0xFFF9A8D4L,
            borderStyle = BorderStyle.SOLID,
          ),
      ),
      WidgetPreset(
        id = "glass",
        title = "Стекло",
        config =
          WidgetStyleConfig(
            presetId = "glass",
            backgroundColor = 0xFF1E293BL,
            secondaryColor = 0xFF0F172AL,
            useGradient = true,
            gradientAngleDeg = 135,
            opacity = 0.62f,
            accentColor = 0xFF34D399L,
            breakAccentColor = 0xFFFBBF24L,
            textColor = 0xFFFFFFFFL,
            cornerStyle = CornerStyle.ROUNDED,
            cornerRadiusDp = 24f,
            borderWidthDp = 1.5f,
            borderColor = 0x99FFFFFFL,
            borderStyle = BorderStyle.SOLID,
          ),
      ),
    )
}

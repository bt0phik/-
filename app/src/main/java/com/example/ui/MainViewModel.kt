package com.example.ui

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import com.example.data.model.WidgetPreset
import com.example.data.model.WidgetStyleConfig
import com.example.data.repository.ScheduleRepository
import com.example.domain.MoyaShkolaParser
import com.example.domain.ParsedScheduleResult
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import com.example.widget.ScheduleWidgetReceiver
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
  STUDIO,
  SCHEDULE,
  MOYA_SHKOLA,
}

enum class PreviewSizeMode(val label: String, val widthDp: Int, val heightDp: Int) {
  COMPACT("2×1 Компакт", 160, 82),
  MEDIUM("4×2 Стандарт", 310, 148),
  LARGE("4×4 Большой", 310, 240),
}

enum class PreviewTimeMode(val label: String) {
  LIVE("Сейчас"),
  DEMO_LESSON("Идёт урок"),
  DEMO_BREAK("Перемена"),
}

data class InstalledMoyaShkolaApps(
  val gosuslugiSchoolInstalled: Boolean = false,
  val dnevnikInstalled: Boolean = false,
) {
  val anyInstalled: Boolean
    get() = gosuslugiSchoolInstalled || dnevnikInstalled
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repo = ScheduleRepository.getInstance(application)

  private val _currentTab = MutableStateFlow(AppTab.STUDIO)
  val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())

  private val _previewSize = MutableStateFlow(PreviewSizeMode.MEDIUM)
  val previewSize: StateFlow<PreviewSizeMode> = _previewSize.asStateFlow()

  private val _previewTimeMode = MutableStateFlow(PreviewTimeMode.LIVE)
  val previewTimeMode: StateFlow<PreviewTimeMode> = _previewTimeMode.asStateFlow()

  private val _selectedDay =
    MutableStateFlow(
      ScheduleTimeCalculator.dayOfWeekFromCalendar(Calendar.getInstance()).coerceIn(1, 6)
    )
  val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

  private val _importText = MutableStateFlow("")
  val importText: StateFlow<String> = _importText.asStateFlow()

  private val _parsedPreview = MutableStateFlow<ParsedScheduleResult?>(null)
  val parsedPreview: StateFlow<ParsedScheduleResult?> = _parsedPreview.asStateFlow()

  private val _installedApps = MutableStateFlow(InstalledMoyaShkolaApps())
  val installedApps: StateFlow<InstalledMoyaShkolaApps> = _installedApps.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  val widgetStyle: StateFlow<WidgetStyleConfig> =
    repo.widgetStyle.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = WidgetStyleConfig(),
    )

  val allLessons: StateFlow<List<LessonEntity>> =
    repo.allLessons.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val bellSlots: StateFlow<List<BellSlotEntity>> =
    repo.bellSlots.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val lastImportInfo: StateFlow<String> =
    repo.lastImportInfo.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = "",
    )

  val liveScheduleStatus: StateFlow<ScheduleStatus> =
    combine(_nowMillis, allLessons, bellSlots) { now, lessons, bells ->
        ScheduleTimeCalculator.computeStatus(now, lessons, bells)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          ScheduleTimeCalculator.computeStatus(System.currentTimeMillis(), emptyList(), emptyList()),
      )

  val previewScheduleStatus: StateFlow<ScheduleStatus> =
    combine(_nowMillis, _previewTimeMode, allLessons, bellSlots) { now, mode, lessons, bells ->
        val effectiveMillis =
          when (mode) {
            PreviewTimeMode.LIVE -> now
            PreviewTimeMode.DEMO_LESSON -> buildMondayMillis(hour = 9, minute = 42, second = 18)
            PreviewTimeMode.DEMO_BREAK -> buildMondayMillis(hour = 10, minute = 17, second = 34)
          }
        ScheduleTimeCalculator.computeStatus(effectiveMillis, lessons, bells)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          ScheduleTimeCalculator.computeStatus(System.currentTimeMillis(), emptyList(), emptyList()),
      )

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      refreshInstalledApps()
    }
    viewModelScope.launch {
      while (true) {
        _nowMillis.value = System.currentTimeMillis()
        delay(1000L)
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _currentTab.value = tab
    if (tab == AppTab.MOYA_SHKOLA) {
      refreshInstalledApps()
    }
  }

  fun selectPreviewSize(size: PreviewSizeMode) {
    _previewSize.value = size
  }

  fun selectPreviewTimeMode(mode: PreviewTimeMode) {
    _previewTimeMode.value = mode
  }

  fun selectDay(day: Int) {
    _selectedDay.value = day.coerceIn(1, 6)
  }

  fun updateWidgetStyle(transform: (WidgetStyleConfig) -> WidgetStyleConfig) {
    val updated = transform(widgetStyle.value)
    viewModelScope.launch {
      repo.saveWidgetStyle(updated)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
    }
  }

  fun applyPreset(preset: WidgetPreset) {
    viewModelScope.launch {
      val current = widgetStyle.value
      val updated =
        preset.config.copy(
          showProgressBar = current.showProgressBar,
          showNextLesson = current.showNextLesson,
          showRoomNumber = current.showRoomNumber,
          showUpcomingList = current.showUpcomingList,
          countdownFocus = current.countdownFocus,
          gradeLabel = current.gradeLabel,
          contentPaddingDp = current.contentPaddingDp,
          blockOrder = current.blockOrder,
          hiddenBlocks = current.hiddenBlocks,
          contentAlignment = current.contentAlignment,
          textScale = current.textScale,
          blockSpacingDp = current.blockSpacingDp,
        )
      repo.saveWidgetStyle(updated)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
    }
  }

  fun saveLesson(lesson: LessonEntity) {
    viewModelScope.launch {
      repo.upsertLesson(lesson)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value = "Урок «${lesson.subject}» сохранён"
    }
  }

  fun deleteLesson(id: Long) {
    viewModelScope.launch {
      repo.deleteLesson(id)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value = "Урок удалён"
    }
  }

  fun saveBellSlot(slot: BellSlotEntity) {
    viewModelScope.launch {
      repo.upsertBellSlot(slot)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value = "Звонок ${slot.lessonNumber} урока обновлён"
    }
  }

  fun applyShiftPreset(secondShift: Boolean) {
    viewModelScope.launch {
      repo.applyShiftPreset(secondShift)
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value =
        if (secondShift) "Применено расписание 2-й смены"
        else "Применено расписание 1-й смены"
    }
  }

  fun resetDefault8thGrade() {
    viewModelScope.launch {
      repo.resetToDefault8thGrade()
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value = "Загружено стандартное расписание 8 класса"
    }
  }

  fun onImportTextChanged(text: String) {
    _importText.value = text
    _parsedPreview.value =
      if (text.isBlank()) null else MoyaShkolaParser.parse(text, _selectedDay.value)
  }

  fun receiveSharedScheduleText(text: String) {
    _currentTab.value = AppTab.MOYA_SHKOLA
    onImportTextChanged(text)
    _snackbarMessage.value = "Текст из Моей школы получен — проверьте и нажмите «Применить»"
  }

  fun applyParsedSchedule(replaceDays: Boolean) {
    val parsed = _parsedPreview.value ?: return
    if (parsed.lessons.isEmpty()) return
    viewModelScope.launch {
      repo.applyImportedSchedule(
        lessons = parsed.lessons,
        bells = parsed.bells,
        replaceExistingDays = replaceDays,
        sourceLabel = "Импорт: ${parsed.summary}",
      )
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _importText.value = ""
      _parsedPreview.value = null
      _currentTab.value = AppTab.SCHEDULE
      _snackbarMessage.value = "Расписание обновлено (${parsed.lessons.size} ур.)"
    }
  }

  fun applySharedBundle(
    bundle: com.example.domain.SharedConfigBundle,
    importStyle: Boolean,
    importLessons: Boolean,
    importBells: Boolean,
  ) {
    viewModelScope.launch {
      repo.applySharedBundle(
        style = if (importStyle) bundle.style else null,
        bells = if (importBells) bundle.bells else null,
        lessons = if (importLessons) bundle.lessons else null,
      )
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
      _snackbarMessage.value = "Настройки из кода успешно применены"
    }
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun refreshWidgetsNow() {
    viewModelScope.launch {
      ScheduleWidgetReceiver.requestUpdateAll(getApplication())
    }
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun refreshInstalledApps() {
    val pm = getApplication<Application>().packageManager
    _installedApps.value =
      InstalledMoyaShkolaApps(
        gosuslugiSchoolInstalled = isPackageInstalled(pm, PKG_GOSUSLUGI_SCHOOL),
        dnevnikInstalled = isPackageInstalled(pm, PKG_MOYA_SHKOLA_DNEVNIK),
      )
  }

  private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
      }
      true
    } catch (_: PackageManager.NameNotFoundException) {
      false
    }
  }

  private fun buildMondayMillis(hour: Int, minute: Int, second: Int): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, second)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  companion object {
    const val PKG_GOSUSLUGI_SCHOOL = "ru.gosuslugi.school"
    const val PKG_MOYA_SHKOLA_DNEVNIK = "ru.mes.dnevnik.fgis"
    const val MOYA_SHKOLA_WEB_URL = "https://myschool.edu.ru/"
  }
}

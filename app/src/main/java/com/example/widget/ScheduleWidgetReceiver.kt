package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.CountdownFocus
import com.example.data.model.WidgetStyleConfig
import com.example.data.repository.ScheduleRepository
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScheduleWidgetReceiver : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        updateWidgets(context, appWidgetManager, appWidgetIds)
      } finally {
        pendingResult.finish()
      }
    }
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
      } finally {
        pendingResult.finish()
      }
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (
      intent.action == ACTION_WIDGET_REFRESH ||
        intent.action == Intent.ACTION_TIME_CHANGED ||
        intent.action == Intent.ACTION_TIMEZONE_CHANGED
    ) {
      val pendingResult = goAsync()
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
          val manager = AppWidgetManager.getInstance(context)
          val ids =
            manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetReceiver::class.java))
          if (ids.isNotEmpty()) {
            updateWidgets(context, manager, ids)
          }
        } finally {
          pendingResult.finish()
        }
      }
    }
  }

  companion object {
    const val ACTION_WIDGET_REFRESH = "com.example.ACTION_WIDGET_REFRESH"

    suspend fun requestUpdateAll(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetReceiver::class.java))
      if (ids.isNotEmpty()) {
        updateWidgets(context, manager, ids)
      }
    }

    private suspend fun updateWidgets(
      context: Context,
      manager: AppWidgetManager,
      appWidgetIds: IntArray,
    ) {
      val repo = ScheduleRepository.getInstance(context)
      val lessons = repo.getLessonsSync()
      val bells = repo.getBellSlotsSync()
      val style = repo.getWidgetStyleSync()
      val nowMillis = System.currentTimeMillis()
      val status = ScheduleTimeCalculator.computeStatus(nowMillis, lessons, bells)

      val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
      val todayDow = ScheduleTimeCalculator.dayOfWeekFromCalendar(cal)

      for (widgetId in appWidgetIds) {
        val options = manager.getAppWidgetOptions(widgetId)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130)
        val views =
          buildRemoteViews(
            context = context,
            style = style,
            status = status,
            todayDow = todayDow,
            widthDp = widthDp,
            heightDp = heightDp,
          )
        manager.updateAppWidget(widgetId, views)
      }

      scheduleNextTransitionAlarm(context, status.nextUpdateEpochMillis)
    }

    private fun buildRemoteViews(
      context: Context,
      style: WidgetStyleConfig,
      status: ScheduleStatus,
      todayDow: Int,
      widthDp: Int,
      heightDp: Int,
    ): RemoteViews {
      val isCompact = heightDp < 96 || widthDp < 165
      val isLarge = !isCompact && heightDp >= 195 && style.showUpcomingList

      val layoutId =
        when {
          isCompact -> R.layout.widget_schedule_compact
          isLarge -> R.layout.widget_schedule_large
          else -> R.layout.widget_schedule_medium
        }

      val views = RemoteViews(context.packageName, layoutId)

      // Custom rendered card background (shape, corner radius, gradient, opacity, border)
      val bgBitmap = WidgetCardBitmapRenderer.renderCardBitmap(context, style, widthDp, heightDp)
      views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

      // Padding customization
      val padPx =
        (style.contentPaddingDp.coerceIn(6f, 24f) *
            context.resources.displayMetrics.density)
          .toInt()
      views.setViewPadding(R.id.widget_content_root, padPx, padPx, padPx, padPx)

      // Click intents
      val openAppIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val openAppPi =
        PendingIntent.getActivity(
          context,
          0,
          openAppIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_content_root, openAppPi)

      if (!isCompact) {
        val refreshIntent =
          Intent(context, ScheduleWidgetReceiver::class.java).apply {
            action = ACTION_WIDGET_REFRESH
          }
        val refreshPi =
          PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)
      }

      // Colors
      val primaryText = style.textColor.toInt()
      val mutedText = WidgetCardBitmapRenderer.applyAlpha(primaryText, 185)
      val lessonAccent = style.accentColor.toInt()
      val breakAccent = style.breakAccentColor.toInt()

      views.setTextColor(R.id.widget_subject_title, primaryText)
      views.setTextColor(R.id.widget_subtitle, mutedText)

      if (!isCompact) {
        val dayName =
          if (isLarge) ScheduleTimeCalculator.dayNameFull(todayDow)
          else ScheduleTimeCalculator.dayNameShort(todayDow)
        views.setTextViewText(R.id.widget_grade_day, "${style.gradeLabel} • $dayName")
        views.setTextColor(R.id.widget_grade_day, mutedText)
        views.setTextColor(R.id.widget_countdown_label, mutedText)
        views.setTextColor(R.id.widget_next_lesson, mutedText)
        views.setInt(R.id.widget_refresh_btn, "setColorFilter", mutedText)
      }

      when (status) {
        is ScheduleStatus.InLesson -> {
          val lesson = status.current.lesson
          val roomPart =
            if (style.showRoomNumber && lesson.room.isNotBlank()) " • каб. ${lesson.room}" else ""
          val breakHint =
            status.nextBreakMinutes?.let { " • перемена $it мин" } ?: ""

          views.setTextViewText(
            R.id.widget_status_badge,
            if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY && status.nextBreakMinutes != null) {
              "ДО ПЕРЕМЕНЫ (${status.nextBreakMinutes} м)"
            } else {
              "УРОК ${lesson.lessonNumber}"
            },
          )
          views.setTextColor(R.id.widget_status_badge, lessonAccent)
          views.setTextColor(R.id.widget_chronometer, lessonAccent)

          views.setTextViewText(R.id.widget_subject_title, lesson.subject)
          views.setTextViewText(
            R.id.widget_subtitle,
            if (isCompact) {
              val nextTitle = status.next?.lesson?.subject ?: "Конец дня"
              "${lesson.room.ifBlank { "—" }} • Далее: $nextTitle"
            } else {
              "${status.current.bell.formattedRange()}$roomPart"
            },
          )

          views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
          views.setChronometer(
            R.id.widget_chronometer,
            SystemClock.elapsedRealtime() + status.remainingMillis,
            "%s",
            true,
          )
          views.setChronometerCountDown(R.id.widget_chronometer, true)

          if (!isCompact) {
            views.setTextViewText(
              R.id.widget_countdown_label,
              if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY) "до перемены"
              else "до звонка",
            )
            val nextText =
              status.next?.let {
                val r =
                  if (style.showRoomNumber && it.lesson.room.isNotBlank()) " • каб. ${it.lesson.room}"
                  else ""
                "Далее: ${it.lesson.subject}$r$breakHint"
              } ?: "Последний урок на сегодня"
            views.setViewVisibility(
              R.id.widget_next_lesson,
              if (style.showNextLesson) View.VISIBLE else View.GONE,
            )
            views.setTextViewText(R.id.widget_next_lesson, nextText)

            if (style.showProgressBar) {
              views.setViewVisibility(R.id.widget_progress_image, View.VISIBLE)
              val track = WidgetCardBitmapRenderer.applyAlpha(primaryText, 42)
              val progBitmap =
                WidgetCardBitmapRenderer.renderProgressBitmap(status.progress, track, lessonAccent)
              views.setImageViewBitmap(R.id.widget_progress_image, progBitmap)
            } else {
              views.setViewVisibility(R.id.widget_progress_image, View.GONE)
            }
          }
        }

        is ScheduleStatus.InBreak -> {
          val nextLesson = status.next.lesson
          val roomPart =
            if (style.showRoomNumber && nextLesson.room.isNotBlank()) " • каб. ${nextLesson.room}"
            else ""

          views.setTextViewText(
            R.id.widget_status_badge,
            "ПЕРЕМЕНА • ${status.breakMinutes} мин",
          )
          views.setTextColor(R.id.widget_status_badge, breakAccent)
          views.setTextColor(R.id.widget_chronometer, breakAccent)

          views.setTextViewText(
            R.id.widget_subject_title,
            if (isCompact) "Перемена -> ${nextLesson.subject}" else "Перемена",
          )
          views.setTextViewText(
            R.id.widget_subtitle,
            "Далее (${nextLesson.lessonNumber}): ${nextLesson.subject}$roomPart",
          )

          views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
          views.setChronometer(
            R.id.widget_chronometer,
            SystemClock.elapsedRealtime() + status.remainingMillis,
            "%s",
            true,
          )
          views.setChronometerCountDown(R.id.widget_chronometer, true)

          if (!isCompact) {
            views.setTextViewText(R.id.widget_countdown_label, "конец перемены через")
            views.setViewVisibility(
              R.id.widget_next_lesson,
              if (style.showNextLesson) View.VISIBLE else View.GONE,
            )
            views.setTextViewText(
              R.id.widget_next_lesson,
              "Начало ${status.next.bell.formattedRange().substringBefore("–")} • ${nextLesson.subject}$roomPart",
            )
            if (style.showProgressBar) {
              views.setViewVisibility(R.id.widget_progress_image, View.VISIBLE)
              val track = WidgetCardBitmapRenderer.applyAlpha(primaryText, 42)
              val progBitmap =
                WidgetCardBitmapRenderer.renderProgressBitmap(status.progress, track, breakAccent)
              views.setImageViewBitmap(R.id.widget_progress_image, progBitmap)
            } else {
              views.setViewVisibility(R.id.widget_progress_image, View.GONE)
            }
          }
        }

        is ScheduleStatus.BeforeSchool -> {
          val first = status.first.lesson
          val roomPart =
            if (style.showRoomNumber && first.room.isNotBlank()) " • каб. ${first.room}" else ""
          views.setTextViewText(R.id.widget_status_badge, "ДО НАЧАЛА УРОКОВ")
          views.setTextColor(R.id.widget_status_badge, lessonAccent)
          views.setTextColor(R.id.widget_chronometer, lessonAccent)
          views.setTextViewText(R.id.widget_subject_title, first.subject)
          views.setTextViewText(
            R.id.widget_subtitle,
            "1 урок в ${"%02d:%02d".format(status.first.bell.startHour, status.first.bell.startMinute)}$roomPart",
          )
          views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
          views.setChronometer(
            R.id.widget_chronometer,
            SystemClock.elapsedRealtime() + status.remainingMillis,
            "%s",
            true,
          )
          views.setChronometerCountDown(R.id.widget_chronometer, true)

          if (!isCompact) {
            views.setTextViewText(R.id.widget_countdown_label, "до 1-го звонка")
            views.setViewVisibility(R.id.widget_progress_image, View.GONE)
            views.setViewVisibility(
              R.id.widget_next_lesson,
              if (style.showNextLesson) View.VISIBLE else View.GONE,
            )
            views.setTextViewText(
              R.id.widget_next_lesson,
              "Всего сегодня уроков: ${status.todaySchedule.size}",
            )
          }
        }

        is ScheduleStatus.AfterSchool -> {
          views.setTextViewText(
            R.id.widget_status_badge,
            if (status.isDayOff) "ВЫХОДНОЙ" else "УРОКИ ЗАКОНЧИЛИСЬ",
          )
          views.setTextColor(R.id.widget_status_badge, lessonAccent)
          views.setViewVisibility(R.id.widget_chronometer, View.GONE)

          val nextSubj = status.nextDayFirstLesson?.subject ?: "Нет уроков"
          val nextTime =
            status.nextDayFirstBell?.let { "%02d:%02d".format(it.startHour, it.startMinute) }
              ?: ""
          views.setTextViewText(
            R.id.widget_subject_title,
            if (status.isDayOff) "Отдых!" else "Свободен на сегодня",
          )
          views.setTextViewText(
            R.id.widget_subtitle,
            "${status.nextDayLabel}: $nextSubj ${if (nextTime.isNotBlank()) "в $nextTime" else ""}".trim(),
          )

          if (!isCompact) {
            views.setTextViewText(R.id.widget_countdown_label, "")
            views.setViewVisibility(R.id.widget_progress_image, View.GONE)
            views.setViewVisibility(R.id.widget_next_lesson, View.GONE)
          }
        }
      }

      if (isLarge) {
        val upcomingIds =
          listOf(
            R.id.widget_upcoming_1,
            R.id.widget_upcoming_2,
            R.id.widget_upcoming_3,
            R.id.widget_upcoming_4,
          )
        val upcomingList =
          when (status) {
            is ScheduleStatus.InLesson ->
              status.todaySchedule.filter { it.lesson.lessonNumber > status.current.lesson.lessonNumber }
            is ScheduleStatus.InBreak ->
              status.todaySchedule.filter { it.lesson.lessonNumber >= status.next.lesson.lessonNumber }
            is ScheduleStatus.BeforeSchool -> status.todaySchedule
            is ScheduleStatus.AfterSchool -> emptyList()
          }

        upcomingIds.forEachIndexed { idx, viewId ->
          val item = upcomingList.getOrNull(idx)
          if (item != null) {
            val roomStr =
              if (style.showRoomNumber && item.lesson.room.isNotBlank()) " • ${item.lesson.room}"
              else ""
            val startStr = "%02d:%02d".format(item.bell.startHour, item.bell.startMinute)
            views.setViewVisibility(viewId, View.VISIBLE)
            views.setTextColor(viewId, mutedText)
            views.setTextViewText(
              viewId,
              "${item.lesson.lessonNumber}. $startStr  ${item.lesson.subject}$roomStr",
            )
          } else {
            views.setViewVisibility(viewId, View.GONE)
          }
        }
      }

      return views
    }

    private fun scheduleNextTransitionAlarm(context: Context, nextEpochMillis: Long?) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val intent =
        Intent(context, ScheduleWidgetReceiver::class.java).apply {
          action = ACTION_WIDGET_REFRESH
        }
      val pi =
        PendingIntent.getBroadcast(
          context,
          101,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      alarmManager.cancel(pi)
      if (nextEpochMillis != null && nextEpochMillis > System.currentTimeMillis()) {
        val triggerAt = nextEpochMillis + 600L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
          alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
      }
    }
  }
}

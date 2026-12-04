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
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.BlockAlignment
import com.example.data.model.CountdownFocus
import com.example.data.model.WidgetBlockType
import com.example.data.model.WidgetStyleConfig
import com.example.data.repository.ScheduleRepository
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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
        intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
        intent.action == Intent.ACTION_USER_PRESENT ||
        intent.action == Intent.ACTION_BOOT_COMPLETED ||
        intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
        intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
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
      var nowMillis = System.currentTimeMillis()
      var status = ScheduleTimeCalculator.computeStatus(nowMillis, lessons, bells)

      // Absorb minor early-alarm jitter (< 350ms before transition) so we switch cleanly right at 00:00
      val almostAtBoundaryMs =
        when (val s = status) {
          is ScheduleStatus.InLesson -> s.remainingMillis
          is ScheduleStatus.InBreak -> s.remainingMillis
          is ScheduleStatus.BeforeSchool -> s.remainingMillis
          is ScheduleStatus.AfterSchool -> null
        }
      if (almostAtBoundaryMs != null && almostAtBoundaryMs in 1L..350L) {
        delay(almostAtBoundaryMs + 25L)
        nowMillis = System.currentTimeMillis()
        status = ScheduleTimeCalculator.computeStatus(nowMillis, lessons, bells)
      }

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

    private data class ResolvedDisplay(
      val badgeText: String,
      val accentColor: Int,
      val subjectTitle: String,
      val subjectSubtitle: String,
      val countdownLabel: String,
      val remainingMillis: Long?,
      val progress: Float?,
      val nextLine: String?,
    )

    private fun buildRemoteViews(
      context: Context,
      style: WidgetStyleConfig,
      status: ScheduleStatus,
      todayDow: Int,
      widthDp: Int,
      heightDp: Int,
    ): RemoteViews {
      val isCompact = heightDp < 96 || widthDp < 165
      val isLarge = !isCompact && heightDp >= 195

      val views = RemoteViews(context.packageName, R.layout.widget_schedule_dynamic)

      // Custom rendered card background (shape, corner radius, gradient, opacity, RGB border)
      val bgBitmap = WidgetCardBitmapRenderer.renderCardBitmap(context, style, widthDp, heightDp)
      views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

      // Container padding
      val density = context.resources.displayMetrics.density
      val padPx = (style.contentPaddingDp.coerceIn(6f, 24f) * density).toInt()
      views.setViewPadding(R.id.widget_blocks_container, padPx, padPx, padPx, padPx)

      // Tap widget to open studio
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
      views.setOnClickPendingIntent(R.id.widget_blocks_container, openAppPi)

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

      val primaryText = style.textColor.toInt()
      val mutedText = WidgetCardBitmapRenderer.applyAlpha(primaryText, 185)
      val lessonAccent = style.accentColor.toInt()
      val breakAccent = style.breakAccentColor.toInt()
      val resolved = resolveDisplay(status, style, lessonAccent, breakAccent)

      val scale = style.textScale.coerceIn(0.8f, 1.35f)
      val spacingHalfPx = ((style.blockSpacingDp.coerceIn(2f, 16f) / 2f) * density).toInt()
      val horizontalGravity =
        when (style.contentAlignment) {
          BlockAlignment.START -> Gravity.START
          BlockAlignment.CENTER -> Gravity.CENTER_HORIZONTAL
          BlockAlignment.END -> Gravity.END
        }

      views.removeAllViews(R.id.widget_blocks_container)

      val activeBlocks =
        style.blockOrder.filter { block ->
          if (!style.isBlockVisible(block)) return@filter false
          if (isCompact && (block == WidgetBlockType.UPCOMING_LIST || block == WidgetBlockType.PROGRESS)) {
            return@filter false
          }
          if (!isLarge && block == WidgetBlockType.UPCOMING_LIST) return@filter false
          true
        }

      activeBlocks.forEachIndexed { idx, block ->
        val topPad = if (idx == 0) 0 else spacingHalfPx
        val bottomPad = if (idx == activeBlocks.lastIndex) 0 else spacingHalfPx

        when (block) {
          WidgetBlockType.HEADER -> {
            val b = RemoteViews(context.packageName, R.layout.widget_block_header)
            val dayName =
              if (isLarge) ScheduleTimeCalculator.dayNameFull(todayDow)
              else ScheduleTimeCalculator.dayNameShort(todayDow)
            b.setTextViewText(R.id.block_grade_day, "${style.gradeLabel} • $dayName")
            b.setTextColor(R.id.block_grade_day, mutedText)
            b.setTextViewTextSize(R.id.block_grade_day, TypedValue.COMPLEX_UNIT_SP, 11f * scale)

            b.setTextViewText(R.id.block_status_badge, resolved.badgeText)
            b.setTextColor(R.id.block_status_badge, resolved.accentColor)
            b.setTextViewTextSize(R.id.block_status_badge, TypedValue.COMPLEX_UNIT_SP, 11f * scale)

            b.setInt(R.id.block_refresh_btn, "setColorFilter", mutedText)
            b.setOnClickPendingIntent(R.id.block_refresh_btn, refreshPi)
            b.setViewVisibility(
              R.id.block_refresh_btn,
              if (isCompact) View.GONE else View.VISIBLE,
            )
            b.setViewPadding(R.id.block_header_root, 0, topPad, 0, bottomPad)
            views.addView(R.id.widget_blocks_container, b)
          }

          WidgetBlockType.SUBJECT -> {
            val b = RemoteViews(context.packageName, R.layout.widget_block_subject)
            b.setInt(R.id.block_subject_root, "setGravity", horizontalGravity)
            b.setInt(R.id.block_subject_title, "setGravity", horizontalGravity)
            b.setInt(R.id.block_subject_subtitle, "setGravity", horizontalGravity)

            b.setTextViewText(R.id.block_subject_title, resolved.subjectTitle)
            b.setTextColor(R.id.block_subject_title, primaryText)
            b.setTextViewTextSize(
              R.id.block_subject_title,
              TypedValue.COMPLEX_UNIT_SP,
              (if (isCompact) 15f else 19f) * scale,
            )

            b.setTextViewText(R.id.block_subject_subtitle, resolved.subjectSubtitle)
            b.setTextColor(R.id.block_subject_subtitle, mutedText)
            b.setTextViewTextSize(
              R.id.block_subject_subtitle,
              TypedValue.COMPLEX_UNIT_SP,
              (if (isCompact) 11f else 12f) * scale,
            )
            b.setViewPadding(R.id.block_subject_root, 0, topPad, 0, bottomPad)
            views.addView(R.id.widget_blocks_container, b)
          }

          WidgetBlockType.TIMER -> {
            if (resolved.remainingMillis != null) {
              val b = RemoteViews(context.packageName, R.layout.widget_block_timer)
              b.setInt(
                R.id.block_timer_root,
                "setGravity",
                horizontalGravity or Gravity.CENTER_VERTICAL,
              )
              b.setTextViewText(R.id.block_countdown_label, resolved.countdownLabel)
              b.setTextColor(R.id.block_countdown_label, mutedText)
              b.setTextViewTextSize(
                R.id.block_countdown_label,
                TypedValue.COMPLEX_UNIT_SP,
                11f * scale,
              )

              b.setTextColor(R.id.block_chronometer, resolved.accentColor)
              b.setTextViewTextSize(
                R.id.block_chronometer,
                TypedValue.COMPLEX_UNIT_SP,
                (if (isCompact) 17f else 22f) * scale,
              )
              b.setChronometer(
                R.id.block_chronometer,
                SystemClock.elapsedRealtime() + resolved.remainingMillis,
                "%s",
                true,
              )
              b.setChronometerCountDown(R.id.block_chronometer, true)
              b.setViewPadding(R.id.block_timer_root, 0, topPad, 0, bottomPad)
              views.addView(R.id.widget_blocks_container, b)
            }
          }

          WidgetBlockType.PROGRESS -> {
            if (resolved.progress != null) {
              val b = RemoteViews(context.packageName, R.layout.widget_block_progress)
              val track = WidgetCardBitmapRenderer.applyAlpha(primaryText, 42)
              val progBitmap =
                WidgetCardBitmapRenderer.renderProgressBitmap(
                  resolved.progress,
                  track,
                  resolved.accentColor,
                )
              b.setImageViewBitmap(R.id.block_progress_image, progBitmap)
              b.setViewPadding(R.id.block_progress_root, 0, topPad, 0, bottomPad)
              views.addView(R.id.widget_blocks_container, b)
            }
          }

          WidgetBlockType.NEXT_LESSON -> {
            if (resolved.nextLine != null) {
              val b = RemoteViews(context.packageName, R.layout.widget_block_next)
              b.setInt(R.id.block_next_lesson, "setGravity", horizontalGravity)
              b.setTextViewText(R.id.block_next_lesson, resolved.nextLine)
              b.setTextColor(R.id.block_next_lesson, mutedText)
              b.setTextViewTextSize(R.id.block_next_lesson, TypedValue.COMPLEX_UNIT_SP, 11f * scale)
              b.setViewPadding(R.id.block_next_root, 0, topPad, 0, bottomPad)
              views.addView(R.id.widget_blocks_container, b)
            }
          }

          WidgetBlockType.UPCOMING_LIST -> {
            val upcomingList =
              when (status) {
                is ScheduleStatus.InLesson ->
                  status.todaySchedule.filter { it.lesson.lessonNumber > status.current.lesson.lessonNumber }
                is ScheduleStatus.InBreak ->
                  status.todaySchedule.filter { it.lesson.lessonNumber >= status.next.lesson.lessonNumber }
                is ScheduleStatus.BeforeSchool -> status.todaySchedule
                is ScheduleStatus.AfterSchool -> emptyList()
              }.take(4)

            if (upcomingList.isNotEmpty()) {
              val b = RemoteViews(context.packageName, R.layout.widget_block_upcoming)
              b.setInt(R.id.block_upcoming_root, "setGravity", horizontalGravity)
              val upcomingIds =
                listOf(
                  R.id.block_upcoming_1,
                  R.id.block_upcoming_2,
                  R.id.block_upcoming_3,
                  R.id.block_upcoming_4,
                )
              upcomingIds.forEachIndexed { uIdx, viewId ->
                val item = upcomingList.getOrNull(uIdx)
                if (item != null) {
                  val roomStr =
                    if (style.showRoomNumber && item.lesson.room.isNotBlank()) " • ${item.lesson.room}"
                    else ""
                  val startStr = item.bell.formattedStart()
                  b.setViewVisibility(viewId, View.VISIBLE)
                  b.setInt(viewId, "setGravity", horizontalGravity)
                  b.setTextColor(viewId, mutedText)
                  b.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, 11f * scale)
                  b.setTextViewText(
                    viewId,
                    "${item.lesson.lessonNumber}. $startStr  ${item.lesson.subject}$roomStr",
                  )
                } else {
                  b.setViewVisibility(viewId, View.GONE)
                }
              }
              b.setViewPadding(R.id.block_upcoming_root, 0, topPad, 0, bottomPad)
              views.addView(R.id.widget_blocks_container, b)
            }
          }
        }
      }

      return views
    }

    private fun resolveDisplay(
      status: ScheduleStatus,
      style: WidgetStyleConfig,
      lessonAccent: Int,
      breakAccent: Int,
    ): ResolvedDisplay =
      when (status) {
        is ScheduleStatus.InLesson -> {
          val lesson = status.current.lesson
          val roomPart =
            if (style.showRoomNumber && lesson.room.isNotBlank()) " • каб. ${lesson.room}" else ""
          val breakLabel =
            status.nextBreakDurationMillis?.let {
              ScheduleTimeCalculator.formatBreakDuration((it / 1000L).toInt())
            } ?: "${status.nextBreakMinutes ?: 0} мин"
          val breakHint = if (status.nextBreakDurationMillis != null) " • перемена $breakLabel" else ""
          val nextText =
            status.next?.let {
              val r =
                if (style.showRoomNumber && it.lesson.room.isNotBlank()) " • каб. ${it.lesson.room}"
                else ""
              "Далее: ${it.lesson.subject}$r$breakHint"
            } ?: "Последний урок на сегодня"

          ResolvedDisplay(
            badgeText =
              if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY && status.nextBreakMinutes != null)
                "ДО ПЕРЕМЕНЫ (${status.nextBreakMinutes} м)"
              else "УРОК ${lesson.lessonNumber}",
            accentColor = lessonAccent,
            subjectTitle = lesson.subject,
            subjectSubtitle = "${status.current.bell.formattedRange()}$roomPart",
            countdownLabel =
              if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY) "До перемены:"
              else "До звонка:",
            remainingMillis = status.remainingMillis,
            progress = status.progress,
            nextLine = nextText,
          )
        }

        is ScheduleStatus.InBreak -> {
          val nextLesson = status.next.lesson
          val roomPart =
            if (style.showRoomNumber && nextLesson.room.isNotBlank()) " • каб. ${nextLesson.room}"
            else ""
          val breakLabel =
            ScheduleTimeCalculator.formatBreakDuration((status.totalMillis / 1000L).toInt())
          ResolvedDisplay(
            badgeText = "ПЕРЕМЕНА • $breakLabel",
            accentColor = breakAccent,
            subjectTitle = "Перемена",
            subjectSubtitle = "Далее (${nextLesson.lessonNumber}): ${nextLesson.subject}$roomPart",
            countdownLabel = "Перемена закончится:",
            remainingMillis = status.remainingMillis,
            progress = status.progress,
            nextLine =
              "Начало ${status.next.bell.formattedStart()} • ${nextLesson.subject}$roomPart",
          )
        }

        is ScheduleStatus.BeforeSchool -> {
          val first = status.first.lesson
          val roomPart =
            if (style.showRoomNumber && first.room.isNotBlank()) " • каб. ${first.room}" else ""
          ResolvedDisplay(
            badgeText = "ДО НАЧАЛА УРОКОВ",
            accentColor = lessonAccent,
            subjectTitle = first.subject,
            subjectSubtitle =
              "1 урок в ${status.first.bell.formattedStart()}$roomPart",
            countdownLabel = "До 1-го звонка:",
            remainingMillis = status.remainingMillis,
            progress = null,
            nextLine = "Всего сегодня уроков: ${status.todaySchedule.size}",
          )
        }

        is ScheduleStatus.AfterSchool -> {
          val nextSubj = status.nextDayFirstLesson?.subject ?: "Нет уроков"
          val nextTime = status.nextDayFirstBell?.formattedStart() ?: ""
          ResolvedDisplay(
            badgeText = if (status.isDayOff) "ВЫХОДНОЙ" else "УРОКИ ЗАКОНЧИЛИСЬ",
            accentColor = lessonAccent,
            subjectTitle = if (status.isDayOff) "Отдых!" else "Свободен на сегодня",
            subjectSubtitle =
              "${status.nextDayLabel}: $nextSubj ${if (nextTime.isNotBlank()) "в $nextTime" else ""}".trim(),
            countdownLabel = "",
            remainingMillis = null,
            progress = null,
            nextLine = null,
          )
        }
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
      if (nextEpochMillis != null) {
        val now = System.currentTimeMillis()
        val triggerAt = maxOf(nextEpochMillis + 20L, now + 250L)
        val canExact =
          Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
          } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
          }
        } else {
          alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, 2_000L, pi)
        }
      }
    }
  }
}

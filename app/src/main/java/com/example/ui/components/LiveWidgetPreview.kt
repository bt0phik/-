package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.WidgetStyleConfig
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import com.example.ui.PreviewSizeMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ManropeFamily
import com.example.ui.theme.RubikFamily
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun LiveWidgetPreviewStage(
  style: WidgetStyleConfig,
  status: ScheduleStatus,
  sizeMode: PreviewSizeMode,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                Color(0xFF0F172A),
                Color(0xFF1E293B),
                Color(0xFF0F292E),
              )
          )
        )
        .padding(vertical = 20.dp, horizontal = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle decorative wallpaper dots so opacity/glass effects are visible
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = Color(0x2810B981),
        radius = size.minDimension * 0.42f,
        center = Offset(size.width * 0.18f, size.height * 0.25f),
      )
      drawCircle(
        color = Color(0x24F59E0B),
        radius = size.minDimension * 0.36f,
        center = Offset(size.width * 0.85f, size.height * 0.80f),
      )
    }

    val targetWidth =
      when (sizeMode) {
        PreviewSizeMode.COMPACT -> 196.dp
        PreviewSizeMode.MEDIUM -> 332.dp
        PreviewSizeMode.LARGE -> 332.dp
      }

    WidgetPreviewCard(
      style = style,
      status = status,
      sizeMode = sizeMode,
      modifier = Modifier.widthIn(max = targetWidth).fillMaxWidth().animateContentSize(),
    )
  }
}

@Composable
private fun WidgetPreviewCard(
  style: WidgetStyleConfig,
  status: ScheduleStatus,
  sizeMode: PreviewSizeMode,
  modifier: Modifier = Modifier,
) {
  val primaryText = Color(style.textColor)
  val mutedText = primaryText.copy(alpha = 0.72f)
  val lessonAccent = Color(style.accentColor)
  val breakAccent = Color(style.breakAccentColor)

  val isCompact = sizeMode == PreviewSizeMode.COMPACT
  val isLarge = sizeMode == PreviewSizeMode.LARGE && style.showUpcomingList

  val minHeight =
    when (sizeMode) {
      PreviewSizeMode.COMPACT -> 84.dp
      PreviewSizeMode.MEDIUM -> 142.dp
      PreviewSizeMode.LARGE -> 236.dp
    }

  Box(
    modifier =
      modifier.height(minHeight).padding(2.dp),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val borderPx = style.borderWidthDp.dp.toPx().coerceIn(0f, 18f)
      val glowPad = if (style.borderStyle == BorderStyle.GLOW && borderPx > 0f) borderPx * 1.3f else 0f
      val inset = (borderPx / 2f) + glowPad
      val rect = Rect(inset, inset, size.width - inset, size.height - inset)

      val radiusPx =
        when (style.cornerStyle) {
          CornerStyle.SHARP -> 4.dp.toPx()
          CornerStyle.SOFT -> style.cornerRadiusDp.coerceIn(6f, 20f).dp.toPx()
          CornerStyle.ROUNDED -> style.cornerRadiusDp.coerceIn(10f, 36f).dp.toPx()
          CornerStyle.PILL -> min(rect.width, rect.height) / 2f
          CornerStyle.CUT -> style.cornerRadiusDp.coerceIn(8f, 30f).dp.toPx()
        }.coerceAtMost(min(rect.width, rect.height) / 2f)

      val path = buildComposeCardPath(rect, radiusPx, style.cornerStyle)

      val bg1 = Color(style.backgroundColor).copy(alpha = style.opacity.coerceIn(0.25f, 1f))
      val bg2 = Color(style.secondaryColor).copy(alpha = style.opacity.coerceIn(0.25f, 1f))

      if (style.useGradient) {
        val rad = Math.toRadians(style.gradientAngleDeg.toDouble())
        val cx = rect.center.x
        val cy = rect.center.y
        val dx = (cos(rad) * rect.width / 2.0).toFloat()
        val dy = (sin(rad) * rect.height / 2.0).toFloat()
        drawPath(
          path = path,
          brush =
            Brush.linearGradient(
              colors = listOf(bg1, bg2),
              start = Offset(cx - dx, cy - dy),
              end = Offset(cx + dx, cy + dy),
            ),
        )
      } else {
        drawPath(path = path, color = bg1)
      }

      if (borderPx > 0.2f) {
        val bColor = Color(style.borderColor)
        if (style.borderStyle == BorderStyle.GLOW) {
          drawPath(
            path = path,
            color = bColor.copy(alpha = 0.36f),
            style = Stroke(width = borderPx * 2.2f),
          )
        }
        val pathEffect =
          if (style.borderStyle == BorderStyle.DASHED) {
            PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
          } else null
        drawPath(
          path = path,
          color = bColor,
          style = Stroke(width = borderPx, pathEffect = pathEffect),
        )
        if (style.borderStyle == BorderStyle.DOUBLE) {
          val innerInset = inset + borderPx * 1.8f
          if (size.width > innerInset * 2 && size.height > innerInset * 2) {
            val innerRect =
              Rect(innerInset, innerInset, size.width - innerInset, size.height - innerInset)
            val innerRadius = (radiusPx - borderPx * 1.8f).coerceAtLeast(2f)
            val innerPath = buildComposeCardPath(innerRect, innerRadius, style.cornerStyle)
            drawPath(
              path = innerPath,
              color = bColor.copy(alpha = 0.7f),
              style = Stroke(width = (borderPx * 0.55f).coerceAtLeast(1f)),
            )
          }
        }
      }
    }

    val pad = style.contentPaddingDp.coerceIn(8f, 22f).dp
    Column(
      modifier = Modifier.matchParentSize().padding(pad),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      if (isCompact) {
        val (badge, badgeColor, countdown, title, sub) =
          extractCompactDisplay(status, style, lessonAccent, breakAccent)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = badge,
            color = badgeColor,
            fontFamily = ManropeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (countdown != null) {
            Spacer(Modifier.width(6.dp))
            Text(
              text = countdown,
              color = badgeColor,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
            )
          }
        }
        Text(
          text = title,
          color = primaryText,
          fontFamily = RubikFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = sub,
          color = mutedText,
          fontFamily = ManropeFamily,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      } else {
        val todayDow = ScheduleTimeCalculator.dayOfWeekFromCalendar(Calendar.getInstance())
        val dayStr =
          if (isLarge) ScheduleTimeCalculator.dayNameFull(todayDow)
          else ScheduleTimeCalculator.dayNameShort(todayDow)

        val badgeInfo = extractBadgeAndColors(status, style, lessonAccent, breakAccent)

        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${style.gradeLabel} • $dayStr",
            color = mutedText,
            fontFamily = ManropeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = badgeInfo.badge,
            color = badgeInfo.accent,
            fontFamily = ManropeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            tint = mutedText,
            modifier = Modifier.size(15.dp),
          )
        }

        // Main row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = badgeInfo.title,
              color = primaryText,
              fontFamily = RubikFamily,
              fontWeight = FontWeight.Bold,
              fontSize = if (isLarge) 20.sp else 18.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = badgeInfo.subtitle,
              color = mutedText,
              fontFamily = ManropeFamily,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (badgeInfo.countdown != null) {
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = badgeInfo.countdownLabel,
                color = mutedText,
                fontFamily = ManropeFamily,
                fontSize = 10.sp,
              )
              Text(
                text = badgeInfo.countdown,
                color = badgeInfo.accent,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isLarge) 23.sp else 21.sp,
              )
            }
          }
        }

        // Progress bar
        if (style.showProgressBar && badgeInfo.progress != null) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(primaryText.copy(alpha = 0.16f))
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(badgeInfo.progress.coerceIn(0.03f, 1f))
                  .height(6.dp)
                  .clip(CircleShape)
                  .background(badgeInfo.accent)
            )
          }
        }

        // Next lesson
        if (style.showNextLesson && badgeInfo.nextLine != null) {
          Text(
            text = badgeInfo.nextLine,
            color = mutedText,
            fontFamily = ManropeFamily,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Upcoming list for large preview
        if (isLarge) {
          val upcomingList =
            when (status) {
              is ScheduleStatus.InLesson ->
                status.todaySchedule.filter { it.lesson.lessonNumber > status.current.lesson.lessonNumber }
              is ScheduleStatus.InBreak ->
                status.todaySchedule.filter { it.lesson.lessonNumber >= status.next.lesson.lessonNumber }
              is ScheduleStatus.BeforeSchool -> status.todaySchedule
              is ScheduleStatus.AfterSchool -> emptyList()
            }.take(4)

          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            upcomingList.forEach { item ->
              val roomStr =
                if (style.showRoomNumber && item.lesson.room.isNotBlank()) " • ${item.lesson.room}"
                else ""
              val startStr = "%02d:%02d".format(item.bell.startHour, item.bell.startMinute)
              Text(
                text = "${item.lesson.lessonNumber}. $startStr  ${item.lesson.subject}$roomStr",
                color = mutedText,
                fontFamily = ManropeFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

private data class CompactInfo(
  val badge: String,
  val accent: Color,
  val countdown: String?,
  val title: String,
  val subtitle: String,
)

private data class BadgeInfo(
  val badge: String,
  val accent: Color,
  val title: String,
  val subtitle: String,
  val countdownLabel: String,
  val countdown: String?,
  val progress: Float?,
  val nextLine: String?,
)

private fun extractCompactDisplay(
  status: ScheduleStatus,
  style: WidgetStyleConfig,
  lessonAccent: Color,
  breakAccent: Color,
): CompactInfo =
  when (status) {
    is ScheduleStatus.InLesson -> {
      val room =
        if (style.showRoomNumber && status.current.lesson.room.isNotBlank())
          "каб. ${status.current.lesson.room}"
        else "—"
      val next = status.next?.lesson?.subject ?: "Конец дня"
      CompactInfo(
        badge = "УРОК ${status.current.lesson.lessonNumber}",
        accent = lessonAccent,
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        title = status.current.lesson.subject,
        subtitle = "$room • Далее: $next",
      )
    }
    is ScheduleStatus.InBreak ->
      CompactInfo(
        badge = "ПЕРЕМЕНА ${status.breakMinutes}м",
        accent = breakAccent,
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        title = "-> ${status.next.lesson.subject}",
        subtitle =
          if (style.showRoomNumber && status.next.lesson.room.isNotBlank())
            "каб. ${status.next.lesson.room} • Урок ${status.next.lesson.lessonNumber}"
          else "Урок ${status.next.lesson.lessonNumber}",
      )
    is ScheduleStatus.BeforeSchool ->
      CompactInfo(
        badge = "ДО УРОКОВ",
        accent = lessonAccent,
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        title = status.first.lesson.subject,
        subtitle =
          "в %02d:%02d".format(status.first.bell.startHour, status.first.bell.startMinute),
      )
    is ScheduleStatus.AfterSchool ->
      CompactInfo(
        badge = if (status.isDayOff) "ВЫХОДНОЙ" else "КОНЕЦ ДНЯ",
        accent = lessonAccent,
        countdown = null,
        title = status.nextDayFirstLesson?.subject ?: "Нет уроков",
        subtitle = status.nextDayLabel,
      )
  }

private fun extractBadgeAndColors(
  status: ScheduleStatus,
  style: WidgetStyleConfig,
  lessonAccent: Color,
  breakAccent: Color,
): BadgeInfo =
  when (status) {
    is ScheduleStatus.InLesson -> {
      val room =
        if (style.showRoomNumber && status.current.lesson.room.isNotBlank())
          " • каб. ${status.current.lesson.room}"
        else ""
      val nextLine =
        status.next?.let {
          val r =
            if (style.showRoomNumber && it.lesson.room.isNotBlank()) " • каб. ${it.lesson.room}"
            else ""
          val br = status.nextBreakMinutes?.let { m -> " (перемена $m мин)" } ?: ""
          "Далее: ${it.lesson.subject}$r$br"
        } ?: "Последний урок на сегодня"
      BadgeInfo(
        badge =
          if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY && status.nextBreakMinutes != null)
            "ДО ПЕРЕМЕНЫ (${status.nextBreakMinutes} м)"
          else "УРОК ${status.current.lesson.lessonNumber}",
        accent = lessonAccent,
        title = status.current.lesson.subject,
        subtitle = "${status.current.bell.formattedRange()}$room",
        countdownLabel =
          if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY) "до перемены"
          else "до звонка",
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        progress = status.progress,
        nextLine = nextLine,
      )
    }
    is ScheduleStatus.InBreak -> {
      val next = status.next.lesson
      val room =
        if (style.showRoomNumber && next.room.isNotBlank()) " • каб. ${next.room}" else ""
      BadgeInfo(
        badge = "ПЕРЕМЕНА • ${status.breakMinutes} мин",
        accent = breakAccent,
        title = "Перемена",
        subtitle = "Далее (${next.lessonNumber}): ${next.subject}$room",
        countdownLabel = "перемена закончится",
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        progress = status.progress,
        nextLine =
          "Начало в ${"%02d:%02d".format(status.next.bell.startHour, status.next.bell.startMinute)} • ${next.subject}$room",
      )
    }
    is ScheduleStatus.BeforeSchool -> {
      val first = status.first.lesson
      val room =
        if (style.showRoomNumber && first.room.isNotBlank()) " • каб. ${first.room}" else ""
      BadgeInfo(
        badge = "ДО НАЧАЛА УРОКОВ",
        accent = lessonAccent,
        title = first.subject,
        subtitle =
          "1 урок в ${"%02d:%02d".format(status.first.bell.startHour, status.first.bell.startMinute)}$room",
        countdownLabel = "до 1-го звонка",
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        progress = null,
        nextLine = "Всего сегодня уроков: ${status.todaySchedule.size}",
      )
    }
    is ScheduleStatus.AfterSchool ->
      BadgeInfo(
        badge = if (status.isDayOff) "ВЫХОДНОЙ" else "УРОКИ ЗАКОНЧИЛИСЬ",
        accent = lessonAccent,
        title = if (status.isDayOff) "Отдых!" else "Свободен на сегодня",
        subtitle =
          "${status.nextDayLabel}: ${status.nextDayFirstLesson?.subject ?: "Нет уроков"}",
        countdownLabel = "",
        countdown = null,
        progress = null,
        nextLine = null,
      )
  }

private fun buildComposeCardPath(rect: Rect, radius: Float, cornerStyle: CornerStyle): Path {
  val path = Path()
  if (cornerStyle == CornerStyle.CUT) {
    val c = radius.coerceAtMost(min(rect.width, rect.height) / 2.2f)
    path.moveTo(rect.left + c, rect.top)
    path.lineTo(rect.right - c, rect.top)
    path.lineTo(rect.right, rect.top + c)
    path.lineTo(rect.right, rect.bottom - c)
    path.lineTo(rect.right - c, rect.bottom)
    path.lineTo(rect.left + c, rect.bottom)
    path.lineTo(rect.left, rect.bottom - c)
    path.lineTo(rect.left, rect.top + c)
    path.close()
  } else {
    path.addRoundRect(RoundRect(rect, CornerRadius(radius, radius)))
  }
  return path
}

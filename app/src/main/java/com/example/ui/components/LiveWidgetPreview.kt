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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BlockAlignment
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.WidgetBlockType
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
        PreviewSizeMode.COMPACT -> 208.dp
        PreviewSizeMode.MEDIUM -> 336.dp
        PreviewSizeMode.LARGE -> 336.dp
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
  val isLarge = sizeMode == PreviewSizeMode.LARGE
  val scale = style.textScale.coerceIn(0.8f, 1.35f)

  val minHeight =
    when (sizeMode) {
      PreviewSizeMode.COMPACT -> 82.dp
      PreviewSizeMode.MEDIUM -> 142.dp
      PreviewSizeMode.LARGE -> 220.dp
    }

  val horizontalAlign =
    when (style.contentAlignment) {
      BlockAlignment.START -> Alignment.Start
      BlockAlignment.CENTER -> Alignment.CenterHorizontally
      BlockAlignment.END -> Alignment.End
    }
  val textAlign =
    when (style.contentAlignment) {
      BlockAlignment.START -> TextAlign.Start
      BlockAlignment.CENTER -> TextAlign.Center
      BlockAlignment.END -> TextAlign.End
    }

  Box(
    modifier = modifier.heightIn(min = minHeight).padding(2.dp),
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
    val spacing = style.blockSpacingDp.coerceIn(2f, 16f).dp
    val todayDow = ScheduleTimeCalculator.dayOfWeekFromCalendar(Calendar.getInstance())
    val dayStr =
      if (isLarge) ScheduleTimeCalculator.dayNameFull(todayDow)
      else ScheduleTimeCalculator.dayNameShort(todayDow)
    val info = extractBadgeAndColors(status, style, lessonAccent, breakAccent)

    val blocksToRender =
      style.blockOrder.filter { block ->
        if (!style.isBlockVisible(block)) return@filter false
        if (isCompact && (block == WidgetBlockType.UPCOMING_LIST || block == WidgetBlockType.PROGRESS)) {
          return@filter false
        }
        if (!isLarge && block == WidgetBlockType.UPCOMING_LIST) return@filter false
        true
      }

    Column(
      modifier = Modifier.fillMaxWidth().padding(pad),
      verticalArrangement = Arrangement.spacedBy(spacing),
      horizontalAlignment = horizontalAlign,
    ) {
      blocksToRender.forEach { block ->
        when (block) {
          WidgetBlockType.HEADER -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${style.gradeLabel} • $dayStr",
                color = mutedText,
                fontFamily = ManropeFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (11f * scale).sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = info.badge,
                color = info.accent,
                fontFamily = ManropeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (11f * scale).sp,
              )
              if (!isCompact) {
                Spacer(Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = null,
                  tint = mutedText,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }

          WidgetBlockType.SUBJECT -> {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = horizontalAlign,
            ) {
              Text(
                text = info.title,
                color = primaryText,
                fontFamily = RubikFamily,
                fontWeight = FontWeight.Bold,
                fontSize = ((if (isCompact) 15f else 19f) * scale).sp,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = info.subtitle,
                color = mutedText,
                fontFamily = ManropeFamily,
                fontSize = ((if (isCompact) 11f else 12f) * scale).sp,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          WidgetBlockType.TIMER -> {
            if (info.countdown != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                  when (style.contentAlignment) {
                    BlockAlignment.START -> Arrangement.SpaceBetween
                    BlockAlignment.CENTER -> Arrangement.Center
                    BlockAlignment.END -> Arrangement.End
                  },
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (info.countdownLabel.isNotBlank()) {
                  Text(
                    text = info.countdownLabel,
                    color = mutedText,
                    fontFamily = ManropeFamily,
                    fontSize = (11f * scale).sp,
                  )
                  Spacer(Modifier.width(8.dp))
                }
                Text(
                  text = info.countdown,
                  color = info.accent,
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = ((if (isCompact) 17f else 22f) * scale).sp,
                )
              }
            }
          }

          WidgetBlockType.PROGRESS -> {
            if (info.progress != null) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.16f))
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(info.progress.coerceIn(0.03f, 1f))
                      .height(6.dp)
                      .clip(CircleShape)
                      .background(info.accent)
                )
              }
            }
          }

          WidgetBlockType.NEXT_LESSON -> {
            if (info.nextLine != null) {
              Text(
                text = info.nextLine,
                color = mutedText,
                fontFamily = ManropeFamily,
                fontSize = (11f * scale).sp,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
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
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = horizontalAlign,
              ) {
                upcomingList.forEach { item ->
                  val roomStr =
                    if (style.showRoomNumber && item.lesson.room.isNotBlank()) " • ${item.lesson.room}"
                    else ""
                  val startStr = item.bell.formattedStart()
                  Text(
                    text = "${item.lesson.lessonNumber}. $startStr  ${item.lesson.subject}$roomStr",
                    color = mutedText,
                    fontFamily = ManropeFamily,
                    fontSize = (11f * scale).sp,
                    textAlign = textAlign,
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
  }
}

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
          val br =
            status.nextBreakDurationMillis?.let { dur ->
              " (перемена ${ScheduleTimeCalculator.formatBreakDuration((dur / 1000L).toInt())})"
            } ?: ""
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
          if (style.countdownFocus == CountdownFocus.BREAK_PRIORITY) "До перемены:"
          else "До звонка:",
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        progress = status.progress,
        nextLine = nextLine,
      )
    }
    is ScheduleStatus.InBreak -> {
      val next = status.next.lesson
      val room =
        if (style.showRoomNumber && next.room.isNotBlank()) " • каб. ${next.room}" else ""
      val breakLabel =
        ScheduleTimeCalculator.formatBreakDuration((status.totalMillis / 1000L).toInt())
      BadgeInfo(
        badge = "ПЕРЕМЕНА • $breakLabel",
        accent = breakAccent,
        title = "Перемена",
        subtitle = "Далее (${next.lessonNumber}): ${next.subject}$room",
        countdownLabel = "Перемена закончится:",
        countdown = ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        progress = status.progress,
        nextLine = "Начало в ${status.next.bell.formattedStart()} • ${next.subject}$room",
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
        subtitle = "1 урок в ${status.first.bell.formattedStart()}$room",
        countdownLabel = "До 1-го звонка:",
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

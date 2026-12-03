package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import com.example.domain.ScheduleStatus
import com.example.domain.ScheduleTimeCalculator
import java.util.Calendar

private val eighthGradeSubjects =
  listOf(
    "Алгебра",
    "Геометрия",
    "Физика",
    "Химия",
    "Информатика",
    "Русский язык",
    "Литература",
    "История",
    "Обществознание",
    "Биология",
    "География",
    "Английский язык",
    "Физкультура",
    "ОБЗР",
    "Труд",
  )

@Composable
fun ScheduleEditorScreen(
  lessons: List<LessonEntity>,
  bells: List<BellSlotEntity>,
  selectedDay: Int,
  liveStatus: ScheduleStatus,
  onSelectDay: (Int) -> Unit,
  onSaveLesson: (LessonEntity) -> Unit,
  onDeleteLesson: (Long) -> Unit,
  onSaveBellSlot: (BellSlotEntity) -> Unit,
  onApplyShift: (Boolean) -> Unit,
  onResetDefault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showBellsMode by remember { mutableStateOf(false) }
  var editingLesson by remember { mutableStateOf<LessonEntity?>(null) }
  var editingBell by remember { mutableStateOf<BellSlotEntity?>(null) }

  val bellMap = remember(bells) { bells.associateBy { it.lessonNumber } }
  val dayLessons =
    remember(lessons, selectedDay) {
      lessons.filter { it.dayOfWeek == selectedDay }.sortedBy { it.lessonNumber }
    }
  val todayDow =
    remember { ScheduleTimeCalculator.dayOfWeekFromCalendar(Calendar.getInstance()) }

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        LiveStatusSummaryCard(status = liveStatus)
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = !showBellsMode,
            onClick = { showBellsMode = false },
            leadingIcon = {
              Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            label = { Text("Уроки 8 класса") },
            modifier = Modifier.testTag("tab_lessons_mode"),
          )
          FilterChip(
            selected = showBellsMode,
            onClick = { showBellsMode = true },
            leadingIcon = {
              Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            label = { Text("Звонки и перемены") },
            modifier = Modifier.testTag("tab_bells_mode"),
          )
        }
      }

      if (!showBellsMode) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            (1..6).forEach { day ->
              val isToday = day == todayDow
              val label =
                if (isToday) "${ScheduleTimeCalculator.dayNameShort(day)} •"
                else ScheduleTimeCalculator.dayNameShort(day)
              FilterChip(
                selected = selectedDay == day,
                onClick = { onSelectDay(day) },
                label = { Text(label) },
                modifier = Modifier.testTag("day_chip_$day"),
              )
            }
          }
        }

        if (dayLessons.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "${ScheduleTimeCalculator.dayNameFull(selectedDay)} — уроков нет",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Нажмите + чтобы добавить урок или импортируйте расписание из «Моей школы».",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(dayLessons, key = { it.id }) { lesson ->
            val bell = bellMap[lesson.lessonNumber]
            LessonRowCard(
              lesson = lesson,
              bell = bell,
              onEdit = { editingLesson = lesson },
              onDelete = { onDeleteLesson(lesson.id) },
            )
          }
        }

        item {
          OutlinedButton(
            onClick = onResetDefault,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("reset_default_schedule"),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Восстановить типовое расписание 8 класса")
          }
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onApplyShift(false) },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("1-я смена (8:30)")
            }
            OutlinedButton(
              onClick = { onApplyShift(true) },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("2-я смена (13:30)")
            }
          }
        }

        items(bells.indices.toList(), key = { idx -> bells[idx].lessonNumber }) { idx ->
          val slot = bells[idx]
          val nextSlot = bells.getOrNull(idx + 1)
          val breakSecs =
            nextSlot?.let {
              val nextTotal = it.startHour * 3600 + it.startMinute * 60 + it.startSecond
              val currTotal = slot.endHour * 3600 + slot.endMinute * 60 + slot.endSecond
              nextTotal - currTotal
            }
          BellSlotCard(
            slot = slot,
            breakAfterSeconds = breakSecs?.takeIf { it > 0 },
            onEdit = { editingBell = slot },
          )
        }
      }
    }

    if (!showBellsMode) {
      FloatingActionButton(
        onClick = {
          val nextNum = ((dayLessons.maxOfOrNull { it.lessonNumber } ?: 0) + 1).coerceIn(1, 8)
          editingLesson =
            LessonEntity(
              id = 0L,
              dayOfWeek = selectedDay,
              lessonNumber = nextNum,
              subject = "",
              room = "",
              teacher = "",
            )
        },
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("add_lesson_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_lesson))
      }
    }
  }

  editingLesson?.let { draft ->
    EditLessonDialog(
      initial = draft,
      onDismiss = { editingLesson = null },
      onConfirm = { saved ->
        onSaveLesson(saved)
        editingLesson = null
      },
    )
  }

  editingBell?.let { slot ->
    EditBellDialog(
      initial = slot,
      onDismiss = { editingBell = null },
      onConfirm = { updated ->
        onSaveBellSlot(updated)
        editingBell = null
      },
    )
  }
}

@Composable
private fun LiveStatusSummaryCard(status: ScheduleStatus) {
  val (title, subtitle, timer) =
    when (status) {
      is ScheduleStatus.InLesson ->
        Triple(
          "Сейчас: ${status.current.lesson.subject} (урок ${status.current.lesson.lessonNumber})",
          status.next?.let {
            "До звонка • Далее: ${it.lesson.subject} (перемена ${status.nextBreakMinutes ?: 10} мин)"
          } ?: "Последний урок на сегодня",
          ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        )
      is ScheduleStatus.InBreak ->
        Triple(
          "Идёт перемена (${status.breakMinutes} мин)",
          "Следующий: ${status.next.lesson.subject} (каб. ${status.next.lesson.room.ifBlank { "—" }})",
          ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        )
      is ScheduleStatus.BeforeSchool ->
        Triple(
          "До начала уроков",
          "1 урок: ${status.first.lesson.subject}",
          ScheduleTimeCalculator.formatCountdown(status.remainingMillis),
        )
      is ScheduleStatus.AfterSchool ->
        Triple(
          if (status.isDayOff) "Сегодня выходной" else "Уроки закончились",
          "${status.nextDayLabel}: ${status.nextDayFirstLesson?.subject ?: "Нет уроков"}",
          null,
        )
    }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (status is ScheduleStatus.InBreak) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.primaryContainer,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
        )
      }
      if (timer != null) {
        Spacer(Modifier.width(12.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        ) {
          Text(
            text = timer,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LessonRowCard(
  lesson: LessonEntity,
  bell: BellSlotEntity?,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = "${lesson.lessonNumber}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = lesson.subject, style = MaterialTheme.typography.titleMedium)
        val details = buildList {
          bell?.let { add(it.formattedRange()) }
          if (lesson.room.isNotBlank()) add("каб. ${lesson.room}")
          if (lesson.teacher.isNotBlank()) add(lesson.teacher)
        }
        if (details.isNotEmpty()) {
          Text(
            text = details.joinToString(" • "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(onClick = onEdit) {
        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_lesson))
      }
      IconButton(onClick = onDelete) {
        Icon(
          Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.cd_delete_lesson),
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
private fun BellSlotCard(
  slot: BellSlotEntity,
  breakAfterSeconds: Int?,
  onEdit: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "${slot.lessonNumber} урок • ${slot.formattedRange()}",
          style = MaterialTheme.typography.titleMedium,
        )
        if (breakAfterSeconds != null) {
          Text(
            text = "Перемена после урока: ${ScheduleTimeCalculator.formatBreakDuration(breakAfterSeconds)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
      IconButton(onClick = onEdit) {
        Icon(Icons.Rounded.Edit, contentDescription = "Изменить время звонка")
      }
    }
  }
}

@Composable
private fun EditLessonDialog(
  initial: LessonEntity,
  onDismiss: () -> Unit,
  onConfirm: (LessonEntity) -> Unit,
) {
  var number by remember { mutableIntStateOf(initial.lessonNumber) }
  var subject by remember { mutableStateOf(initial.subject) }
  var room by remember { mutableStateOf(initial.room) }
  var teacher by remember { mutableStateOf(initial.teacher) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.id == 0L) "Новый урок" else "Редактировать урок") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Номер урока", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          (1..8).forEach { n ->
            FilterChip(
              selected = number == n,
              onClick = { number = n },
              label = { Text("$n") },
            )
          }
        }

        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text("Предмет (например, Алгебра)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          eighthGradeSubjects.forEach { presetSubj ->
            AssistChip(
              onClick = { subject = presetSubj },
              label = { Text(presetSubj) },
            )
          }
        }

        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text("Кабинет") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = teacher,
          onValueChange = { teacher = it },
          label = { Text("Учитель (необязательно)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (subject.isNotBlank()) {
            onConfirm(
              initial.copy(
                lessonNumber = number,
                subject = subject.trim(),
                room = room.trim(),
                teacher = teacher.trim(),
              )
            )
          }
        },
        enabled = subject.isNotBlank(),
      ) {
        Text("Сохранить")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
  )
}

@Composable
private fun EditBellDialog(
  initial: BellSlotEntity,
  onDismiss: () -> Unit,
  onConfirm: (BellSlotEntity) -> Unit,
) {
  var startH by remember { mutableStateOf("%02d".format(initial.startHour)) }
  var startM by remember { mutableStateOf("%02d".format(initial.startMinute)) }
  var startS by remember { mutableStateOf("%02d".format(initial.startSecond)) }
  var endH by remember { mutableStateOf("%02d".format(initial.endHour)) }
  var endM by remember { mutableStateOf("%02d".format(initial.endMinute)) }
  var endS by remember { mutableStateOf("%02d".format(initial.endSecond)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Звонок ${initial.lessonNumber}-го урока") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Начало урока", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = startH,
            onValueChange = { startH = it.filter(Char::isDigit).take(2) },
            label = { Text("Час") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = startM,
            onValueChange = { startM = it.filter(Char::isDigit).take(2) },
            label = { Text("Мин") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = startS,
            onValueChange = { startS = it.filter(Char::isDigit).take(2) },
            label = { Text("Сек") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bell_start_sec_input"),
          )
        }
        Text("Конец урока", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = endH,
            onValueChange = { endH = it.filter(Char::isDigit).take(2) },
            label = { Text("Час") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = endM,
            onValueChange = { endM = it.filter(Char::isDigit).take(2) },
            label = { Text("Мин") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = endS,
            onValueChange = { endS = it.filter(Char::isDigit).take(2) },
            label = { Text("Сек") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bell_end_sec_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val sh = (startH.toIntOrNull() ?: initial.startHour).coerceIn(0, 23)
          val sm = (startM.toIntOrNull() ?: initial.startMinute).coerceIn(0, 59)
          val ss = (startS.toIntOrNull() ?: initial.startSecond).coerceIn(0, 59)
          val eh = (endH.toIntOrNull() ?: initial.endHour).coerceIn(0, 23)
          val em = (endM.toIntOrNull() ?: initial.endMinute).coerceIn(0, 59)
          val es = (endS.toIntOrNull() ?: initial.endSecond).coerceIn(0, 59)
          onConfirm(
            initial.copy(
              startHour = sh,
              startMinute = sm,
              startSecond = ss,
              endHour = eh,
              endMinute = em,
              endSecond = es,
            )
          )
        }
      ) {
        Text("Сохранить")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
  )
}

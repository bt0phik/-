package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.ParsedScheduleResult
import com.example.domain.ScheduleTimeCalculator
import com.example.ui.InstalledMoyaShkolaApps
import com.example.ui.MainViewModel

@Composable
fun MoyaShkolaScreen(
  installedApps: InstalledMoyaShkolaApps,
  importText: String,
  parsedPreview: ParsedScheduleResult?,
  lastImportInfo: String,
  onImportTextChange: (String) -> Unit,
  onApplyImport: (replaceDays: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var replaceExistingDays by remember { mutableStateOf(true) }

  val filePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val text =
          runCatching {
              context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }
            .getOrNull()
        if (!text.isNullOrBlank()) {
          onImportTextChange(text)
        }
      }
    }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "Подключение «Моя школа»",
      style = MaterialTheme.typography.headlineMedium,
    )

    // Official App Launcher Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Icon(
              imageVector = Icons.Rounded.School,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(10.dp).size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ФГИС «Моя школа» и Дневник",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                when {
                  installedApps.gosuslugiSchoolInstalled ->
                    "Установлено: Госуслуги Моя школа"
                  installedApps.dnevnikInstalled -> "Установлено: Моя школа Дневник"
                  else -> "Приложение не найдено — можно открыть веб-портал"
                },
              style = MaterialTheme.typography.bodyMedium,
              color =
                if (installedApps.anyInstalled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { launchMoyaShkolaApp(context, installedApps) },
            modifier = Modifier.weight(1f).testTag("open_moya_shkola_app"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (installedApps.anyInstalled) "Открыть" else "Веб-дневник")
          }
          OutlinedButton(
            onClick = { openUrl(context, MainViewModel.MOYA_SHKOLA_WEB_URL) },
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("myschool.edu.ru")
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                "Прямой авто-вход в «Моя школа» закрыт системой ЕСИА (Госуслуги) без публичного API. Скопируйте расписание из дневника, поделитесь им в УрокВиджет или загрузите файл .ics/.txt ниже.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (lastImportInfo.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = lastImportInfo,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    // Smart Importer Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Умный импорт расписания",
          style = MaterialTheme.typography.titleMedium,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              clipboardManager.getText()?.text?.let { clip ->
                onImportTextChange(clip)
              }
            },
            modifier = Modifier.weight(1f).testTag("paste_schedule_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Вставить")
          }
          OutlinedButton(
            onClick = { filePicker.launch(arrayOf("text/*", "text/calendar", "*/*")) },
            modifier = Modifier.weight(1f).testTag("pick_ics_file_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Файл .ics/.txt")
          }
        }

        OutlinedTextField(
          value = importText,
          onValueChange = onImportTextChange,
          label = { Text("Текст расписания из Моей школы") },
          placeholder = {
            Text(
              "Пример:\nПонедельник\n1. 08:30-09:15 Алгебра каб. 304\n2. 09:25-10:10 Физика каб. 402"
            )
          },
          minLines = 5,
          maxLines = 9,
          modifier = Modifier.fillMaxWidth().testTag("import_schedule_input"),
        )

        TextButton(
          onClick = {
            onImportTextChange(
              "Понедельник\n" +
                "1. 08:30-09:15 Алгебра каб. 304\n" +
                "2. 09:25-10:10 Физика каб. 402\n" +
                "3. 10:30-11:15 Русский язык каб. 215\n" +
                "4. 11:35-12:20 История каб. 208\n" +
                "Вторник\n" +
                "1. 08:30-09:15 Геометрия каб. 304\n" +
                "2. 09:25-10:10 Химия каб. 410\n" +
                "3. 10:30-11:15 Информатика каб. 205"
            )
          }
        ) {
          Text("Подставить пример текста для проверки")
        }

        if (parsedPreview != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = parsedPreview.summary,
                style = MaterialTheme.typography.labelLarge,
              )
              parsedPreview.lessons.take(5).forEach { lesson ->
                val day = ScheduleTimeCalculator.dayNameShort(lesson.dayOfWeek)
                val roomStr = if (lesson.room.isNotBlank()) " (каб. ${lesson.room})" else ""
                Text(
                  text = "$day • ${lesson.lessonNumber}. ${lesson.subject}$roomStr",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
              if (parsedPreview.lessons.size > 5) {
                Text(
                  text = "... и ещё ${parsedPreview.lessons.size - 5}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Заменить уроки в найденных днях",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = replaceExistingDays,
              onCheckedChange = { replaceExistingDays = it },
            )
          }

          Button(
            onClick = { onApplyImport(replaceExistingDays) },
            enabled = parsedPreview.lessons.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("apply_imported_schedule_button"),
          ) {
            Text("Применить в расписание 8 класса")
          }
        }
      }
    }
  }
}

private fun launchMoyaShkolaApp(context: Context, installed: InstalledMoyaShkolaApps) {
  val pm = context.packageManager
  val candidatePkg =
    when {
      installed.gosuslugiSchoolInstalled -> MainViewModel.PKG_GOSUSLUGI_SCHOOL
      installed.dnevnikInstalled -> MainViewModel.PKG_MOYA_SHKOLA_DNEVNIK
      else -> null
    }
  if (candidatePkg != null) {
    val launchIntent = pm.getLaunchIntentForPackage(candidatePkg)
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(launchIntent)
      return
    }
  }
  openUrl(context, MainViewModel.MOYA_SHKOLA_WEB_URL)
}

private fun openUrl(context: Context, url: String) {
  runCatching {
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }
}

package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import com.example.data.model.WidgetStyleConfig
import com.example.domain.SettingsShareCodec
import com.example.domain.SharedConfigBundle

@Composable
fun ShareCodeDialog(
  style: WidgetStyleConfig,
  bells: List<BellSlotEntity>,
  lessons: List<LessonEntity>,
  onDismiss: () -> Unit,
  onCopiedNotification: () -> Unit,
  onApplyBundle: (bundle: SharedConfigBundle, style: Boolean, lessons: Boolean, bells: Boolean) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var activeTab by remember { mutableIntStateOf(0) } // 0 = Export, 1 = Import

  val generatedCode =
    remember(style, bells, lessons) {
      SettingsShareCodec.encode(style = style, bells = bells, lessons = lessons)
    }

  var inputCode by remember { mutableStateOf("") }
  var importStyle by remember { mutableStateOf(true) }
  var importLessons by remember { mutableStateOf(true) }
  var importBells by remember { mutableStateOf(true) }

  val decodeResult =
    remember(inputCode) {
      if (inputCode.isBlank()) null else SettingsShareCodec.decode(inputCode)
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Обмен настройками по коду", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            label = { Text("Мой код") },
            modifier = Modifier.weight(1f).testTag("share_tab_export"),
          )
          FilterChip(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            label = { Text("Вставить код") },
            modifier = Modifier.weight(1f).testTag("share_tab_import"),
          )
        }

        if (activeTab == 0) {
          Text(
            text = "В этом коде зашиты внешний вид виджета, все уроки (${lessons.size}) и звонки (${bells.size}). Отправьте его другу:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = generatedCode,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 5,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(12.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                clipboard.setText(AnnotatedString(generatedCode))
                onCopiedNotification()
              },
              modifier = Modifier.weight(1f).testTag("copy_share_code_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Копировать")
            }
            OutlinedButton(
              onClick = {
                val shareIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, generatedCode)
                  }
                context.startActivity(Intent.createChooser(shareIntent, "Отправить код настроек"))
              },
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = "Поделиться", modifier = Modifier.size(18.dp))
            }
          }
        } else {
          OutlinedButton(
            onClick = {
              clipboard.getText()?.text?.let { clip -> inputCode = clip }
            },
            modifier = Modifier.fillMaxWidth().testTag("paste_share_code_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Вставить код из буфера")
          }

          OutlinedTextField(
            value = inputCode,
            onValueChange = { inputCode = it },
            label = { Text("Код друга (URW1:...)") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("share_code_input"),
          )

          decodeResult?.fold(
            onSuccess = { bundle ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "Код распознан!",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "${bundle.style.gradeLabel} • Уроков: ${bundle.lessons.size} • Звонков: ${bundle.bells.size}",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }

              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(checked = importStyle, onCheckedChange = { importStyle = it })
                  Text("Внешний вид и блоки виджета", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(checked = importLessons, onCheckedChange = { importLessons = it })
                  Text("Расписание уроков (${bundle.lessons.size})", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(checked = importBells, onCheckedChange = { importBells = it })
                  Text("Расписание звонков (${bundle.bells.size})", style = MaterialTheme.typography.bodyMedium)
                }
              }
            },
            onFailure = { err ->
              Text(
                text = "Ошибка кода: ${err.message ?: "неверный формат"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
              )
            },
          )
        }
      }
    },
    confirmButton = {
      if (activeTab == 1) {
        val parsed = decodeResult?.getOrNull()
        Button(
          onClick = {
            if (parsed != null) {
              onApplyBundle(parsed, importStyle, importLessons, importBells)
            }
          },
          enabled = parsed != null && (importStyle || importLessons || importBells),
          modifier = Modifier.testTag("apply_share_code_button"),
        ) {
          Text("Применить")
        }
      } else {
        TextButton(onClick = onDismiss) { Text("Закрыть") }
      }
    },
    dismissButton = {
      if (activeTab == 1) {
        TextButton(onClick = onDismiss) { Text("Отмена") }
      }
    },
  )
}

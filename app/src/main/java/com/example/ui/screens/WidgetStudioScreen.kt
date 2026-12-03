package com.example.ui.screens

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import com.example.data.model.BlockAlignment
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.DefaultBlockOrder
import com.example.data.model.WidgetBlockType
import com.example.data.model.WidgetPreset
import com.example.data.model.WidgetPresets
import com.example.data.model.WidgetStyleConfig
import com.example.domain.ScheduleStatus
import com.example.domain.SharedConfigBundle
import com.example.ui.PreviewSizeMode
import com.example.ui.PreviewTimeMode
import com.example.ui.components.LiveWidgetPreviewStage
import com.example.ui.components.RgbColorPickerDialog
import com.example.ui.components.ShareCodeDialog
import kotlin.math.roundToInt

private val bgPalette =
  listOf(0xFF131826L, 0xFF0F172AL, 0xFF09090BL, 0xFF1E1B4BL, 0xFF064E3BL, 0xFF4C1D95L, 0xFFFDFBF7L)

private val accentPalette =
  listOf(0xFF10B981L, 0xFF38BDF8L, 0xFFF59E0BL, 0xFFA3E635L, 0xFFF472B6L, 0xFFFDE047L)

private val borderPalette =
  listOf(0xFF334155L, 0x99FFFFFFL, 0xFF10B981L, 0xFF38BDF8L, 0xFFA3E635L, 0xFFF59E0BL)

private val textPalette =
  listOf(0xFFF8FAFCL, 0xFFFFFFFFL, 0xFFE2E8F0L, 0xFF0F172AL, 0xFF1E293BL)

private data class ActiveRgbTarget(
  val title: String,
  val initialColor: Long,
  val onApply: (Long) -> Unit,
)

@Composable
fun WidgetStudioScreen(
  style: WidgetStyleConfig,
  bells: List<BellSlotEntity>,
  lessons: List<LessonEntity>,
  previewStatus: ScheduleStatus,
  previewSize: PreviewSizeMode,
  previewTimeMode: PreviewTimeMode,
  onSelectPreviewSize: (PreviewSizeMode) -> Unit,
  onSelectPreviewTimeMode: (PreviewTimeMode) -> Unit,
  onApplyPreset: (WidgetPreset) -> Unit,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
  onPinWidgetClick: () -> Unit,
  onApplySharedBundle: (SharedConfigBundle, Boolean, Boolean, Boolean) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var activeSection by remember { mutableIntStateOf(0) }
  var rgbTarget by remember { mutableStateOf<ActiveRgbTarget?>(null) }
  var showShareCodeDialog by remember { mutableStateOf(false) }

  fun checkNeedsExactAlarm(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
      am != null && !am.canScheduleExactAlarms()
    } else false

  var needsExactAlarmPermission by remember { mutableStateOf(checkNeedsExactAlarm()) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        needsExactAlarmPermission = checkNeedsExactAlarm()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Header + Share Code + Pin Widget Button
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Конструктор виджета",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Любой размер на главном экране • ${style.gradeLabel}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.width(6.dp))
      OutlinedButton(
        onClick = { showShareCodeDialog = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("open_share_code_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.QrCode2,
          contentDescription = "Код настроек",
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("Код")
      }
      Spacer(Modifier.width(6.dp))
      Button(
        onClick = onPinWidgetClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("pin_widget_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.AddToHomeScreen,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("На экран")
      }
    }

    if (needsExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Surface(
        onClick = {
          runCatching {
            val intent =
              Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
              ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
          }
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Alarm,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Разрешите точные будильники",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = "Нажмите, чтобы таймер на виджете переключался ровно в 00:00 без ухода в минус",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      }
    }

    // Live Preview Stage
    Column(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LiveWidgetPreviewStage(
        style = style,
        status = previewStatus,
        sizeMode = previewSize,
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PreviewSizeMode.entries.forEach { mode ->
          FilterChip(
            selected = previewSize == mode,
            onClick = { onSelectPreviewSize(mode) },
            label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
            modifier = Modifier.testTag("preview_size_${mode.name.lowercase()}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PreviewTimeMode.entries.forEach { mode ->
          FilterChip(
            selected = previewTimeMode == mode,
            onClick = { onSelectPreviewTimeMode(mode) },
            label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
            modifier = Modifier.testTag("preview_time_${mode.name.lowercase()}"),
          )
        }
      }
    }

    // Built-in Style Presets
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Готовые стили",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(WidgetPresets.all, key = { it.id }) { preset ->
          val selected = style.presetId == preset.id
          Surface(
            onClick = { onApplyPreset(preset) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border =
              BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
              ),
            modifier = Modifier.testTag("preset_${preset.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(26.dp)
                    .clip(CircleShape)
                    .background(
                      Brush.linearGradient(
                        listOf(
                          Color(preset.config.backgroundColor),
                          Color(preset.config.secondaryColor),
                        )
                      )
                    )
                    .border(2.dp, Color(preset.config.accentColor), CircleShape)
              )
              Text(
                text = preset.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    // Customization Category Tabs (including Layout & RGB Colors)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StudioSectionTab("Макет и блоки", Icons.Rounded.ViewAgenda, activeSection == 0) {
        activeSection = 0
      }
      StudioSectionTab("Цвета RGB", Icons.Rounded.Palette, activeSection == 1) {
        activeSection = 1
      }
      StudioSectionTab("Обводка", Icons.Rounded.BorderStyle, activeSection == 2) {
        activeSection = 2
      }
      StudioSectionTab("Форма и края", Icons.Rounded.RoundedCorner, activeSection == 3) {
        activeSection = 3
      }
      StudioSectionTab("Элементы", Icons.Rounded.Tune, activeSection == 4) {
        activeSection = 4
      }
    }

    // Active Customization Card
    Card(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        when (activeSection) {
          0 -> LayoutReorderSection(style = style, onUpdateStyle = onUpdateStyle)
          1 ->
            ColorsAndBackgroundSection(
              style = style,
              onUpdateStyle = onUpdateStyle,
              onPreviewModeHint = onSelectPreviewTimeMode,
              onOpenRgbPicker = { target -> rgbTarget = target },
            )
          2 ->
            BorderSection(
              style = style,
              onUpdateStyle = onUpdateStyle,
              onOpenRgbPicker = { target -> rgbTarget = target },
            )
          3 -> ShapeAndEdgesSection(style = style, onUpdateStyle = onUpdateStyle)
          4 -> ContentOptionsSection(style = style, onUpdateStyle = onUpdateStyle)
        }
      }
    }
  }

  rgbTarget?.let { target ->
    RgbColorPickerDialog(
      title = target.title,
      initialColorArgb = target.initialColor,
      onDismiss = { rgbTarget = null },
      onConfirm = { picked ->
        target.onApply(picked)
        rgbTarget = null
      },
    )
  }

  if (showShareCodeDialog) {
    ShareCodeDialog(
      style = style,
      bells = bells,
      lessons = lessons,
      onDismiss = { showShareCodeDialog = false },
      onCopiedNotification = { onShowMessage("Код настроек скопирован в буфер обмена") },
      onApplyBundle = { bundle, applyS, applyL, applyB ->
        onApplySharedBundle(bundle, applyS, applyL, applyB)
        showShareCodeDialog = false
      },
    )
  }
}

@Composable
private fun StudioSectionTab(
  title: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border =
      if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      else null,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(17.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun LayoutReorderSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
) {
  Text("Порядок блоков виджета", style = MaterialTheme.typography.titleMedium)
  Text(
    text = "Зажмите блок для перетаскивания или двигайте стрелками ↑ ↓. Порядок сразу применится и в превью, и на рабочем столе.",
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  var draggingBlock by remember { mutableStateOf<WidgetBlockType?>(null) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var rowHeightPx by remember { mutableFloatStateOf(160f) }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    style.blockOrder.forEachIndexed { index, block ->
      val isDragging = draggingBlock == block
      val isVisible = style.isBlockVisible(block)

      Surface(
        shape = RoundedCornerShape(16.dp),
        color =
          if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border =
          BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color =
              if (isDragging) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
          ),
        modifier =
          Modifier.fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
              translationY = if (isDragging) dragOffsetY else 0f
              scaleX = if (isDragging) 1.02f else 1f
              scaleY = if (isDragging) 1.02f else 1f
            }
            .onSizeChanged { sz ->
              if (sz.height > 0) rowHeightPx = sz.height.toFloat() + 16f
            }
            .pointerInput(block, style.blockOrder) {
              detectDragGesturesAfterLongPress(
                onDragStart = {
                  draggingBlock = block
                  dragOffsetY = 0f
                },
                onDragEnd = {
                  draggingBlock = null
                  dragOffsetY = 0f
                },
                onDragCancel = {
                  draggingBlock = null
                  dragOffsetY = 0f
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  dragOffsetY += dragAmount.y
                  val currentOrder = style.blockOrder
                  val currentIdx = currentOrder.indexOf(block)
                  if (currentIdx != -1) {
                    if (dragOffsetY > rowHeightPx * 0.65f && currentIdx < currentOrder.lastIndex) {
                      val swapped = currentOrder.toMutableList()
                      swapped[currentIdx] = swapped[currentIdx + 1]
                      swapped[currentIdx + 1] = block
                      dragOffsetY -= rowHeightPx
                      onUpdateStyle { it.copy(blockOrder = swapped) }
                    } else if (dragOffsetY < -rowHeightPx * 0.65f && currentIdx > 0) {
                      val swapped = currentOrder.toMutableList()
                      swapped[currentIdx] = swapped[currentIdx - 1]
                      swapped[currentIdx - 1] = block
                      dragOffsetY += rowHeightPx
                      onUpdateStyle { it.copy(blockOrder = swapped) }
                    }
                  }
                },
              )
            }
            .testTag("layout_block_${block.name.lowercase()}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = "Перетащить блок",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(6.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = block.title,
              style = MaterialTheme.typography.labelLarge,
              color =
                if (isVisible) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = block.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = {
              if (index > 0) {
                val list = style.blockOrder.toMutableList()
                list[index] = list[index - 1]
                list[index - 1] = block
                onUpdateStyle { it.copy(blockOrder = list) }
              }
            },
            enabled = index > 0,
            modifier = Modifier.testTag("move_up_${block.name.lowercase()}"),
          ) {
            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Выше")
          }
          IconButton(
            onClick = {
              if (index < style.blockOrder.lastIndex) {
                val list = style.blockOrder.toMutableList()
                list[index] = list[index + 1]
                list[index + 1] = block
                onUpdateStyle { it.copy(blockOrder = list) }
              }
            },
            enabled = index < style.blockOrder.lastIndex,
            modifier = Modifier.testTag("move_down_${block.name.lowercase()}"),
          ) {
            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Ниже")
          }
          Switch(
            checked = isVisible,
            onCheckedChange = { checked ->
              onUpdateStyle { cfg ->
                val newHidden =
                  if (checked) cfg.hiddenBlocks - block else cfg.hiddenBlocks + block
                cfg.copy(
                  hiddenBlocks = newHidden,
                  showProgressBar =
                    if (block == WidgetBlockType.PROGRESS) checked else cfg.showProgressBar,
                  showNextLesson =
                    if (block == WidgetBlockType.NEXT_LESSON) checked else cfg.showNextLesson,
                  showUpcomingList =
                    if (block == WidgetBlockType.UPCOMING_LIST) checked else cfg.showUpcomingList,
                )
              }
            },
          )
        }
      }
    }
  }

  Text("Выравнивание элементов", style = MaterialTheme.typography.titleMedium)
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    BlockAlignment.entries.forEach { align ->
      FilterChip(
        selected = style.contentAlignment == align,
        onClick = { onUpdateStyle { it.copy(contentAlignment = align) } },
        label = { Text(align.displayName) },
        modifier = Modifier.testTag("align_${align.name.lowercase()}"),
      )
    }
  }

  LabeledSlider(
    label = "Размер шрифта на виджете",
    valueText = "${(style.textScale * 100).roundToInt()}%",
    value = style.textScale,
    valueRange = 0.8f..1.35f,
    onValueChange = { v -> onUpdateStyle { it.copy(textScale = v) } },
  )

  LabeledSlider(
    label = "Расстояние между блоками",
    valueText = "${style.blockSpacingDp.roundToInt()} dp",
    value = style.blockSpacingDp,
    valueRange = 2f..16f,
    onValueChange = { v -> onUpdateStyle { it.copy(blockSpacingDp = v) } },
  )

  OutlinedButton(
    onClick = {
      onUpdateStyle {
        it.copy(
          blockOrder = DefaultBlockOrder,
          hiddenBlocks = emptySet(),
          contentAlignment = BlockAlignment.START,
          textScale = 1.0f,
          blockSpacingDp = 6f,
          showProgressBar = true,
          showNextLesson = true,
          showUpcomingList = true,
        )
      }
    },
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Сбросить макет по умолчанию")
  }
}

@Composable
private fun ShapeAndEdgesSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
) {
  Text("Форма углов", style = MaterialTheme.typography.titleMedium)
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CornerStyle.entries.forEach { corner ->
      FilterChip(
        selected = style.cornerStyle == corner,
        onClick = {
          onUpdateStyle {
            it.copy(
              presetId = "custom",
              cornerStyle = corner,
              cornerRadiusDp = corner.defaultRadiusDp,
            )
          }
        },
        label = { Text(corner.displayName) },
        modifier = Modifier.testTag("corner_style_${corner.name.lowercase()}"),
      )
    }
  }

  if (style.cornerStyle != CornerStyle.SHARP && style.cornerStyle != CornerStyle.PILL) {
    LabeledSlider(
      label = "Радиус краёв",
      valueText = "${style.cornerRadiusDp.roundToInt()} dp",
      value = style.cornerRadiusDp,
      valueRange = 4f..36f,
      onValueChange = { v -> onUpdateStyle { it.copy(presetId = "custom", cornerRadiusDp = v) } },
    )
  }

  LabeledSlider(
    label = "Внутренние отступы",
    valueText = "${style.contentPaddingDp.roundToInt()} dp",
    value = style.contentPaddingDp,
    valueRange = 8f..22f,
    onValueChange = { v -> onUpdateStyle { it.copy(contentPaddingDp = v) } },
  )
}

@Composable
private fun BorderSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
  onOpenRgbPicker: (ActiveRgbTarget) -> Unit,
) {
  Text("Стиль обводки", style = MaterialTheme.typography.titleMedium)
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    BorderStyle.entries.forEach { bStyle ->
      FilterChip(
        selected = style.borderStyle == bStyle,
        onClick = { onUpdateStyle { it.copy(presetId = "custom", borderStyle = bStyle) } },
        label = { Text(bStyle.displayName) },
        modifier = Modifier.testTag("border_style_${bStyle.name.lowercase()}"),
      )
    }
  }

  LabeledSlider(
    label = "Толщина обводки",
    valueText = "${"%.1f".format(style.borderWidthDp)} dp",
    value = style.borderWidthDp,
    valueRange = 0f..6f,
    onValueChange = { v -> onUpdateStyle { it.copy(presetId = "custom", borderWidthDp = v) } },
  )

  ColorSwatchWithRgbRow(
    title = "Цвет обводки",
    colors = borderPalette,
    selectedColor = style.borderColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", borderColor = col) } },
    onOpenRgb = {
      onOpenRgbPicker(
        ActiveRgbTarget("Цвет обводки", style.borderColor) { picked ->
          onUpdateStyle { it.copy(presetId = "custom", borderColor = picked) }
        }
      )
    },
  )
}

@Composable
private fun ColorsAndBackgroundSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
  onPreviewModeHint: (PreviewTimeMode) -> Unit,
  onOpenRgbPicker: (ActiveRgbTarget) -> Unit,
) {
  ColorSwatchWithRgbRow(
    title = "Основной цвет фона",
    colors = bgPalette,
    selectedColor = style.backgroundColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", backgroundColor = col) } },
    onOpenRgb = {
      onOpenRgbPicker(
        ActiveRgbTarget("Основной цвет фона", style.backgroundColor) { picked ->
          onUpdateStyle { it.copy(presetId = "custom", backgroundColor = picked) }
        }
      )
    },
  )

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text("Градиентный переход", style = MaterialTheme.typography.bodyLarge)
    Switch(
      checked = style.useGradient,
      onCheckedChange = { checked ->
        onUpdateStyle { it.copy(presetId = "custom", useGradient = checked) }
      },
    )
  }

  if (style.useGradient) {
    ColorSwatchWithRgbRow(
      title = "Второй цвет градиента",
      colors = bgPalette,
      selectedColor = style.secondaryColor,
      onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", secondaryColor = col) } },
      onOpenRgb = {
        onOpenRgbPicker(
          ActiveRgbTarget("Второй цвет градиента", style.secondaryColor) { picked ->
            onUpdateStyle { it.copy(presetId = "custom", secondaryColor = picked) }
          }
        )
      },
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Угол:", style = MaterialTheme.typography.bodyMedium)
      listOf(0, 45, 90, 135).forEach { angle ->
        FilterChip(
          selected = style.gradientAngleDeg == angle,
          onClick = { onUpdateStyle { it.copy(presetId = "custom", gradientAngleDeg = angle) } },
          label = { Text("${angle}°") },
        )
      }
    }
  }

  LabeledSlider(
    label = "Непрозрачность фона",
    valueText = "${(style.opacity * 100).roundToInt()}%",
    value = style.opacity,
    valueRange = 0.35f..1.0f,
    onValueChange = { v -> onUpdateStyle { it.copy(presetId = "custom", opacity = v) } },
  )

  ColorSwatchWithRgbRow(
    title = "Цвет текста",
    colors = textPalette,
    selectedColor = style.textColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", textColor = col) } },
    onOpenRgb = {
      onOpenRgbPicker(
        ActiveRgbTarget("Цвет текста", style.textColor) { picked ->
          onUpdateStyle { it.copy(presetId = "custom", textColor = picked) }
        }
      )
    },
  )

  ColorSwatchWithRgbRow(
    title = "Акцент (урок и таймер)",
    colors = accentPalette,
    selectedColor = style.accentColor,
    onSelect = { col ->
      onPreviewModeHint(PreviewTimeMode.DEMO_LESSON)
      onUpdateStyle { it.copy(presetId = "custom", accentColor = col) }
    },
    onOpenRgb = {
      onOpenRgbPicker(
        ActiveRgbTarget("Акцент урока и таймера", style.accentColor) { picked ->
          onPreviewModeHint(PreviewTimeMode.DEMO_LESSON)
          onUpdateStyle { it.copy(presetId = "custom", accentColor = picked) }
        }
      )
    },
  )

  ColorSwatchWithRgbRow(
    title = "Акцент перемены",
    colors = accentPalette,
    selectedColor = style.breakAccentColor,
    onSelect = { col ->
      onPreviewModeHint(PreviewTimeMode.DEMO_BREAK)
      onUpdateStyle { it.copy(presetId = "custom", breakAccentColor = col) }
    },
    onOpenRgb = {
      onOpenRgbPicker(
        ActiveRgbTarget("Акцент перемены", style.breakAccentColor) { picked ->
          onPreviewModeHint(PreviewTimeMode.DEMO_BREAK)
          onUpdateStyle { it.copy(presetId = "custom", breakAccentColor = picked) }
        }
      )
    },
  )
}

@Composable
private fun ContentOptionsSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
) {
  OutlinedTextField(
    value = style.gradeLabel,
    onValueChange = { v -> onUpdateStyle { it.copy(gradeLabel = v.take(16)) } },
    label = { Text("Подпись класса на виджете") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )

  Text("Режим таймера", style = MaterialTheme.typography.titleMedium)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    CountdownFocus.entries.forEach { focus ->
      val selected = style.countdownFocus == focus
      Surface(
        onClick = { onUpdateStyle { it.copy(countdownFocus = focus) } },
        shape = RoundedCornerShape(12.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border =
          if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
          else null,
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
          Text(focus.displayName, style = MaterialTheme.typography.labelLarge)
          Text(
            focus.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  ToggleOptionRow("Показывать номер кабинета", style.showRoomNumber) { checked ->
    onUpdateStyle { it.copy(showRoomNumber = checked) }
  }
}

@Composable
private fun ToggleOptionRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.bodyMedium)
      Text(
        valueText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
    }
    Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
  }
}

@Composable
private fun ColorSwatchWithRgbRow(
  title: String,
  colors: List<Long>,
  selectedColor: Long,
  onSelect: (Long) -> Unit,
  onOpenRgb: () -> Unit,
) {
  val cInt = selectedColor.toInt()
  val rgbText =
    "RGB(${AndroidColor.red(cInt)}, ${AndroidColor.green(cInt)}, ${AndroidColor.blue(cInt)})"

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(title, style = MaterialTheme.typography.bodyMedium)
      Text(
        text = rgbText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Prominent RGB Palette Button
      Surface(
        onClick = onOpenRgb,
        shape = CircleShape,
        color = Color(selectedColor),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("open_rgb_${title.hashCode()}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val lum =
            (Color(selectedColor).red * 0.299f +
              Color(selectedColor).green * 0.587f +
              Color(selectedColor).blue * 0.114f)
          val fg = if (lum > 0.6f) Color.Black else Color.White
          Icon(
            imageVector = Icons.Rounded.Colorize,
            contentDescription = "Открыть RGB палитру",
            tint = fg,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "RGB",
            style = MaterialTheme.typography.labelLarge,
            color = fg,
          )
        }
      }

      colors.forEach { colorHex ->
        val isSelected = selectedColor == colorHex
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(Color(colorHex))
              .border(
                width = if (isSelected) 3.dp else 1.5.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = CircleShape,
              )
              .clickable { onSelect(colorHex) },
          contentAlignment = Alignment.Center,
        ) {
          if (isSelected) {
            val lum =
              (Color(colorHex).red * 0.299f +
                Color(colorHex).green * 0.587f +
                Color(colorHex).blue * 0.114f)
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = if (lum > 0.6f) Color.Black else Color.White,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }
    }
  }
}

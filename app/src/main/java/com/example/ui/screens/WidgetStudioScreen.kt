package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.WidgetPreset
import com.example.data.model.WidgetPresets
import com.example.data.model.WidgetStyleConfig
import com.example.domain.ScheduleStatus
import com.example.ui.PreviewSizeMode
import com.example.ui.PreviewTimeMode
import com.example.ui.components.LiveWidgetPreviewStage
import kotlin.math.roundToInt

private val bgPalette =
  listOf(
    0xFF131826L,
    0xFF0F172AL,
    0xFF09090BL,
    0xFF1E1B4BL,
    0xFF064E3BL,
    0xFF4C1D95L,
    0xFF831843L,
    0xFF7C2D12L,
    0xFFFDFBF7L,
    0xFFE2E8F0L,
  )

private val accentPalette =
  listOf(
    0xFF10B981L,
    0xFF38BDF8L,
    0xFFF59E0BL,
    0xFFA3E635L,
    0xFFF472B6L,
    0xFFA78BFAL,
    0xFFFB7185L,
    0xFFFDE047L,
    0xFF059669L,
    0xFF2563EBL,
  )

private val borderPalette =
  listOf(
    0xFF334155L,
    0xFF94A3B8L,
    0x99FFFFFFL,
    0xFF10B981L,
    0xFF38BDF8L,
    0xFFA3E635L,
    0xFFF59E0BL,
    0xFFF472B6L,
    0xFF0F172AL,
  )

private val textPalette =
  listOf(
    0xFFF8FAFCL,
    0xFFFFFFFFL,
    0xFFE2E8F0L,
    0xFF0F172AL,
    0xFF1E293BL,
  )

@Composable
fun WidgetStudioScreen(
  style: WidgetStyleConfig,
  previewStatus: ScheduleStatus,
  previewSize: PreviewSizeMode,
  previewTimeMode: PreviewTimeMode,
  onSelectPreviewSize: (PreviewSizeMode) -> Unit,
  onSelectPreviewTimeMode: (PreviewTimeMode) -> Unit,
  onApplyPreset: (WidgetPreset) -> Unit,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
  onPinWidgetClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeSection by remember { mutableIntStateOf(0) }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Header + Pin Widget Button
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
      Spacer(Modifier.width(8.dp))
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
        Spacer(Modifier.width(6.dp))
        Text("На экран")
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

      // Preview Size & Simulation Controls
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

    // Customization Category Tabs
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StudioSectionTab("Форма и края", Icons.Rounded.RoundedCorner, activeSection == 0) {
        activeSection = 0
      }
      StudioSectionTab("Обводка", Icons.Rounded.BorderStyle, activeSection == 1) {
        activeSection = 1
      }
      StudioSectionTab("Цвета и фон", Icons.Rounded.Palette, activeSection == 2) {
        activeSection = 2
      }
      StudioSectionTab("Элементы", Icons.Rounded.Tune, activeSection == 3) {
        activeSection = 3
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
          0 -> ShapeAndEdgesSection(style = style, onUpdateStyle = onUpdateStyle)
          1 -> BorderSection(style = style, onUpdateStyle = onUpdateStyle)
          2 -> ColorsAndBackgroundSection(style = style, onUpdateStyle = onUpdateStyle)
          3 -> ContentOptionsSection(style = style, onUpdateStyle = onUpdateStyle)
        }
      }
    }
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

  ColorSwatchRow(
    title = "Цвет обводки",
    colors = borderPalette,
    selectedColor = style.borderColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", borderColor = col) } },
  )
}

@Composable
private fun ColorsAndBackgroundSection(
  style: WidgetStyleConfig,
  onUpdateStyle: ((WidgetStyleConfig) -> WidgetStyleConfig) -> Unit,
) {
  ColorSwatchRow(
    title = "Основной цвет фона",
    colors = bgPalette,
    selectedColor = style.backgroundColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", backgroundColor = col) } },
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
    ColorSwatchRow(
      title = "Второй цвет градиента",
      colors = bgPalette,
      selectedColor = style.secondaryColor,
      onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", secondaryColor = col) } },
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

  ColorSwatchRow(
    title = "Акцент (урок и таймер)",
    colors = accentPalette,
    selectedColor = style.accentColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", accentColor = col) } },
  )

  ColorSwatchRow(
    title = "Акцент перемены",
    colors = accentPalette,
    selectedColor = style.breakAccentColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", breakAccentColor = col) } },
  )

  ColorSwatchRow(
    title = "Цвет текста",
    colors = textPalette,
    selectedColor = style.textColor,
    onSelect = { col -> onUpdateStyle { it.copy(presetId = "custom", textColor = col) } },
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

  ToggleOptionRow("Показывать прогресс-бар", style.showProgressBar) { checked ->
    onUpdateStyle { it.copy(showProgressBar = checked) }
  }
  ToggleOptionRow("Показывать следующий урок", style.showNextLesson) { checked ->
    onUpdateStyle { it.copy(showNextLesson = checked) }
  }
  ToggleOptionRow("Показывать номер кабинета", style.showRoomNumber) { checked ->
    onUpdateStyle { it.copy(showRoomNumber = checked) }
  }
  ToggleOptionRow("Список уроков при увеличении", style.showUpcomingList) { checked ->
    onUpdateStyle { it.copy(showUpcomingList = checked) }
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
private fun ColorSwatchRow(
  title: String,
  colors: List<Long>,
  selectedColor: Long,
  onSelect: (Long) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.bodyMedium)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      colors.forEach { colorHex ->
        val isSelected = selectedColor == colorHex
        Box(
          modifier =
            Modifier.size(36.dp)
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
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

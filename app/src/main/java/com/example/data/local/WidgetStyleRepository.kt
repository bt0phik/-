package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BlockAlignment
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.DefaultBlockOrder
import com.example.data.model.WidgetBlockType
import com.example.data.model.WidgetStyleConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetDataStore by preferencesDataStore(name = "widget_style_prefs")

class WidgetStyleRepository(private val context: Context) {

  private object Keys {
    val PRESET_ID = stringPreferencesKey("preset_id")
    val BG_COLOR = longPreferencesKey("bg_color")
    val SECONDARY_COLOR = longPreferencesKey("secondary_color")
    val USE_GRADIENT = booleanPreferencesKey("use_gradient")
    val GRADIENT_ANGLE = intPreferencesKey("gradient_angle")
    val OPACITY = floatPreferencesKey("opacity")
    val ACCENT_COLOR = longPreferencesKey("accent_color")
    val BREAK_ACCENT_COLOR = longPreferencesKey("break_accent_color")
    val TEXT_COLOR = longPreferencesKey("text_color")
    val CORNER_STYLE = stringPreferencesKey("corner_style")
    val CORNER_RADIUS = floatPreferencesKey("corner_radius")
    val BORDER_WIDTH = floatPreferencesKey("border_width")
    val BORDER_COLOR = longPreferencesKey("border_color")
    val BORDER_STYLE = stringPreferencesKey("border_style")
    val CONTENT_PADDING = floatPreferencesKey("content_padding")
    val SHOW_PROGRESS = booleanPreferencesKey("show_progress")
    val SHOW_NEXT = booleanPreferencesKey("show_next")
    val SHOW_ROOM = booleanPreferencesKey("show_room")
    val SHOW_UPCOMING = booleanPreferencesKey("show_upcoming")
    val COUNTDOWN_FOCUS = stringPreferencesKey("countdown_focus")
    val GRADE_LABEL = stringPreferencesKey("grade_label")
    val BLOCK_ORDER = stringPreferencesKey("block_order")
    val HIDDEN_BLOCKS = stringPreferencesKey("hidden_blocks")
    val CONTENT_ALIGNMENT = stringPreferencesKey("content_alignment")
    val TEXT_SCALE = floatPreferencesKey("text_scale")
    val BLOCK_SPACING = floatPreferencesKey("block_spacing")
    val MOYA_SHKOLA_CONNECTED_NOTE = stringPreferencesKey("moya_shkola_note")
  }

  val styleFlow: Flow<WidgetStyleConfig> =
    context.widgetDataStore.data.map { prefs ->
      val defaults = WidgetStyleConfig()
      val parsedOrder =
        prefs[Keys.BLOCK_ORDER]
          ?.split(",")
          ?.mapNotNull { name -> runCatching { WidgetBlockType.valueOf(name) }.getOrNull() }
          ?.distinct()
          ?.let { existing ->
            val missing = DefaultBlockOrder.filterNot { it in existing }
            (existing + missing).ifEmpty { DefaultBlockOrder }
          } ?: defaults.blockOrder

      val parsedHidden =
        prefs[Keys.HIDDEN_BLOCKS]
          ?.split(",")
          ?.filter { it.isNotBlank() }
          ?.mapNotNull { name -> runCatching { WidgetBlockType.valueOf(name) }.getOrNull() }
          ?.toSet() ?: defaults.hiddenBlocks

      WidgetStyleConfig(
        presetId = prefs[Keys.PRESET_ID] ?: defaults.presetId,
        backgroundColor = prefs[Keys.BG_COLOR] ?: defaults.backgroundColor,
        secondaryColor = prefs[Keys.SECONDARY_COLOR] ?: defaults.secondaryColor,
        useGradient = prefs[Keys.USE_GRADIENT] ?: defaults.useGradient,
        gradientAngleDeg = prefs[Keys.GRADIENT_ANGLE] ?: defaults.gradientAngleDeg,
        opacity = prefs[Keys.OPACITY] ?: defaults.opacity,
        accentColor = prefs[Keys.ACCENT_COLOR] ?: defaults.accentColor,
        breakAccentColor = prefs[Keys.BREAK_ACCENT_COLOR] ?: defaults.breakAccentColor,
        textColor = prefs[Keys.TEXT_COLOR] ?: defaults.textColor,
        cornerStyle =
          prefs[Keys.CORNER_STYLE]?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
            ?: defaults.cornerStyle,
        cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: defaults.cornerRadiusDp,
        borderWidthDp = prefs[Keys.BORDER_WIDTH] ?: defaults.borderWidthDp,
        borderColor = prefs[Keys.BORDER_COLOR] ?: defaults.borderColor,
        borderStyle =
          prefs[Keys.BORDER_STYLE]?.let { runCatching { BorderStyle.valueOf(it) }.getOrNull() }
            ?: defaults.borderStyle,
        contentPaddingDp = prefs[Keys.CONTENT_PADDING] ?: defaults.contentPaddingDp,
        showProgressBar = prefs[Keys.SHOW_PROGRESS] ?: defaults.showProgressBar,
        showNextLesson = prefs[Keys.SHOW_NEXT] ?: defaults.showNextLesson,
        showRoomNumber = prefs[Keys.SHOW_ROOM] ?: defaults.showRoomNumber,
        showUpcomingList = prefs[Keys.SHOW_UPCOMING] ?: defaults.showUpcomingList,
        countdownFocus =
          prefs[Keys.COUNTDOWN_FOCUS]?.let {
            runCatching { CountdownFocus.valueOf(it) }.getOrNull()
          } ?: defaults.countdownFocus,
        gradeLabel = prefs[Keys.GRADE_LABEL] ?: defaults.gradeLabel,
        blockOrder = parsedOrder,
        hiddenBlocks = parsedHidden,
        contentAlignment =
          prefs[Keys.CONTENT_ALIGNMENT]?.let {
            runCatching { BlockAlignment.valueOf(it) }.getOrNull()
          } ?: defaults.contentAlignment,
        textScale = prefs[Keys.TEXT_SCALE] ?: defaults.textScale,
        blockSpacingDp = prefs[Keys.BLOCK_SPACING] ?: defaults.blockSpacingDp,
      )
    }

  val lastImportInfoFlow: Flow<String> =
    context.widgetDataStore.data.map { it[Keys.MOYA_SHKOLA_CONNECTED_NOTE] ?: "" }

  suspend fun getStyleSync(): WidgetStyleConfig = styleFlow.first()

  suspend fun saveStyle(config: WidgetStyleConfig) {
    context.widgetDataStore.edit { prefs ->
      prefs[Keys.PRESET_ID] = config.presetId
      prefs[Keys.BG_COLOR] = config.backgroundColor
      prefs[Keys.SECONDARY_COLOR] = config.secondaryColor
      prefs[Keys.USE_GRADIENT] = config.useGradient
      prefs[Keys.GRADIENT_ANGLE] = config.gradientAngleDeg
      prefs[Keys.OPACITY] = config.opacity
      prefs[Keys.ACCENT_COLOR] = config.accentColor
      prefs[Keys.BREAK_ACCENT_COLOR] = config.breakAccentColor
      prefs[Keys.TEXT_COLOR] = config.textColor
      prefs[Keys.CORNER_STYLE] = config.cornerStyle.name
      prefs[Keys.CORNER_RADIUS] = config.cornerRadiusDp
      prefs[Keys.BORDER_WIDTH] = config.borderWidthDp
      prefs[Keys.BORDER_COLOR] = config.borderColor
      prefs[Keys.BORDER_STYLE] = config.borderStyle.name
      prefs[Keys.CONTENT_PADDING] = config.contentPaddingDp
      prefs[Keys.SHOW_PROGRESS] = config.showProgressBar
      prefs[Keys.SHOW_NEXT] = config.showNextLesson
      prefs[Keys.SHOW_ROOM] = config.showRoomNumber
      prefs[Keys.SHOW_UPCOMING] = config.showUpcomingList
      prefs[Keys.COUNTDOWN_FOCUS] = config.countdownFocus.name
      prefs[Keys.GRADE_LABEL] = config.gradeLabel
      prefs[Keys.BLOCK_ORDER] = config.blockOrder.joinToString(",") { it.name }
      prefs[Keys.HIDDEN_BLOCKS] = config.hiddenBlocks.joinToString(",") { it.name }
      prefs[Keys.CONTENT_ALIGNMENT] = config.contentAlignment.name
      prefs[Keys.TEXT_SCALE] = config.textScale
      prefs[Keys.BLOCK_SPACING] = config.blockSpacingDp
    }
  }

  suspend fun saveImportNote(note: String) {
    context.widgetDataStore.edit { prefs -> prefs[Keys.MOYA_SHKOLA_CONNECTED_NOTE] = note }
  }
}

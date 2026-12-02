package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val quickRgbSwatches =
  listOf(
    0xFFFFFFFFL,
    0xFF0F172AL,
    0xFF10B981L,
    0xFF38BDF8L,
    0xFFF59E0BL,
    0xFFEF4444L,
    0xFFA855F7L,
    0xFFEC4899L,
    0xFFA3E635L,
    0xFFFDE047L,
  )

@Composable
fun RgbColorPickerDialog(
  title: String,
  initialColorArgb: Long,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val initInt = initialColorArgb.toInt()
  val initialHsv =
    remember(initialColorArgb) {
      FloatArray(3).also { AndroidColor.colorToHSV(initInt, it) }
    }

  var red by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.red(initInt)) }
  var green by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.green(initInt)) }
  var blue by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.blue(initInt)) }
  var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0]) }
  var sat by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1]) }
  var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2]) }
  var hexInput by remember(initialColorArgb) {
    mutableStateOf("%02X%02X%02X".format(red, green, blue))
  }

  fun syncFromRgb(r: Int, g: Int, b: Int) {
    red = r.coerceIn(0, 255)
    green = g.coerceIn(0, 255)
    blue = b.coerceIn(0, 255)
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(red, green, blue, hsv)
    hue = hsv[0]
    sat = hsv[1]
    value = hsv[2]
    hexInput = "%02X%02X%02X".format(red, green, blue)
  }

  fun syncFromHsv(h: Float, s: Float, v: Float) {
    hue = h.coerceIn(0f, 360f)
    sat = s.coerceIn(0f, 1f)
    value = v.coerceIn(0f, 1f)
    val c = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    red = AndroidColor.red(c)
    green = AndroidColor.green(c)
    blue = AndroidColor.blue(c)
    hexInput = "%02X%02X%02X".format(red, green, blue)
  }

  val currentColorInt = AndroidColor.argb(255, red, green, blue)
  val currentColorLong = currentColorInt.toLong() and 0xFFFFFFFFL

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Preview strip + HEX code
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(54.dp),
            color = Color(currentColorInt),
          ) {}
          OutlinedTextField(
            value = hexInput,
            onValueChange = { raw ->
              val cleaned =
                raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
              hexInput = cleaned
              if (cleaned.length == 6) {
                val parsed = cleaned.toIntOrNull(16)
                if (parsed != null) {
                  val r = (parsed shr 16) and 0xFF
                  val g = (parsed shr 8) and 0xFF
                  val b = parsed and 0xFF
                  red = r
                  green = g
                  blue = b
                  val hsv = FloatArray(3)
                  AndroidColor.RGBToHSV(r, g, b, hsv)
                  hue = hsv[0]
                  sat = hsv[1]
                  value = hsv[2]
                }
              }
            },
            prefix = { Text("#") },
            label = { Text("HEX код") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("rgb_hex_input"),
          )
        }

        // 2D Saturation / Brightness square
        val pureHueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(145.dp)
              .clip(RoundedCornerShape(14.dp))
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  val newS = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val newV = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                  syncFromHsv(hue, newS, newV)
                }
              }
              .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                  change.consume()
                  val newS = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val newV = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                  syncFromHsv(hue, newS, newV)
                }
              }
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
            drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val cx = sat * size.width
            val cy = (1f - value) * size.height
            drawCircle(
              color = Color.White,
              radius = 9.dp.toPx(),
              center = Offset(cx, cy),
              style = Stroke(width = 2.5.dp.toPx()),
            )
            drawCircle(
              color = Color.Black.copy(alpha = 0.55f),
              radius = 11.dp.toPx(),
              center = Offset(cx, cy),
              style = Stroke(width = 1.dp.toPx()),
            )
          }
        }

        // Hue Spectrum Bar
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(26.dp)
              .clip(CircleShape)
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  val newH = ((offset.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                  syncFromHsv(newH, sat, value)
                }
              }
              .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                  change.consume()
                  val newH = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                  syncFromHsv(newH, sat, value)
                }
              }
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val rainbow =
              listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red,
              )
            drawRect(brush = Brush.horizontalGradient(rainbow))
            val hx = (hue / 360f) * size.width
            drawCircle(
              color = Color.White,
              radius = size.height * 0.42f,
              center = Offset(hx, size.height / 2f),
              style = Stroke(width = 3.dp.toPx()),
            )
          }
        }

        // RGB Sliders (0..255)
        RgbChannelSlider(
          label = "R",
          value = red,
          trackColor = Color(0xFFEF4444),
          onValueChange = { r -> syncFromRgb(r, green, blue) },
        )
        RgbChannelSlider(
          label = "G",
          value = green,
          trackColor = Color(0xFF10B981),
          onValueChange = { g -> syncFromRgb(red, g, blue) },
        )
        RgbChannelSlider(
          label = "B",
          value = blue,
          trackColor = Color(0xFF3B82F6),
          onValueChange = { b -> syncFromRgb(red, green, b) },
        )

        // Quick swatches
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickRgbSwatches.forEach { sw ->
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(Color(sw))
                  .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                  .clickable {
                    val i = sw.toInt()
                    syncFromRgb(AndroidColor.red(i), AndroidColor.green(i), AndroidColor.blue(i))
                  }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(currentColorLong) },
        modifier = Modifier.testTag("rgb_confirm_button"),
      ) {
        Text("Применить")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена") }
    },
  )
}

@Composable
private fun RgbChannelSlider(
  label: String,
  value: Int,
  trackColor: Color,
  onValueChange: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = trackColor,
      modifier = Modifier.width(16.dp),
    )
    Slider(
      value = value.toFloat(),
      onValueChange = { onValueChange(it.roundToInt()) },
      valueRange = 0f..255f,
      colors =
        SliderDefaults.colors(
          thumbColor = trackColor,
          activeTrackColor = trackColor,
        ),
      modifier = Modifier.weight(1f).height(28.dp),
    )
    Text(
      text = value.toString().padStart(3, ' '),
      style = MaterialTheme.typography.labelMedium,
      modifier = Modifier.width(30.dp),
    )
  }
}

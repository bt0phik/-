package com.example.domain

import com.example.data.local.BellSlotEntity
import com.example.data.local.LessonEntity
import com.example.data.model.BlockAlignment
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.CountdownFocus
import com.example.data.model.DefaultBlockOrder
import com.example.data.model.WidgetBlockType
import com.example.data.model.WidgetStyleConfig
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import org.json.JSONArray
import org.json.JSONObject

data class SharedConfigBundle(
  val style: WidgetStyleConfig,
  val bells: List<BellSlotEntity>,
  val lessons: List<LessonEntity>,
)

object SettingsShareCodec {
  private const val PREFIX = "URW1:"

  fun encode(
    style: WidgetStyleConfig,
    bells: List<BellSlotEntity>,
    lessons: List<LessonEntity>,
  ): String {
    val root = JSONObject()
    root.put("v", 1)

    val s = JSONObject()
    s.put("presetId", style.presetId)
    s.put("bg", style.backgroundColor)
    s.put("sec", style.secondaryColor)
    s.put("grad", style.useGradient)
    s.put("ang", style.gradientAngleDeg)
    s.put("op", style.opacity.toDouble())
    s.put("acc", style.accentColor)
    s.put("brk", style.breakAccentColor)
    s.put("txt", style.textColor)
    s.put("cs", style.cornerStyle.name)
    s.put("cr", style.cornerRadiusDp.toDouble())
    s.put("bw", style.borderWidthDp.toDouble())
    s.put("bc", style.borderColor)
    s.put("bs", style.borderStyle.name)
    s.put("pad", style.contentPaddingDp.toDouble())
    s.put("sp", style.showProgressBar)
    s.put("sn", style.showNextLesson)
    s.put("sr", style.showRoomNumber)
    s.put("su", style.showUpcomingList)
    s.put("cf", style.countdownFocus.name)
    s.put("gl", style.gradeLabel)
    s.put("al", style.contentAlignment.name)
    s.put("ts", style.textScale.toDouble())
    s.put("bsp", style.blockSpacingDp.toDouble())

    val boArr = JSONArray()
    style.blockOrder.forEach { boArr.put(it.name) }
    s.put("bo", boArr)

    val hbArr = JSONArray()
    style.hiddenBlocks.forEach { hbArr.put(it.name) }
    s.put("hb", hbArr)
    root.put("style", s)

    val bellsArr = JSONArray()
    bells.sortedBy { it.lessonNumber }.forEach { b ->
      val o = JSONObject()
      o.put("n", b.lessonNumber)
      o.put("sh", b.startHour)
      o.put("sm", b.startMinute)
      o.put("ss", b.startSecond)
      o.put("eh", b.endHour)
      o.put("em", b.endMinute)
      o.put("es", b.endSecond)
      bellsArr.put(o)
    }
    root.put("bells", bellsArr)

    val lessonsArr = JSONArray()
    lessons.sortedWith(compareBy({ it.dayOfWeek }, { it.lessonNumber })).forEach { l ->
      val o = JSONObject()
      o.put("d", l.dayOfWeek)
      o.put("n", l.lessonNumber)
      o.put("s", l.subject)
      if (l.room.isNotBlank()) o.put("r", l.room)
      if (l.teacher.isNotBlank()) o.put("t", l.teacher)
      lessonsArr.put(o)
    }
    root.put("lessons", lessonsArr)

    val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
    val compressed = compress(jsonBytes)
    val encoded = encodeBase64Url(compressed)
    return PREFIX + encoded
  }

  fun decode(rawCode: String): Result<SharedConfigBundle> = runCatching {
    val clean = rawCode.trim().replace(Regex("""\s+"""), "")
    require(clean.startsWith(PREFIX)) { "Код должен начинаться с $PREFIX" }
    val payload = clean.removePrefix(PREFIX)
    val compressed = decodeBase64Url(payload)
    val jsonStr = decompress(compressed).toString(Charsets.UTF_8)
    val root = JSONObject(jsonStr)

    val defaults = WidgetStyleConfig()
    val s = root.getJSONObject("style")

    val blockOrder = buildList {
      val arr = s.optJSONArray("bo")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          runCatching { WidgetBlockType.valueOf(arr.getString(i)) }.getOrNull()?.let {
            if (it !in this) add(it)
          }
        }
      }
      DefaultBlockOrder.forEach { if (it !in this) add(it) }
    }

    val hiddenBlocks = buildSet {
      val arr = s.optJSONArray("hb")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          runCatching { WidgetBlockType.valueOf(arr.getString(i)) }.getOrNull()?.let { add(it) }
        }
      }
    }

    val style =
      WidgetStyleConfig(
        presetId = s.optString("presetId", defaults.presetId),
        backgroundColor = s.optLong("bg", defaults.backgroundColor),
        secondaryColor = s.optLong("sec", defaults.secondaryColor),
        useGradient = s.optBoolean("grad", defaults.useGradient),
        gradientAngleDeg = s.optInt("ang", defaults.gradientAngleDeg),
        opacity = s.optDouble("op", defaults.opacity.toDouble()).toFloat().coerceIn(0.25f, 1f),
        accentColor = s.optLong("acc", defaults.accentColor),
        breakAccentColor = s.optLong("brk", defaults.breakAccentColor),
        textColor = s.optLong("txt", defaults.textColor),
        cornerStyle =
          runCatching { CornerStyle.valueOf(s.optString("cs")) }.getOrDefault(defaults.cornerStyle),
        cornerRadiusDp = s.optDouble("cr", defaults.cornerRadiusDp.toDouble()).toFloat(),
        borderWidthDp = s.optDouble("bw", defaults.borderWidthDp.toDouble()).toFloat(),
        borderColor = s.optLong("bc", defaults.borderColor),
        borderStyle =
          runCatching { BorderStyle.valueOf(s.optString("bs")) }.getOrDefault(defaults.borderStyle),
        contentPaddingDp = s.optDouble("pad", defaults.contentPaddingDp.toDouble()).toFloat(),
        showProgressBar = s.optBoolean("sp", defaults.showProgressBar),
        showNextLesson = s.optBoolean("sn", defaults.showNextLesson),
        showRoomNumber = s.optBoolean("sr", defaults.showRoomNumber),
        showUpcomingList = s.optBoolean("su", defaults.showUpcomingList),
        countdownFocus =
          runCatching { CountdownFocus.valueOf(s.optString("cf")) }
            .getOrDefault(defaults.countdownFocus),
        gradeLabel = s.optString("gl", defaults.gradeLabel),
        blockOrder = blockOrder,
        hiddenBlocks = hiddenBlocks,
        contentAlignment =
          runCatching { BlockAlignment.valueOf(s.optString("al")) }
            .getOrDefault(defaults.contentAlignment),
        textScale = s.optDouble("ts", defaults.textScale.toDouble()).toFloat().coerceIn(0.8f, 1.35f),
        blockSpacingDp =
          s.optDouble("bsp", defaults.blockSpacingDp.toDouble()).toFloat().coerceIn(2f, 16f),
      )

    val bells = buildList {
      val arr = root.optJSONArray("bells")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            BellSlotEntity(
              lessonNumber = o.getInt("n").coerceIn(1, 10),
              startHour = o.getInt("sh").coerceIn(0, 23),
              startMinute = o.getInt("sm").coerceIn(0, 59),
              startSecond = o.optInt("ss", 0).coerceIn(0, 59),
              endHour = o.getInt("eh").coerceIn(0, 23),
              endMinute = o.getInt("em").coerceIn(0, 59),
              endSecond = o.optInt("es", 0).coerceIn(0, 59),
            )
          )
        }
      }
    }

    val lessons = buildList {
      val arr = root.optJSONArray("lessons")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val subj = o.optString("s").trim()
          if (subj.isNotEmpty()) {
            add(
              LessonEntity(
                dayOfWeek = o.getInt("d").coerceIn(1, 7),
                lessonNumber = o.getInt("n").coerceIn(1, 10),
                subject = subj,
                room = o.optString("r", ""),
                teacher = o.optString("t", ""),
              )
            )
          }
        }
      }
    }

    SharedConfigBundle(style = style, bells = bells, lessons = lessons)
  }

  private fun compress(data: ByteArray): ByteArray {
    val deflater = Deflater(Deflater.BEST_COMPRESSION)
    deflater.setInput(data)
    deflater.finish()
    val out = ByteArrayOutputStream(data.size)
    val buf = ByteArray(1024)
    while (!deflater.finished()) {
      val count = deflater.deflate(buf)
      out.write(buf, 0, count)
    }
    deflater.end()
    return out.toByteArray()
  }

  private fun decompress(data: ByteArray): ByteArray {
    val inflater = Inflater()
    inflater.setInput(data)
    val out = ByteArrayOutputStream(data.size * 2)
    val buf = ByteArray(1024)
    while (!inflater.finished()) {
      val count = inflater.inflate(buf)
      if (count == 0 && inflater.needsInput()) break
      out.write(buf, 0, count)
    }
    inflater.end()
    return out.toByteArray()
  }

  private val base64UrlChars =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

  private fun encodeBase64Url(input: ByteArray): String {
    val sb = StringBuilder((input.size * 4 + 2) / 3)
    var i = 0
    while (i < input.size) {
      val b0 = input[i++].toInt() and 0xFF
      val hasB1 = i < input.size
      val b1 = if (hasB1) input[i++].toInt() and 0xFF else 0
      val hasB2 = i < input.size
      val b2 = if (hasB2) input[i++].toInt() and 0xFF else 0

      val triple = (b0 shl 16) or (b1 shl 8) or b2
      sb.append(base64UrlChars[(triple shr 18) and 0x3F])
      sb.append(base64UrlChars[(triple shr 12) and 0x3F])
      if (hasB1) sb.append(base64UrlChars[(triple shr 6) and 0x3F])
      if (hasB2) sb.append(base64UrlChars[triple and 0x3F])
    }
    return sb.toString()
  }

  private fun decodeBase64Url(input: String): ByteArray {
    val clean = input.trimEnd('=')
    val out = ByteArrayOutputStream((clean.length * 3) / 4 + 2)
    var acc = 0
    var bits = 0
    for (ch in clean) {
      val v =
        when (ch) {
          in 'A'..'Z' -> ch - 'A'
          in 'a'..'z' -> ch - 'a' + 26
          in '0'..'9' -> ch - '0' + 52
          '-', '+' -> 62
          '_', '/' -> 63
          else -> throw IllegalArgumentException("Недопустимый символ в коде")
        }
      acc = (acc shl 6) or v
      bits += 6
      if (bits >= 8) {
        bits -= 8
        out.write((acc shr bits) and 0xFF)
      }
    }
    return out.toByteArray()
  }
}

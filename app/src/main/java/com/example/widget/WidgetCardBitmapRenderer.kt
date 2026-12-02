package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.BorderStyle
import com.example.data.model.CornerStyle
import com.example.data.model.WidgetStyleConfig
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object WidgetCardBitmapRenderer {

  fun renderCardBitmap(
    context: Context,
    style: WidgetStyleConfig,
    widthDp: Int,
    heightDp: Int,
  ): Bitmap {
    val safeWdp = widthDp.coerceIn(100, 620)
    val safeHdp = heightDp.coerceIn(50, 620)
    val density = context.resources.displayMetrics.density.coerceIn(1f, 2.2f)

    var pxW = (safeWdp * density).roundToInt().coerceAtLeast(120)
    var pxH = (safeHdp * density).roundToInt().coerceAtLeast(60)
    val maxSide = max(pxW, pxH)
    if (maxSide > 640) {
      val factor = 640f / maxSide.toFloat()
      pxW = (pxW * factor).roundToInt().coerceAtLeast(80)
      pxH = (pxH * factor).roundToInt().coerceAtLeast(40)
    }

    val effectiveScale = pxW.toFloat() / safeWdp.toFloat()
    val bitmap = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val borderPx = (style.borderWidthDp * effectiveScale).coerceIn(0f, 18f)
    val glowPad = if (style.borderStyle == BorderStyle.GLOW && borderPx > 0f) borderPx * 1.4f else 0f
    val inset = (borderPx / 2f) + glowPad + 1f
    val rect = RectF(inset, inset, pxW - inset, pxH - inset)

    val radiusPx =
      when (style.cornerStyle) {
        CornerStyle.SHARP -> 4f * effectiveScale
        CornerStyle.SOFT -> style.cornerRadiusDp.coerceIn(6f, 20f) * effectiveScale
        CornerStyle.ROUNDED -> style.cornerRadiusDp.coerceIn(10f, 36f) * effectiveScale
        CornerStyle.PILL -> min(rect.width(), rect.height()) / 2f
        CornerStyle.CUT -> style.cornerRadiusDp.coerceIn(8f, 30f) * effectiveScale
      }.coerceAtMost(min(rect.width(), rect.height()) / 2f)

    val cardPath = buildCardPath(rect, radiusPx, style.cornerStyle)

    // Fill Paint
    val alphaInt = (style.opacity.coerceIn(0.25f, 1f) * 255f).roundToInt()
    val primaryCol = applyAlpha(style.backgroundColor.toInt(), alphaInt)
    val secondaryCol = applyAlpha(style.secondaryColor.toInt(), alphaInt)

    val fillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.FILL
        if (style.useGradient) {
          val rad = Math.toRadians(style.gradientAngleDeg.toDouble())
          val cx = rect.centerX()
          val cy = rect.centerY()
          val dx = (cos(rad) * rect.width() / 2.0).toFloat()
          val dy = (sin(rad) * rect.height() / 2.0).toFloat()
          shader =
            LinearGradient(
              cx - dx,
              cy - dy,
              cx + dx,
              cy + dy,
              primaryCol,
              secondaryCol,
              Shader.TileMode.CLAMP,
            )
        } else {
          color = primaryCol
        }
      }
    canvas.drawPath(cardPath, fillPaint)

    // Border / Stroke
    if (borderPx > 0.2f) {
      val bColor = style.borderColor.toInt()
      if (style.borderStyle == BorderStyle.GLOW) {
        val glowPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = borderPx * 2.2f
            color = applyAlpha(bColor, 95)
          }
        canvas.drawPath(cardPath, glowPaint)
      }

      val strokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          this.style = Paint.Style.STROKE
          strokeWidth = borderPx
          color = bColor
          if (style.borderStyle == BorderStyle.DASHED) {
            val dash = max(12f, 8f * effectiveScale)
            val gap = max(7f, 5f * effectiveScale)
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
          }
        }
      canvas.drawPath(cardPath, strokePaint)

      if (style.borderStyle == BorderStyle.DOUBLE) {
        val innerInset = inset + borderPx * 1.8f
        if (rect.width() > innerInset * 2 && rect.height() > innerInset * 2) {
          val innerRect =
            RectF(innerInset, innerInset, pxW - innerInset, pxH - innerInset)
          val innerRadius = max(2f, radiusPx - borderPx * 1.8f)
          val innerPath = buildCardPath(innerRect, innerRadius, style.cornerStyle)
          val innerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              this.style = Paint.Style.STROKE
              strokeWidth = max(1f, borderPx * 0.55f)
              color = applyAlpha(bColor, 180)
            }
          canvas.drawPath(innerPath, innerPaint)
        }
      }
    }

    return bitmap
  }

  fun renderProgressBitmap(
    progress: Float,
    trackColor: Int,
    fillColor: Int,
  ): Bitmap {
    val w = 320
    val h = 14
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = h / 2f

    val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = trackColor
      }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, trackPaint)

    val clamped = progress.coerceIn(0f, 1f)
    if (clamped > 0.01f) {
      val fillW = max(h.toFloat(), w * clamped)
      val fillPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.FILL
          color = fillColor
        }
      canvas.drawRoundRect(0f, 0f, fillW, h.toFloat(), radius, radius, fillPaint)
    }

    return bitmap
  }

  private fun buildCardPath(rect: RectF, radius: Float, cornerStyle: CornerStyle): Path {
    val path = Path()
    if (cornerStyle == CornerStyle.CUT) {
      val c = radius.coerceAtMost(min(rect.width(), rect.height()) / 2.2f)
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
      path.addRoundRect(rect, radius, radius, Path.Direction.CW)
    }
    return path
  }

  fun applyAlpha(color: Int, alpha255: Int): Int {
    val a = (Color.alpha(color) * alpha255 / 255).coerceIn(0, 255)
    return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
  }
}

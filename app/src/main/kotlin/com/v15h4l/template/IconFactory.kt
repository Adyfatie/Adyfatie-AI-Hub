package com.v15h4l.template

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

object IconFactory {

    fun create(
        res: Resources,
        type: String,
        color1: String,
        color2: String,
        sizePx: Int,
        fontBold: Typeface
    ): Drawable {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val c1 = Color.parseColor(color1)
        val c2 = Color.parseColor(color2)
        p.shader = LinearGradient(0f, 0f, s, s, c1, c2, Shader.TileMode.CLAMP)

        when (type) {
            "clapper" -> {
                c.drawRoundRect(RectF(s * 0.12f, s * 0.32f, s * 0.88f, s * 0.86f), s * 0.14f, s * 0.14f, p)
                c.drawRoundRect(RectF(s * 0.12f, s * 0.14f, s * 0.88f, s * 0.28f), s * 0.08f, s * 0.08f, p)
                p.shader = null
                p.color = Color.WHITE
                val tri = Path().apply {
                    moveTo(s * 0.42f, s * 0.46f)
                    lineTo(s * 0.66f, s * 0.59f)
                    lineTo(s * 0.42f, s * 0.72f)
                    close()
                }
                c.drawPath(tri, p)
            }
            "home" -> {
                val roof = Path().apply {
                    moveTo(s * 0.5f, s * 0.15f); lineTo(s * 0.86f, s * 0.48f); lineTo(s * 0.76f, s * 0.48f)
                    lineTo(s * 0.76f, s * 0.84f); lineTo(s * 0.58f, s * 0.84f); lineTo(s * 0.58f, s * 0.62f)
                    lineTo(s * 0.42f, s * 0.62f); lineTo(s * 0.42f, s * 0.84f); lineTo(s * 0.24f, s * 0.84f)
                    lineTo(s * 0.24f, s * 0.48f); lineTo(s * 0.14f, s * 0.48f); close()
                }
                c.drawPath(roof, p)
            }
            "chip" -> {
                c.drawRoundRect(RectF(s * 0.24f, s * 0.24f, s * 0.76f, s * 0.76f), s * 0.14f, s * 0.14f, p)
                p.strokeWidth = s * 0.06f
                for (i in listOf(0.36f, 0.5f, 0.64f)) {
                    c.drawLine(s * i, s * 0.1f, s * i, s * 0.24f, p)
                    c.drawLine(s * i, s * 0.76f, s * i, s * 0.9f, p)
                    c.drawLine(s * 0.1f, s * i, s * 0.24f, s * i, p)
                    c.drawLine(s * 0.76f, s * i, s * 0.9f, s * i, p)
                }
                p.shader = null
                p.color = Color.parseColor("#080F24")
                p.textSize = s * 0.26f
                p.typeface = fontBold
                p.textAlign = Paint.Align.CENTER
                c.drawText("AI", s * 0.5f, s * 0.59f, p)
            }
            "play_box" -> {
                c.drawRoundRect(RectF(s * 0.12f, s * 0.2f, s * 0.88f, s * 0.8f), s * 0.18f, s * 0.18f, p)
                p.shader = null
                p.color = Color.WHITE
                val tri = Path().apply {
                    moveTo(s * 0.41f, s * 0.35f)
                    lineTo(s * 0.67f, s * 0.5f)
                    lineTo(s * 0.41f, s * 0.65f)
                    close()
                }
                c.drawPath(tri, p)
            }
            "users" -> {
                c.drawCircle(s * 0.38f, s * 0.36f, s * 0.15f, p)
                c.drawRoundRect(RectF(s * 0.14f, s * 0.56f, s * 0.62f, s * 0.82f), s * 0.14f, s * 0.14f, p)
                c.drawCircle(s * 0.66f, s * 0.4f, s * 0.12f, p)
                c.drawRoundRect(RectF(s * 0.52f, s * 0.58f, s * 0.86f, s * 0.82f), s * 0.12f, s * 0.12f, p)
            }
            "grid" -> {
                val r = s * 0.14f
                c.drawRoundRect(RectF(s * 0.18f, s * 0.18f, s * 0.46f, s * 0.46f), r, r, p)
                c.drawRoundRect(RectF(s * 0.54f, s * 0.18f, s * 0.82f, s * 0.46f), r, r, p)
                c.drawRoundRect(RectF(s * 0.18f, s * 0.54f, s * 0.46f, s * 0.82f), r, r, p)
                c.drawRoundRect(RectF(s * 0.54f, s * 0.54f, s * 0.82f, s * 0.82f), r, r, p)
            }
            "image" -> {
                c.drawRoundRect(RectF(s * 0.14f, s * 0.18f, s * 0.86f, s * 0.82f), s * 0.14f, s * 0.14f, p)
                p.shader = null
                p.color = Color.WHITE
                c.drawCircle(s * 0.34f, s * 0.38f, s * 0.08f, p)
                val mtn = Path().apply {
                    moveTo(s * 0.22f, s * 0.72f); lineTo(s * 0.46f, s * 0.48f); lineTo(s * 0.62f, s * 0.64f)
                    lineTo(s * 0.72f, s * 0.54f); lineTo(s * 0.8f, s * 0.72f); close()
                }
                c.drawPath(mtn, p)
            }
            "music" -> {
                p.strokeWidth = s * 0.09f
                p.style = Paint.Style.STROKE
                c.drawLine(s * 0.42f, s * 0.24f, s * 0.42f, s * 0.72f, p)
                c.drawLine(s * 0.72f, s * 0.18f, s * 0.72f, s * 0.66f, p)
                c.drawLine(s * 0.42f, s * 0.24f, s * 0.72f, s * 0.18f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(s * 0.33f, s * 0.72f, s * 0.12f, p)
                c.drawCircle(s * 0.63f, s * 0.66f, s * 0.12f, p)
            }
            "star", "crown" -> {
                val star = Path().apply {
                    moveTo(s * 0.5f, s * 0.14f); lineTo(s * 0.61f, s * 0.38f); lineTo(s * 0.86f, s * 0.41f)
                    lineTo(s * 0.68f, s * 0.58f); lineTo(s * 0.72f, s * 0.84f); lineTo(s * 0.5f, s * 0.71f)
                    lineTo(s * 0.28f, s * 0.84f); lineTo(s * 0.32f, s * 0.58f); lineTo(s * 0.14f, s * 0.41f)
                    lineTo(s * 0.39f, s * 0.38f); close()
                }
                c.drawPath(star, p)
            }
            "gear" -> {
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.28f, p)
                p.strokeWidth = s * 0.1f
                for (deg in 0 until 360 step 45) {
                    val rad = Math.toRadians(deg.toDouble())
                    c.drawLine(
                        (s * 0.5 + Math.cos(rad) * s * 0.24).toFloat(),
                        (s * 0.5 + Math.sin(rad) * s * 0.24).toFloat(),
                        (s * 0.5 + Math.cos(rad) * s * 0.4).toFloat(),
                        (s * 0.5 + Math.sin(rad) * s * 0.4).toFloat(),
                        p
                    )
                }
                p.shader = null
                p.color = Color.parseColor("#080F24")
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.13f, p)
            }
            "rocket" -> {
                val body = Path().apply {
                    moveTo(s * 0.5f, s * 0.12f)
                    quadTo(s * 0.74f, s * 0.38f, s * 0.66f, s * 0.72f)
                    lineTo(s * 0.34f, s * 0.72f)
                    quadTo(s * 0.26f, s * 0.38f, s * 0.5f, s * 0.12f)
                    close()
                }
                c.drawPath(body, p)
                val finL = Path().apply {
                    moveTo(s * 0.34f, s * 0.56f); lineTo(s * 0.18f, s * 0.76f); lineTo(s * 0.34f, s * 0.72f); close()
                }
                val finR = Path().apply {
                    moveTo(s * 0.66f, s * 0.56f); lineTo(s * 0.82f, s * 0.76f); lineTo(s * 0.66f, s * 0.72f); close()
                }
                c.drawPath(finL, p)
                c.drawPath(finR, p)
                p.shader = null
                p.color = Color.parseColor("#0284C7")
                c.drawCircle(s * 0.5f, s * 0.44f, s * 0.09f, p)
            }
            "robot" -> {
                p.shader = null
                p.color = Color.WHITE
                c.drawRoundRect(RectF(s * 0.22f, s * 0.18f, s * 0.78f, s * 0.56f), s * 0.18f, s * 0.18f, p)
                c.drawRoundRect(RectF(s * 0.28f, s * 0.6f, s * 0.72f, s * 0.9f), s * 0.15f, s * 0.15f, p)
                p.color = Color.parseColor("#0F172A")
                c.drawRoundRect(RectF(s * 0.29f, s * 0.25f, s * 0.71f, s * 0.49f), s * 0.12f, s * 0.12f, p)
                p.color = Color.parseColor("#00E5FF")
                c.drawCircle(s * 0.41f, s * 0.36f, s * 0.055f, p)
                c.drawCircle(s * 0.59f, s * 0.36f, s * 0.055f, p)
                c.drawCircle(s * 0.5f, s * 0.74f, s * 0.07f, p)
            }
            "folder" -> {
                c.drawRoundRect(RectF(s * 0.14f, s * 0.28f, s * 0.86f, s * 0.8f), s * 0.12f, s * 0.12f, p)
                c.drawRoundRect(RectF(s * 0.14f, s * 0.2f, s * 0.48f, s * 0.36f), s * 0.08f, s * 0.08f, p)
            }
            else -> {
                c.drawRoundRect(RectF(s * 0.1f, s * 0.1f, s * 0.9f, s * 0.9f), s * 0.24f, s * 0.24f, p)
                p.shader = null
                p.color = Color.WHITE
                val spark = Path().apply {
                    moveTo(s * 0.5f, s * 0.22f)
                    quadTo(s * 0.52f, s * 0.48f, s * 0.78f, s * 0.5f)
                    quadTo(s * 0.52f, s * 0.52f, s * 0.5f, s * 0.78f)
                    quadTo(s * 0.48f, s * 0.52f, s * 0.22f, s * 0.5f)
                    quadTo(s * 0.48f, s * 0.48f, s * 0.5f, s * 0.22f)
                    close()
                }
                c.drawPath(spark, p)
            }
        }
        return BitmapDrawable(res, bmp)
    }
}

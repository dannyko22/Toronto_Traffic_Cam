package com.torontotraffic.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory

object MapMarkerIcons {

    enum class MarkerStyle {
        HIGHWAY,
        CITY,
        FAVORITE,
        SELECTED,
    }

    private val cache = mutableMapOf<MarkerStyle, BitmapDescriptor>()

    fun get(context: Context, style: MarkerStyle): BitmapDescriptor {
        return cache.getOrPut(style) {
            createCameraMarker(context, style)
        }
    }

    private fun createCameraMarker(context: Context, markerStyle: MarkerStyle): BitmapDescriptor {
        val density = context.resources.displayMetrics.density
        val sizeDp = if (markerStyle == MarkerStyle.SELECTED) 38f else 28f
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.39f

        val fillColor = when (markerStyle) {
            MarkerStyle.HIGHWAY -> Color.parseColor("#1D4ED8") // Cobalt Blue
            MarkerStyle.CITY -> Color.parseColor("#0F172A")    // Midnight Slate
            MarkerStyle.FAVORITE -> Color.parseColor("#D97706") // Amber Gold
            MarkerStyle.SELECTED -> Color.parseColor("#10B981") // Signal Green
        }

        // Subtle outer halo for selected marker
        if (markerStyle == MarkerStyle.SELECTED) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4410B981")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, sizePx * 0.49f, haloPaint)
        }

        // Crisp white ring + subtle shadow
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            setShadowLayer(2.5f * density, 0f, 1.2f * density, Color.parseColor("#45000000"))
        }
        canvas.drawCircle(cx, cy, radius + 2.2f * density, ringPaint)

        // Colored circular badge
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        // Minimalist crisp CCTV camera glyph in white
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val bodyW = radius * 0.86f
        val bodyH = radius * 0.62f
        val bodyLeft = cx - bodyW * 0.62f
        val bodyTop = cy - bodyH / 2f
        val bodyRect = RectF(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)
        canvas.drawRoundRect(bodyRect, 2f * density, 2f * density, iconPaint)

        // Small camera lens triangle on right side
        val lensPath = android.graphics.Path().apply {
            val tipX = bodyRect.right - 0.5f * density
            val farX = bodyRect.right + radius * 0.34f
            moveTo(tipX, cy)
            lineTo(farX, cy - bodyH * 0.40f)
            lineTo(farX, cy + bodyH * 0.40f)
            close()
        }
        canvas.drawPath(lensPath, iconPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}

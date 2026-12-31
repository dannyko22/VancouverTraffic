package com.vancouvertraffic.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import kotlin.math.cos
import kotlin.math.sin

data class CameraMarkerIcons(
    val normal: BitmapDescriptor,
    val driveBc: BitmapDescriptor,
    val favorite: BitmapDescriptor,
    val selected: BitmapDescriptor
)

object MapMarkerFactory {

    fun createIcons(density: Float): CameraMarkerIcons {
        return CameraMarkerIcons(
            normal = createCameraPin(
                density = density,
                sizeDp = 30f,
                fillColor = Color.parseColor("#0A5C7D"),
                ringColor = Color.WHITE,
                isFavorite = false,
                isSelected = false
            ),
            driveBc = createCameraPin(
                density = density,
                sizeDp = 32f,
                fillColor = Color.parseColor("#4F46E5"),
                ringColor = Color.WHITE,
                isFavorite = false,
                isSelected = false
            ),
            favorite = createCameraPin(
                density = density,
                sizeDp = 34f,
                fillColor = Color.parseColor("#F59E0B"),
                ringColor = Color.WHITE,
                isFavorite = true,
                isSelected = false
            ),
            selected = createCameraPin(
                density = density,
                sizeDp = 42f,
                fillColor = Color.parseColor("#0E9F6E"),
                ringColor = Color.WHITE,
                isFavorite = false,
                isSelected = true
            )
        )
    }

    private fun createCameraPin(
        density: Float,
        sizeDp: Float,
        fillColor: Int,
        ringColor: Int,
        isFavorite: Boolean,
        isSelected: Boolean
    ): BitmapDescriptor {
        val paddingPx = (4f * density)
        val diameterPx = (sizeDp * density)
        val totalSize = (diameterPx + paddingPx * 2).toInt()
        val bitmap = Bitmap.createBitmap(totalSize, totalSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = totalSize / 2f
        val cy = totalSize / 2f
        val radius = diameterPx / 2f

        // Soft outer halo for selected marker
        if (isSelected) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 14, 159, 110)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, radius + paddingPx * 0.85f, haloPaint)
        } else {
            // Subtle shadow
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(55, 15, 23, 42)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy + 1.5f * density, radius, shadowPaint)
        }

        // White outer border ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Inner colored circle
        val strokeWidth = if (isSelected) 3f * density else 2.2f * density
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius - strokeWidth, fillPaint)

        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        if (isFavorite) {
            drawStar(canvas, cx, cy, radius * 0.48f, radius * 0.22f, iconPaint)
        } else {
            // Minimalist video camera silhouette
            val bodyW = radius * 0.68f
            val bodyH = radius * 0.48f
            val bodyLeft = cx - bodyW * 0.62f
            val bodyTop = cy - bodyH / 2f
            val rect = RectF(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)
            canvas.drawRoundRect(rect, 2f * density, 2f * density, iconPaint)

            // Lens cone on the right
            val lensPath = Path().apply {
                moveTo(rect.right - 0.5f * density, cy - bodyH * 0.16f)
                lineTo(rect.right + bodyW * 0.32f, cy - bodyH * 0.40f)
                lineTo(rect.right + bodyW * 0.32f, cy + bodyH * 0.40f)
                lineTo(rect.right - 0.5f * density, cy + bodyH * 0.16f)
                close()
            }
            canvas.drawPath(lensPath, iconPaint)
        }

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun drawStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerRadius: Float,
        innerRadius: Float,
        paint: Paint
    ) {
        val path = Path()
        val points = 5
        val angleStep = Math.PI / points
        var angle = -Math.PI / 2.0
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val x = (cx + cos(angle) * r).toFloat()
            val y = (cy + sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            angle += angleStep
        }
        path.close()
        canvas.drawPath(path, paint)
    }
}

package com.vancouvertraffic.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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

class ClusterBadgeCache(private val density: Float) {
    private val cache = HashMap<String, BitmapDescriptor>()

    fun getBadge(count: Int): BitmapDescriptor {
        val label = if (count > 99) "99+" else count.toString()
        val tier = when {
            count >= 20 -> 2 // Midnight Slate (large regional cluster)
            count >= 8 -> 1  // Deep Cobalt (medium cluster)
            else -> 0        // Bright Cobalt Blue (small local cluster)
        }
        val key = "${tier}_$label"
        return cache.getOrPut(key) {
            MapMarkerFactory.createClusterBadge(density = density, label = label, tier = tier)
        }
    }
}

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
                fillColor = Color.parseColor("#2563EB"),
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

    /**
     * Renders sleek Cobalt Blue & Midnight Slate circular count badges with crisp white rings.
     */
    fun createClusterBadge(
        density: Float,
        label: String,
        tier: Int
    ): BitmapDescriptor {
        val diameterDp = when (tier) {
            2 -> 46f
            1 -> 40f
            else -> 35f
        }
        val haloPaddingPx = 5f * density
        val diameterPx = diameterDp * density
        val totalSize = (diameterPx + haloPaddingPx * 2).toInt()
        val bitmap = Bitmap.createBitmap(totalSize, totalSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = totalSize / 2f
        val cy = totalSize / 2f
        val radius = diameterPx / 2f

        // Soft translucent outer halo
        val haloColor = when (tier) {
            2 -> Color.argb(56, 15, 23, 42)     // Midnight Slate halo
            1 -> Color.argb(56, 29, 78, 216)    // Deep Cobalt halo
            else -> Color.argb(56, 37, 99, 235) // Cobalt Blue halo
        }
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = haloColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius + haloPaddingPx * 0.78f, haloPaint)

        // Subtle drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, 2, 6, 23)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy + 1.5f * density, radius, shadowPaint)

        // Crisp white ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Inner Cobalt Blue -> Midnight Slate gradient circle
        val strokeWidth = 2.6f * density
        val innerRadius = radius - strokeWidth
        val (topColor, bottomColor) = when (tier) {
            2 -> Color.parseColor("#1E293B") to Color.parseColor("#0F172A") // Midnight Slate
            1 -> Color.parseColor("#2563EB") to Color.parseColor("#1E3A8A") // Cobalt -> Deep Navy
            else -> Color.parseColor("#3B82F6") to Color.parseColor("#1D4ED8") // Cobalt Blue
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                cx, cy - innerRadius,
                cx, cy + innerRadius,
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, innerRadius, fillPaint)

        // Bold white count text centered
        val textSizeSp = when {
            label.length >= 3 -> 12.5f
            tier == 2 -> 14.5f
            tier == 1 -> 13.5f
            else -> 12.5f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = textSizeSp * density
        }
        val textOffsetY = (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, cx, cy - textOffsetY, textPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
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

        if (isSelected) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 14, 159, 110)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, radius + paddingPx * 0.85f, haloPaint)
        } else {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(55, 15, 23, 42)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy + 1.5f * density, radius, shadowPaint)
        }

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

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
            val bodyW = radius * 0.68f
            val bodyH = radius * 0.48f
            val bodyLeft = cx - bodyW * 0.62f
            val bodyTop = cy - bodyH / 2f
            val rect = RectF(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)
            canvas.drawRoundRect(rect, 2f * density, 2f * density, iconPaint)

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

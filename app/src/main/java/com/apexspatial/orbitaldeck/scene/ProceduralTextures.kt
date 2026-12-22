package com.apexspatial.orbitaldeck.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object ProceduralTextures {

    /**
     * Generates a rich equirectangular Earth globe texture (deep oceans, continents,
     * polar ice caps, atmospheric clouds, and subtle orbital lat/lon telemetry lines).
     */
    fun createEarthBitmap(width: Int = 512, height: Int = 256): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)

        for (y in 0 until height) {
            val lat = (0.5 - y.toDouble() / height) * PI // +pi/2 .. -pi/2
            val absLat = kotlin.math.abs(lat)
            for (x in 0 until width) {
                val lon = (x.toDouble() / width) * 2.0 * PI - PI // -pi .. +pi

                // Smooth multi-harmonic procedural continents
                val n1 = sin(lon * 2.0 + 0.5) * cos(lat * 2.2)
                val n2 = sin(lon * 3.7 - 1.1) * cos(lat * 3.1 + 0.4) * 0.55
                val n3 = cos(lon * 6.3 + lat * 4.5) * 0.28
                val n4 = sin(lon * 11.0 - lat * 8.0) * 0.12
                val elev = n1 + n2 + n3 + n4 - 0.14 * absLat

                // Cloud wisps
                val cloud = sin(lon * 4.5 + lat * 5.0 + 1.2) * cos(lon * 2.2 - lat * 6.0)

                val color = when {
                    absLat > 1.24 -> {
                        // Polar ice cap
                        Color.rgb(228, 240, 250)
                    }
                    elev > 0.24 -> {
                        // Landmass (lush green to desert ochre to alpine ridges)
                        val t = ((elev - 0.24) / 0.9).coerceIn(0.0, 1.0)
                        val r = (38 + t * 118).toInt().coerceIn(0, 255)
                        val g = (118 + t * 56 - absLat * 18).toInt().coerceIn(0, 255)
                        val b = (62 + t * 34).toInt().coerceIn(0, 255)
                        Color.rgb(r, g, b)
                    }
                    elev > 0.16 -> {
                        // Coastal turquoise shelf
                        Color.rgb(20, 110, 152)
                    }
                    else -> {
                        // Deep ocean gradient
                        val depth = ((0.16 - elev) / 1.4).coerceIn(0.0, 1.0)
                        val r = (10 + (1.0 - depth) * 14).toInt().coerceIn(0, 255)
                        val g = (38 + (1.0 - depth) * 48).toInt().coerceIn(0, 255)
                        val b = (92 + (1.0 - depth) * 68).toInt().coerceIn(0, 255)
                        Color.rgb(r, g, b)
                    }
                }

                // Blend soft cloud layer
                val finalColor = if (cloud > 0.48 && absLat < 1.2) {
                    val alpha = ((cloud - 0.48) * 1.4).coerceIn(0.0, 0.55)
                    val r = (Color.red(color) * (1 - alpha) + 240 * alpha).toInt()
                    val g = (Color.green(color) * (1 - alpha) + 248 * alpha).toInt()
                    val b = (Color.blue(color) * (1 - alpha) + 255 * alpha).toInt()
                    Color.rgb(r, g, b)
                } else {
                    color
                }

                pixels[y * width + x] = finalColor
            }
        }
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)

        // Overlay subtle sci-fi orbital telemetry grid
        val canvas = Canvas(bmp)
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 56, 189, 248)
            strokeWidth = 1f
        }
        for (i in 1 until 12) {
            val x = width * i / 12f
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
        }
        for (j in 1 until 6) {
            val y = height * j / 6f
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }
        // Highlighted Equator line
        val eqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 44, 229, 155)
            strokeWidth = 1.5f
        }
        canvas.drawLine(0f, height / 2f, width.toFloat(), height / 2f, eqPaint)

        return bmp
    }

    /**
     * Generates a metallic gold solar-array / spacecraft foil texture.
     */
    fun createSolarPanelBitmap(size: Int = 128): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                Color.rgb(20, 48, 96), Color.rgb(34, 92, 168),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)
        val cellPaint = Paint().apply {
            color = Color.rgb(214, 180, 124)
            strokeWidth = 2f
        }
        for (i in 1..7) {
            val p = size * i / 8f
            canvas.drawLine(p, 0f, p, size.toFloat(), cellPaint)
            canvas.drawLine(0f, p, size.toFloat(), p, cellPaint)
        }
        return bmp
    }
}

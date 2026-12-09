package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.PhotoCropAspect
import com.example.model.PhotoEditParams
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFrameStyle
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Android Graphics engine for non-destructive Photo Editing:
 * filters, brightness/contrast/saturation/warmth/vignette, crop aspect ratios,
 * rotate & flip, custom text watermarks, freehand brush drawing, frames & MediaStore export.
 */
object PhotoEditorEngine {

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1920): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        val w = opts.outWidth
        val h = opts.outHeight
        if (w <= 0 || h <= 0) return null

        var sample = 1
        while (w / sample > maxDim * 2 || h / sample > maxDim * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat())
        return if (scale < 0.99f) {
            val resized = Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).roundToInt().coerceAtLeast(1),
                (raw.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
            if (resized != raw) raw.recycle()
            resized
        } else {
            raw
        }
    }

    /**
     * Generates a rich, colorful studio sample photograph so users can test all photo tools immediately.
     */
    fun createStudioSamplePhoto(width: Int = 1080, height: Int = 1350): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // Sunset mountain landscape gradient
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height * 0.7f,
                intArrayOf(
                    Color.parseColor("#1A132F"),
                    Color.parseColor("#6B2D5C"),
                    Color.parseColor("#D96B43"),
                    Color.parseColor("#F5C16C")
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // Glowing golden sun
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.55f, height * 0.42f, width * 0.30f,
                intArrayOf(Color.parseColor("#FFF8DC"), Color.parseColor("#F6B452"), Color.TRANSPARENT),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(width * 0.55f, height * 0.42f, width * 0.30f, sunPaint)

        // Distant mountain silhouette
        val mtn1 = Path().apply {
            moveTo(0f, height * 0.68f)
            lineTo(width * 0.24f, height * 0.48f)
            lineTo(width * 0.48f, height * 0.60f)
            lineTo(width * 0.74f, height * 0.44f)
            lineTo(width.toFloat(), height * 0.62f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        c.drawPath(mtn1, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B2435") })

        // Foreground hills
        val mtn2 = Path().apply {
            moveTo(0f, height * 0.78f)
            lineTo(width * 0.32f, height * 0.62f)
            lineTo(width * 0.66f, height * 0.74f)
            lineTo(width.toFloat(), height * 0.64f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        c.drawPath(mtn2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D1418") })

        // Subtle studio badge at top
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 210
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("STUDIO SAMPLE PHOTO", width * 0.5f, height * 0.11f, badgePaint)
        return bmp
    }

    /**
     * Renders the complete edited bitmap with rotation, flip, aspect crop, color filter,
     * manual adjustments, vignette, freehand strokes, text overlay, and decorative frame.
     */
    fun renderEditedPhoto(source: Bitmap, params: PhotoEditParams, maxOutputDim: Int = 1600): Bitmap {
        // 1. Scale down for preview if needed
        val base = if (maxOf(source.width, source.height) > maxOutputDim) {
            val ratio = maxOutputDim.toFloat() / maxOf(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).roundToInt().coerceAtLeast(1),
                (source.height * ratio).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }

        // 2. Rotate & flip transform
        val matrix = Matrix().apply {
            if (params.rotationDegrees % 360 != 0) {
                postRotate((params.rotationDegrees % 360).toFloat())
            }
            val sx = if (params.flipHorizontal) -1f else 1f
            val sy = if (params.flipVertical) -1f else 1f
            if (sx != 1f || sy != 1f) {
                postScale(sx, sy)
            }
        }
        val transformed = if (!matrix.isIdentity) {
            Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true)
        } else {
            base
        }

        // 3. Aspect ratio center crop
        val cropped = applyAspectCrop(transformed, params.cropAspect)

        // 4. Compute frame padding
        val padSide = when (params.frameStyle) {
            PhotoFrameStyle.NONE, PhotoFrameStyle.ROUNDED_IOS -> 0
            PhotoFrameStyle.POLAROID_WHITE -> (min(cropped.width, cropped.height) * 0.055f).roundToInt()
            PhotoFrameStyle.CINEMA_DARK -> 0
            PhotoFrameStyle.CHOCOLATE_GOLD -> (min(cropped.width, cropped.height) * 0.045f).roundToInt()
        }
        val padTop = when (params.frameStyle) {
            PhotoFrameStyle.CINEMA_DARK -> (cropped.height * 0.08f).roundToInt()
            else -> padSide
        }
        val padBottom = when (params.frameStyle) {
            PhotoFrameStyle.POLAROID_WHITE -> (min(cropped.width, cropped.height) * 0.16f).roundToInt()
            PhotoFrameStyle.CINEMA_DARK -> (cropped.height * 0.08f).roundToInt()
            else -> padSide
        }

        val outW = cropped.width + padSide * 2
        val outH = cropped.height + padTop + padBottom
        val result = Bitmap.createBitmap(outW.coerceAtLeast(1), outH.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Frame backdrop
        when (params.frameStyle) {
            PhotoFrameStyle.POLAROID_WHITE -> canvas.drawColor(Color.parseColor("#FAF8F5"))
            PhotoFrameStyle.CINEMA_DARK -> canvas.drawColor(Color.parseColor("#0A0A0C"))
            PhotoFrameStyle.CHOCOLATE_GOLD -> {
                canvas.drawColor(Color.parseColor("#2A1B12"))
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (padSide * 0.22f).coerceAtLeast(3f)
                    color = Color.parseColor("#D49A6A")
                }
                canvas.drawRect(
                    padSide * 0.4f,
                    padTop * 0.4f,
                    outW - padSide * 0.4f,
                    outH - padBottom * 0.4f,
                    borderPaint
                )
            }
            PhotoFrameStyle.ROUNDED_IOS -> {
                val clipPath = Path().apply {
                    val r = min(outW, outH) * 0.085f
                    addRoundRect(RectF(0f, 0f, outW.toFloat(), outH.toFloat()), r, r, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
            }
            PhotoFrameStyle.NONE -> Unit
        }

        // 5. Draw filtered & adjusted image
        val colorMatrix = buildCombinedColorMatrix(params)
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        val imgLeft = padSide.toFloat()
        val imgTop = padTop.toFloat()
        canvas.drawBitmap(cropped, imgLeft, imgTop, imagePaint)

        // 6. Vignette overlay
        if (params.vignette > 0.02f) {
            val cx = imgLeft + cropped.width / 2f
            val cy = imgTop + cropped.height / 2f
            val rad = maxOf(cropped.width, cropped.height) * 0.72f
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, rad.coerceAtLeast(1f),
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb((params.vignette * 215f).roundToInt().coerceIn(0, 220), 0, 0, 0)
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(imgLeft, imgTop, imgLeft + cropped.width, imgTop + cropped.height, vigPaint)
        }

        // 7. Freehand drawing strokes
        if (params.strokes.isNotEmpty()) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val minDim = min(cropped.width, cropped.height).toFloat()
            params.strokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    strokePaint.color = stroke.colorArgb
                    strokePaint.strokeWidth = (minDim * stroke.widthFactor).coerceAtLeast(3f)
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(imgLeft + first.first * cropped.width, imgTop + first.second * cropped.height)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        path.lineTo(imgLeft + pt.first * cropped.width, imgTop + pt.second * cropped.height)
                    }
                    canvas.drawPath(path, strokePaint)
                }
            }
        }

        // 8. Text overlay / watermark
        val cleanText = params.overlayText.trim()
        if (cleanText.isNotEmpty()) {
            val textScale = min(cropped.width, cropped.height) / 540f
            val textPx = (params.overlayTextSizeSp * textScale).coerceIn(18f, 160f)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = params.overlayTextColorArgb
                textSize = textPx
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                setShadowLayer(textPx * 0.16f, 0f, textPx * 0.08f, Color.argb(170, 0, 0, 0))
            }
            val cx = imgLeft + cropped.width / 2f
            val cy = imgTop + cropped.height * params.overlayTextPosition.yFraction
            val measuredW = textPaint.measureText(cleanText)
            val fm = textPaint.fontMetrics
            if (params.overlayTextBgPill) {
                val padX = textPx * 0.55f
                val padY = textPx * 0.30f
                val pillRect = RectF(
                    (cx - measuredW / 2f - padX).coerceAtLeast(imgLeft + 12f),
                    cy + fm.ascent - padY,
                    (cx + measuredW / 2f + padX).coerceAtMost(imgLeft + cropped.width - 12f),
                    cy + fm.descent + padY
                )
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(155, 18, 16, 17)
                }
                canvas.drawRoundRect(pillRect, textPx * 0.45f, textPx * 0.45f, pillPaint)
            }
            canvas.drawText(cleanText, cx, cy, textPaint)
        }

        // Cleanup intermediates safely
        if (cropped !== transformed && cropped !== base && cropped !== source) cropped.recycle()
        if (transformed !== base && transformed !== source) transformed.recycle()
        if (base !== source) base.recycle()

        return result
    }

    private fun applyAspectCrop(bitmap: Bitmap, aspect: PhotoCropAspect): Bitmap {
        val targetRatio = aspect.ratio ?: return bitmap
        val curRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        if (kotlin.math.abs(curRatio - targetRatio) < 0.01f) return bitmap

        val cropW: Int
        val cropH: Int
        if (curRatio > targetRatio) {
            cropH = bitmap.height
            cropW = (cropH * targetRatio).roundToInt().coerceIn(1, bitmap.width)
        } else {
            cropW = bitmap.width
            cropH = (cropW / targetRatio).roundToInt().coerceIn(1, bitmap.height)
        }
        val left = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
        val top = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(bitmap, left, top, cropW, cropH)
    }

    private fun buildCombinedColorMatrix(params: PhotoEditParams): ColorMatrix {
        val cm = ColorMatrix()

        // Preset filter matrix
        when (params.filter) {
            PhotoFilterPreset.ORIGINAL -> Unit
            PhotoFilterPreset.IPHONE_VIVID -> {
                cm.setSaturation(1.32f)
                cm.postConcat(contrastBrightnessMatrix(1.10f, 6f))
            }
            PhotoFilterPreset.MOCHA_LUXE -> {
                cm.setSaturation(0.84f)
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.10f, 0.05f, 0f, 0f, 6f,
                            0.02f, 0.98f, 0f, 0f, -2f,
                            0f, 0f, 0.85f, 0f, -8f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.NOIR_BW -> {
                cm.setSaturation(0f)
                cm.postConcat(contrastBrightnessMatrix(1.26f, -6f))
            }
            PhotoFilterPreset.WARM_SUNSET -> {
                cm.setSaturation(1.18f)
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.16f, 0f, 0f, 0f, 12f,
                            0f, 1.03f, 0f, 0f, 2f,
                            0f, 0f, 0.84f, 0f, -10f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.COOL_NORDIC -> {
                cm.setSaturation(0.92f)
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.90f, 0f, 0f, 0f, -6f,
                            0f, 1.02f, 0f, 0f, 2f,
                            0f, 0f, 1.16f, 0f, 12f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.CINEMA_TEAL -> {
                cm.setSaturation(1.06f)
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, 4f,
                            0f, 1.02f, 0.04f, 0f, 0f,
                            0f, 0.06f, 1.08f, 0f, -4f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.VINTAGE_SEPIA -> {
                cm.set(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            PhotoFilterPreset.HDR_POP -> {
                cm.setSaturation(1.42f)
                cm.postConcat(contrastBrightnessMatrix(1.22f, -4f))
            }
            PhotoFilterPreset.MATTE_FADE -> {
                cm.setSaturation(0.80f)
                cm.postConcat(contrastBrightnessMatrix(0.88f, 18f))
            }
        }

        // User manual saturation
        if (kotlin.math.abs(params.saturation - 1f) > 0.01f) {
            val satM = ColorMatrix().apply { setSaturation(params.saturation) }
            cm.postConcat(satM)
        }

        // User manual contrast + brightness
        if (kotlin.math.abs(params.contrast - 1f) > 0.01f || kotlin.math.abs(params.brightness) > 0.5f) {
            cm.postConcat(contrastBrightnessMatrix(params.contrast, params.brightness))
        }

        // User manual warmth (red/blue balance)
        if (kotlin.math.abs(params.warmth) > 0.5f) {
            val w = params.warmth
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, w,
                        0f, 1f, 0f, 0f, w * 0.25f,
                        0f, 0f, 1f, 0f, -w,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return cm
    }

    private fun contrastBrightnessMatrix(contrast: Float, brightness: Float): ColorMatrix {
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        return ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    fun exportPhotoFile(context: Context, bitmap: Bitmap, fileNamePrefix: String = "PhotoEdit"): File {
        val dir = File(context.filesDir, "media_editor_exports").apply { mkdirs() }
        val file = File(dir, "${fileNamePrefix}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }
        return file
    }

    fun savePhotoToGallery(context: Context, file: File): Boolean {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PDFKrushnaStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }
}

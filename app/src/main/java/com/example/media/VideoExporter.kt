package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.AspectRatioOption
import com.example.data.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-permission Scoped Storage exporter for Momo AI Studio.
 * Exports a crisp HD Storyboard Poster PNG to Pictures/Momo AI Studio
 * and a JSON project manifest (prompt, scenes, voice script) to Downloads.
 */
object VideoExporter {

    suspend fun exportStoryboardPosterPng(context: Context, project: VideoProject): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (width, height) = when (project.aspectRatio) {
                    AspectRatioOption.PORTRAIT -> 1080 to 1920
                    AspectRatioOption.LANDSCAPE -> 1920 to 1080
                    AspectRatioOption.SQUARE -> 1080 to 1080
                }

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                // Background gradient
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        intArrayOf(
                            Color.parseColor("#210B38"),
                            Color.parseColor("#12071F"),
                            Color.parseColor("#3B154A"),
                        ),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                // Draw style artwork full-bleed with crop
                val source = BitmapFactory.decodeResource(context.resources, project.style.thumbnailRes)
                if (source != null) {
                    val scale = maxOf(width.toFloat() / source.width, height.toFloat() / source.height)
                    val scaledW = (source.width * scale).toInt()
                    val scaledH = (source.height * scale).toInt()
                    val left = (width - scaledW) / 2
                    val top = (height - scaledH) / 2
                    val dst = Rect(left, top, left + scaledW, top + scaledH)
                    canvas.drawBitmap(source, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    source.recycle()
                }

                // Cinematic plum scrim overlay
                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, height * 0.25f, 0f, height.toFloat(),
                        intArrayOf(
                            Color.argb(40, 18, 7, 31),
                            Color.argb(185, 18, 7, 31),
                            Color.argb(245, 18, 7, 31),
                        ),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

                val margin = width * 0.07f

                // Top badge pill
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        margin, margin, margin + 460f, margin + 68f,
                        Color.parseColor("#FF5CA8"),
                        Color.parseColor("#9B5DE5"),
                        Shader.TileMode.CLAMP,
                    )
                }
                val badgeRect = RectF(margin, margin, margin + width * 0.56f, margin + 68f)
                canvas.drawRoundRect(badgeRect, 34f, 34f, pillPaint)

                val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 30f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val modeLabel = if (project.isSamplePreview) "PREVIEW" else "GEMINI AI"
                canvas.drawText(
                    "MOMO AI STUDIO • ${project.resolution.badge} $modeLabel",
                    badgeRect.left + 28f,
                    badgeRect.centerY() + 10f,
                    badgeTextPaint,
                )

                // Title & prompt text
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FCEEFF")
                    textSize = if (project.aspectRatio == AspectRatioOption.LANDSCAPE) 58f else 64f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val maxTextWidth = (width - margin * 2).toInt()
                val titleLayout = StaticLayout.Builder.obtain(
                    project.title, 0, project.title.length, titlePaint, maxTextWidth
                ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(2).build()

                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E8CEF5")
                    textSize = 34f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                val bodyLayout = StaticLayout.Builder.obtain(
                    project.prompt, 0, project.prompt.length, bodyPaint, maxTextWidth
                ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(4).build()

                val sourceTag = if (project.isSamplePreview) "Sample Preview" else "Gemini AI Storyboard"
                val metaText = "${project.style.label}  •  ${project.resolution.label}  •  ${project.duration.label}  •  $sourceTag"
                val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FF9ACA")
                    textSize = 26f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }

                val contentBottom = height - margin
                canvas.drawText(metaText.take(68), margin, contentBottom, metaPaint)

                val bodyTop = contentBottom - 44f - bodyLayout.height
                canvas.save()
                canvas.translate(margin, bodyTop)
                bodyLayout.draw(canvas)
                canvas.restore()

                val titleTop = bodyTop - 28f - titleLayout.height
                canvas.save()
                canvas.translate(margin, titleTop)
                titleLayout.draw(canvas)
                canvas.restore()

                val safeName = project.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(28)
                    .ifBlank { "momo_clip" }
                val fileName = "momo_${safeName}_${System.currentTimeMillis() % 100000}.png"

                val savedPath = savePngToMediaStore(context, bitmap, fileName)
                bitmap.recycle()
                savedPath
            }
        }

    private fun savePngToMediaStore(context: Context, bitmap: Bitmap, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Momo AI Studio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    "Failed to encode PNG poster."
                }
            } ?: error("Could not open gallery output stream.")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Saved to Pictures/Momo AI Studio/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Momo AI Studio")
            dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
            }
            "Saved to ${outFile.name}"
        }
    }

    suspend fun exportProjectJson(context: Context, project: VideoProject): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = JSONObject().apply {
                    put("app", "Momo AI Studio")
                    put("mode", if (project.isSamplePreview) "SAMPLE_PREVIEW" else "GEMINI_AI_LOGIC")
                    put("title", project.title)
                    put("prompt", project.prompt)
                    put("style", project.style.id)
                    put("resolution", project.resolution.dimensions)
                    put("aspectRatio", project.aspectRatio.id)
                    put("durationSeconds", project.duration.seconds)
                    put("voiceEnabled", project.voiceEnabled)
                    put("voicePreset", project.voicePreset.label)
                    put("voiceScript", project.voiceScript)
                    val arr = JSONArray()
                    project.scenes.forEach { s ->
                        arr.put(
                            JSONObject().apply {
                                put("scene", s.index + 1)
                                put("title", s.title)
                                put("caption", s.caption)
                                put("camera", s.cameraNote)
                            }
                        )
                    }
                    put("scenes", arr)
                }.toString(2)

                val safeName = project.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
                    .ifBlank { "project" }
                val fileName = "momo_script_${safeName}.json"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/json")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Momo AI Studio")
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create Downloads file.")
                    resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not write script JSON.")
                    "Exported to Downloads/Momo AI Studio/$fileName"
                } else {
                    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Momo AI Studio")
                    dir.mkdirs()
                    val file = File(dir, fileName)
                    file.writeText(json, Charsets.UTF_8)
                    "Exported ${file.name}"
                }
            }
        }
}

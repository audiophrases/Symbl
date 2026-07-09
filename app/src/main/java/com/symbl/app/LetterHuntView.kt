package com.symbl.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.view.MotionEvent
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.random.Random

/**
 * Letter Hunt — take the training into the real world with the camera.
 * A target letter is given; the player photographs anything with text
 * (a book, a sign, a cereal box) and on-device OCR checks whether the
 * letter is in the shot, drawing boxes around every hit. Connects abstract
 * letterforms to print in the environment.
 */
class LetterHuntView(context: Context) : BaseGameView(context, "hunt", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Letter Hunt", "Caça de Lletres")
    override val totalTrials = 5

    override fun instruction() = L.t(
        "You get a target letter. Photograph anything around you that shows it — a book, a sign, a box. The camera checks your catch!",
        "Tens una lletra objectiu. Fotografia qualsevol cosa que la mostri — un llibre, un rètol, una capsa. La càmera comprova la caça!"
    )

    private var target = 'e'
    private var analyzing = false
    private var photo: Bitmap? = null
    private var matchBoxes: List<Rect> = emptyList()
    private var foundCount = 0
    private var statusMsg = ""

    private val cameraRect = RectF()
    private val skipRect = RectF()

    private fun pool(): String = when {
        level <= 3 -> "easonrtl"
        level <= 5 -> "easonrtl" + "bdpqmg"
        else -> "easonrtlbdpqmg" + "23456789"
    }

    override fun startTrial() {
        val p = pool()
        val prev = target
        do { target = p[Random.nextInt(p.length)] } while (target == prev)
        analyzing = false
        photo = null
        matchBoxes = emptyList()
        foundCount = 0
        statusMsg = ""
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN || analyzing) return false
        if (hit(cameraRect, e)) {
            (context as? GameActivity)?.launchHuntCamera()
            return true
        }
        if (hit(skipRect, e)) {
            finishTrial(false, showMs = 900)
            return true
        }
        return false
    }

    /** Called by GameActivity when the camera returns. */
    fun onPhotoTaken(file: File, uri: Uri) {
        if (phase != Phase.PLAYING) return
        analyzing = true
        statusMsg = L.t("reading your photo…", "llegint la foto…")
        try {
            val image = InputImage.fromFilePath(context, uri)
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener { text ->
                    photo = loadUprightBitmap(file)
                    val boxes = ArrayList<Rect>()
                    var count = 0
                    for (block in text.textBlocks) for (line in block.lines) for (el in line.elements) {
                        val hits = el.text.count { it.equals(target, ignoreCase = true) }
                        if (hits > 0) {
                            count += hits
                            el.boundingBox?.let { boxes.add(it) }
                        }
                    }
                    matchBoxes = boxes
                    foundCount = count
                    analyzing = false
                    if (count > 0) {
                        finishTrial(true, 10 + minOf(count, 10), showMs = 3000)
                    } else {
                        statusMsg = L.t(
                            "No “$target” found — try something with more text!",
                            "No hi he trobat cap «$target» — prova amb més text!"
                        )
                        finishTrial(false, showMs = 3000)
                    }
                }
                .addOnFailureListener {
                    analyzing = false
                    statusMsg = L.t("Couldn't read the photo — try again", "No s'ha pogut llegir la foto — prova-ho de nou")
                }
        } catch (e: Exception) {
            analyzing = false
            statusMsg = L.t("Couldn't read the photo — try again", "No s'ha pogut llegir la foto — prova-ho de nou")
        }
    }

    fun onPhotoCancelled() {
        statusMsg = ""
    }

    /** Downsampled, EXIF-rotated bitmap so it matches ML Kit's upright coordinates. */
    private fun loadUprightBitmap(file: File): Bitmap? = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= 1200) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        val exif = ExifInterface(file.absolutePath)
        val deg = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f || bmp == null) bmp
        else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true)
    } catch (_: Exception) { null }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()

        canvas.textCentered(L.t("Hunt this letter:", "Caça aquesta lletra:"), w / 2f,
            contentTop() + dp(44f), textPaint(Ui.INK, dp(22f)))

        canvas.drawCircle(w / 2f, h * 0.28f, dp(76f), fillPaint(Ui.withAlpha(Ui.LETTERS, 34)))
        canvas.textCentered(target.toString(), w / 2f, h * 0.28f, textPaint(Ui.INK, dp(96f)))

        canvas.textCentered(
            L.t("Find it on a book, sign or package", "Busca-la en un llibre, rètol o capsa"),
            w / 2f, h * 0.42f, softText)

        // camera button
        val cy = h * 0.58f
        cameraRect.set(w / 2f - dp(70f), cy - dp(70f), w / 2f + dp(70f), cy + dp(70f))
        canvas.drawCircle(w / 2f, cy, dp(64f), fillPaint(Ui.withAlpha(Ui.LETTERS, 36)))
        canvas.drawCircle(w / 2f, cy, dp(52f), fillPaint(Ui.LETTERS))
        canvas.textCentered("📷", w / 2f, cy, textPaint(0xFFFFFFFF.toInt(), dp(36f)))
        canvas.textCentered(
            if (analyzing) L.t("reading…", "llegint…") else L.t("tap to snap", "toca per fotografiar"),
            w / 2f, cy + dp(96f), softText)

        if (statusMsg.isNotEmpty()) {
            for ((i, line) in wrap(statusMsg, softText, w - dp(64f)).withIndex()) {
                canvas.textCentered(line, w / 2f, h * 0.74f + i * dp(24f), textPaint(Ui.LETTERS_DEEP, dp(17f)))
            }
        }

        skipRect.set(w / 2f - dp(70f), h - dp(120f), w / 2f + dp(70f), h - dp(66f))
        canvas.card(skipRect, dp(27f), fillPaint(Ui.withAlpha(Ui.INK, 20)), 0f)
        canvas.textCentered(L.t("skip", "salta"), skipRect.centerX(), skipRect.centerY(),
            textPaint(Ui.INK, dp(17f)))
    }

    override fun drawFeedback(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val bmp = photo
        if (bmp != null) {
            val panel = RectF(dp(20f), contentTop() + dp(70f), w - dp(20f), h * 0.72f)
            canvas.card(panel, dp(20f), fillPaint(Ui.CARD), dp(4f))
            val scale = minOf((panel.width() - dp(16f)) / bmp.width, (panel.height() - dp(16f)) / bmp.height)
            val dw = bmp.width * scale; val dh = bmp.height * scale
            val left = panel.centerX() - dw / 2f; val top = panel.centerY() - dh / 2f
            canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), null)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = dp(3f); color = Ui.GOOD
            }
            for (b in matchBoxes) {
                canvas.drawRoundRect(
                    RectF(left + b.left * scale, top + b.top * scale, left + b.right * scale, top + b.bottom * scale),
                    dp(4f), dp(4f), boxPaint)
            }
            val msg = if (foundCount > 0)
                L.t("Found $foundCount × “$target”!", "Has trobat $foundCount × «$target»!")
            else
                L.t("No “$target” in this one", "Cap «$target» aquí")
            canvas.textCentered(msg, w / 2f, h * 0.78f,
                textPaint(if (foundCount > 0) Ui.GOOD else Ui.BAD, dp(24f)))
        } else {
            drawTrial(canvas)
        }
    }
}

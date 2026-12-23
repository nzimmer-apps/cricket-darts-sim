package com.nzimmer.cricketdartssim.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Reads a scoreboard photo with on-device ML Kit; [ScoreboardParser] works out the board from the text. */
object ScoreboardOcrParser {

    suspend fun analyzeUri(context: Context, uri: Uri): ScoreboardScan {
        val image = InputImage.fromBitmap(loadBitmap(context, uri), 0)
        val text = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { it.process(image).awaitResult() }
        val tokens = text.textBlocks.flatMap { it.lines }.flatMap { it.elements }.mapNotNull { el ->
            el.boundingBox?.let { OcrToken(el.text, it.centerX(), it.centerY(), it.height()) }
        }
        return ScoreboardParser.parse(tokens, text.text)
    }

    /** Full-size phone photos can need 200 MB, so they are shrunk while loading. */
    private fun loadBitmap(context: Context, uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.isMutableRequired = true
                decoder.setTargetSampleSize(sampleSizeFor(info.size.width, info.size.height))
            }
        }
        fun decode(options: BitmapFactory.Options): Bitmap? =
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decode(bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight) }
        return decode(options) ?: throw IOException("not a readable image")
    }
}

/** How many times to halve a photo: its long side ends up at 2000–4000 pixels, or stays as is if already smaller. */
internal fun sampleSizeFor(width: Int, height: Int): Int {
    var sample = 1
    while (maxOf(width, height) / (sample * 2) >= 2000) sample *= 2
    return sample
}

/** Waits for a Play Services task. A failure is thrown to the caller, not inside the callback (which would crash the app). */
internal suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener({ it.run() }) { task ->
        val error = task.exception
        when {
            error != null -> cont.resumeWithException(error)
            task.isCanceled -> cont.cancel()
            else -> cont.resume(task.result)
        }
    }
}

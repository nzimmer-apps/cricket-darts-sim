package com.nzimmer.cricketdartssim.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs

data class OcrParseResult(
    val state: CricketGameState,
    val rawText: String,
    val summary: String,
    val detectedTargets: Int
)

object ScoreboardOcrParser {

    suspend fun analyzeUri(
        context: Context,
        uri: Uri,
        bullMode: BullMode
    ): OcrParseResult {
        val bitmap = loadBitmap(context, uri)
        val image = InputImage.fromBitmap(bitmap, 0)
        val visionText = recognizeText(image)
        return parseVisionText(visionText, bullMode)
    }

    @Suppress("DEPRECATION")
    private fun loadBitmap(context: Context, uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }

    private suspend fun recognizeText(image: InputImage): Text =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { text ->
                    if (cont.isActive) cont.resume(text)
                }
                .addOnFailureListener {
                    // Return empty parse on failure so user can still tap-edit
                    recognizer.close()
                    if (cont.isActive) {
                        throw it
                    }
                }
        }

    fun parseVisionText(visionText: Text, bullMode: BullMode): OcrParseResult {
        val raw = visionText.text
        if (raw.isBlank()) {
            return OcrParseResult(
                state = CricketGameState(bullMode = bullMode),
                rawText = "",
                summary = "No text detected in photo. Use the quick-tap board below to set marks.",
                detectedTargets = 0
            )
        }

        val allElements = visionText.textBlocks.flatMap { block ->
            block.lines.flatMap { line -> line.elements }
        }

        // Locate target row anchors (20, 19, 18, 17, 16, 15, Bull)
        val targetAnchors = mutableMapOf<CricketTarget, Pair<Int, Int>>() // target -> (centerX, centerY)
        for (el in allElements) {
            val txt = el.text.trim().uppercase()
            val box = el.boundingBox ?: continue
            val target = matchTargetToken(txt)
            if (target != null && !targetAnchors.containsKey(target)) {
                targetAnchors[target] = box.centerX() to box.centerY()
            }
        }

        val p1Marks = CricketTarget.entries.associateWith { 0 }.toMutableMap()
        val p2Marks = CricketTarget.entries.associateWith { 0 }.toMutableMap()

        val medianCenterX = if (targetAnchors.isNotEmpty()) {
            targetAnchors.values.map { it.first }.sorted()[targetAnchors.size / 2]
        } else {
            500
        }

        // Match mark tokens on the same horizontal row as each detected target
        for ((target, anchor) in targetAnchors) {
            val (_, anchorY) = anchor
            val rowTolerance = 45
            val rowElements = allElements.filter { el ->
                val box = el.boundingBox ?: return@filter false
                abs(box.centerY() - anchorY) <= rowTolerance &&
                    matchTargetToken(el.text.trim().uppercase()) == null
            }

            val leftTokens = rowElements.filter { (it.boundingBox?.centerX() ?: 0) < medianCenterX }
            val rightTokens = rowElements.filter { (it.boundingBox?.centerX() ?: 0) > medianCenterX }

            p1Marks[target] = inferMarksFromTokens(leftTokens.map { it.text })
            p2Marks[target] = inferMarksFromTokens(rightTokens.map { it.text })
        }

        // Attempt to extract P1 and P2 scores from numeric elements not matching 15..20
        val scoreCandidates = allElements.mapNotNull { el ->
            val num = el.text.trim().toIntOrNull() ?: return@mapNotNull null
            val box = el.boundingBox ?: return@mapNotNull null
            if (num in listOf(15, 16, 17, 18, 19, 20)) return@mapNotNull null
            if (num < 0 || num > 1500) return@mapNotNull null
            Triple(num, box.centerX(), box.height())
        }.sortedByDescending { it.third } // largest font size first

        val p1Score = scoreCandidates.firstOrNull { it.second < medianCenterX }?.first ?: 0
        val p2Score = scoreCandidates.firstOrNull { it.second > medianCenterX }?.first ?: 0

        val state = CricketGameState(
            player = PlayerBoardState(marks = p1Marks, score = p1Score),
            opponent = PlayerBoardState(marks = p2Marks, score = p2Score),
            bullMode = bullMode
        )

        val summary = if (targetAnchors.isEmpty()) {
            "OCR read text, but couldn't align Cricket rows automatically. Tap any cell below to adjust."
        } else {
            "Detected ${targetAnchors.size}/7 target rows (P1: $p1Score pts, P2: $p2Score pts). Verify marks below."
        }

        return OcrParseResult(
            state = state,
            rawText = raw,
            summary = summary,
            detectedTargets = targetAnchors.size
        )
    }

    private fun matchTargetToken(token: String): CricketTarget? = when (token) {
        "20" -> CricketTarget.T20
        "19" -> CricketTarget.T19
        "18" -> CricketTarget.T18
        "17" -> CricketTarget.T17
        "16" -> CricketTarget.T16
        "15" -> CricketTarget.T15
        "B", "BULL", "25", "DB" -> CricketTarget.BULL
        else -> null
    }

    private fun inferMarksFromTokens(tokens: List<String>): Int {
        if (tokens.isEmpty()) return 0
        val joined = tokens.joinToString("").uppercase()
        return when {
            joined.contains("CLOSED") || joined.contains("⊗") || joined.contains("O") ||
                joined.contains("0") || joined.contains("3") || joined.contains("●") -> 3
            joined.contains("X") || joined.contains("2") -> 2
            joined.contains("/") || joined.contains("\\") || joined.contains("|") ||
                joined.contains("I") || joined.contains("1") -> 1
            else -> 0
        }
    }
}

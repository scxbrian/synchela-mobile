package ke.co.scxlabs.synchela.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import ke.co.scxlabs.synchela.core.scan.ReceiptReader
import ke.co.scxlabs.synchela.core.scan.ReceiptText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

/** ML Kit, through Google Play services: on the phone, no network, nothing uploaded. */
class AndroidReceiptReader : ReceiptReader {
    override val available = true

    private val text by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val qr by lazy {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }

    override suspend fun read(jpeg: ByteArray): ReceiptText {
        val bitmap = withContext(Dispatchers.Default) { decode(jpeg) } ?: error("That photo couldn't be opened.")
        val image = InputImage.fromBitmap(bitmap, 0)
        val found = text.process(image).await()
        val code = runCatching { qr.process(image).await().firstOrNull()?.rawValue }.getOrNull()
        return ReceiptText(rows(found), code?.trim()?.takeIf { it.isNotEmpty() })
    }

    /** Large photos are shrunk: OCR needs ~2000px on the long side, not 4000. */
    private fun decode(jpeg: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    companion object {
        /**
         * ML Kit groups text into blocks, often by column: every label, then every amount. A
         * receipt is read by rows ("TOTAL ... 1,450.00"), so lines are regrouped by height.
         */
        fun rows(found: Text): String {
            val lines = found.textBlocks.flatMap { it.lines }.mapNotNull { l -> l.boundingBox?.let { it to l.text } }
            if (lines.isEmpty()) return found.text
            val height = lines.map { it.first.height() }.sorted()[lines.size / 2].coerceAtLeast(1)
            val rows = mutableListOf<MutableList<Pair<android.graphics.Rect, String>>>()
            for (line in lines.sortedBy { it.first.centerY() }) {
                val row = rows.lastOrNull()
                if (row != null && abs(row.map { it.first.centerY() }.average() - line.first.centerY()) < height * 0.6) row += line else rows += mutableListOf(line)
            }
            return rows.joinToString("\n") { row -> row.sortedBy { it.first.left }.joinToString("   ") { it.second } }
        }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}

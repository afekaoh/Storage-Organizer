package com.adam.storageorganizer.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.TypedValue
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class BarcodeKind { QR, CODE128 }

/** Generate a barcode bitmap (QR or CODE_128). */
fun generateBarcodeBitmap(value: String, kind: BarcodeKind, width: Int, height: Int): Bitmap {
    val format = when (kind) {
        BarcodeKind.QR -> BarcodeFormat.QR_CODE
        BarcodeKind.CODE128 -> BarcodeFormat.CODE_128
    }
    val matrix: BitMatrix = MultiFormatWriter().encode(value, format, width, height)
    return bitMatrixToBitmap(matrix)
}

/** Make a labeled bitmap: barcode on top, centered label below. */
fun makeLabeledBarcodeBitmap(
    context: Context,
    value: String,
    label: String,
    kind: BarcodeKind,
    barcodeWidth: Int,
    barcodeHeight: Int,
    textSizeSp: Float = 16f,
    verticalPaddingDp: Float = 12f,
): Bitmap {
    // 1) Base barcode (pure black/white)
    val barcodeBmp = generateBarcodeBitmap(value, kind, barcodeWidth, barcodeHeight)

    // 2) Prepare text paint (auto-shrink to fit width)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = spToPx(context, textSizeSp)
    }

    val paddingPx = dpToPx(context, verticalPaddingDp).toInt()

    // Shrink text until it fits within contentWidth (leave small side margins)
    val contentWidth = barcodeWidth - dpToPx(context, 12f) * 2
    while (paint.measureText(label) > contentWidth && paint.textSize > spToPx(context, 10f)) {
        paint.textSize *= 0.9f
    }

    // Text metrics
    val fm = paint.fontMetrics
    val textHeight = (fm.descent - fm.ascent).toInt()

    // 3) Compose final bitmap: white background
    val totalHeight = barcodeHeight + paddingPx + textHeight + paddingPx
    val outBmp = createBitmap(barcodeWidth, totalHeight)
    val canvas = Canvas(outBmp)
    canvas.drawColor(Color.WHITE)

    // 4) Draw barcode centered at top
    val barcodeLeft = ((barcodeWidth - barcodeBmp.width) / 2f)
    canvas.drawBitmap(barcodeBmp, barcodeLeft, 0f, null)

    // 5) Draw label centered under barcode
    val textX = barcodeWidth / 2f
    val textBaseline = barcodeHeight + paddingPx - fm.ascent // baseline y
    canvas.drawText(label, textX, textBaseline, paint)

    return outBmp
}

/** PNG bytes of labeled barcode (convenience). */
fun makeLabeledBarcodePng(
    context: Context,
    value: String,
    label: String,
    kind: BarcodeKind,
    barcodeWidth: Int,
    barcodeHeight: Int,
): ByteArray = bitmapToPng(makeLabeledBarcodeBitmap(context, value, label, kind, barcodeWidth, barcodeHeight))

private const val BARCODE_WIDTH_QR = 600
private const val BARCODE_HEIGHT_QR = 600
private const val BARCODE_WIDTH_CODE128 = 1024
private const val BARCODE_HEIGHT_CODE128 = 256

/** Cache labeled PNG; returns the file (reuses if exists). */
fun cacheLabeledBarcodePng(
    context: Context,
    value: String,
    label: String,
    kind: BarcodeKind,
): File {
    val file = File(context.cacheDir, labeledBarcodeFileName(value, label, kind))
    val barcodeWidth = if (kind == BarcodeKind.QR) BARCODE_WIDTH_QR else BARCODE_WIDTH_CODE128
    val barcodeHeight = if (kind == BarcodeKind.QR) BARCODE_HEIGHT_QR else BARCODE_HEIGHT_CODE128
    if (file.exists() && file.length() > 0L) return file
    val bytes = makeLabeledBarcodePng(context, value, label, kind, barcodeWidth, barcodeHeight)
    FileOutputStream(file).use { it.write(bytes) }
    return file
}

/** Return cached labeled PNG if present. */
fun getCachedLabeledBarcodePng(context: Context, value: String, label: String, kind: BarcodeKind): ByteArray? {
    val file = File(context.cacheDir, labeledBarcodeFileName(value, label, kind))
    return if (file.exists()) FileInputStream(file).use { it.readBytes() } else null
}

/** ---- Existing helpers (unchanged + a couple of new ones) ---- */

private fun bitMatrixToBitmap(matrix: BitMatrix): Bitmap {
    val w = matrix.width
    val h = matrix.height
    val bmp = createBitmap(w, h)
    for (x in 0 until w) for (y in 0 until h) {
        bmp[x, y] = if (matrix[x, y]) Color.BLACK else Color.WHITE
    }
    return bmp
}

fun bitmapToPng(bmp: Bitmap): ByteArray {
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
}

/** Include kind + label in cache filename so previews switch correctly. */
fun labeledBarcodeFileName(value: String, label: String, kind: BarcodeKind): String {
    val safeBase = value.uppercase().replace("[^A-Z0-9\\-_.]".toRegex(), "_").take(48)
    val safeLabel = label.uppercase().replace("[^A-Z0-9\\-_.]".toRegex(), "_").take(12)
    return "${safeBase}_${kind.name}_$safeLabel.png"
}

/** Save PNG to Downloads/Barcodes and return the Uri. */
fun savePngToDownloads(context: Context, fileName: String, bytes: ByteArray): Uri? {
    val resolver = context.contentResolver
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    } else {
        MediaStore.Files.getContentUri("external")
    }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Barcodes")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    val uri = resolver.insert(collection, values) ?: return null
    resolver.openOutputStream(uri)?.use { it.write(bytes) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri
}

/** dp/sp helpers */
private fun dpToPx(context: Context, dp: Float) =
    dp * context.resources.displayMetrics.density

private fun spToPx(context: Context, sp: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, context.resources.displayMetrics)

public fun getBarcode(name: String): String {
    return name.uppercase()
        .replace("\\s+".toRegex(), "-")
        .take(32) + "-" + (System.currentTimeMillis() % 10_000).toString().padStart(4, '0')
}
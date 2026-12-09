package com.example.data.file

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.model.AttachedFile
import com.example.data.model.GeneratedFileAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object FileHelper {

    private const val MAX_TEXT_CHARS = 120_000
    private const val MAX_PDF_BYTES = 18 * 1024 * 1024
    private const val MAX_IMAGE_DIMENSION = 1536

    private val FILE_TAG_REGEX = Regex(
        """\[NOXSZ_FILE:([^\]]+)\]\s*\n?(.*?)\n?\[/NOXSZ_FILE\]""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val OPEN_FILE_TAG_REGEX = Regex(
        """\[NOXSZ_FILE:([^\]]+)\]\s*\n?(.*)$""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    suspend fun readPickedFile(context: Context, uri: Uri): AttachedFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var fileName = "archivo"
        var fileSize = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
                }
            }

        val mimeType = resolver.getType(uri) ?: guessMimeType(fileName)

        if (mimeType.startsWith("image/")) {
            val bitmap = decodeScaledBitmap(context, uri)
                ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada.")
            return@withContext AttachedFile(
                name = fileName,
                mimeType = mimeType,
                sizeBytes = fileSize,
                bitmap = bitmap
            )
        }

        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
        val actualSize = if (fileSize > 0L) fileSize else rawBytes.size.toLong()

        if (mimeType == "application/pdf" || fileName.lowercase().endsWith(".pdf")) {
            if (rawBytes.size > MAX_PDF_BYTES) {
                throw IllegalStateException("El archivo PDF supera el límite de 18 MB.")
            }
            return@withContext AttachedFile(
                name = fileName,
                mimeType = "application/pdf",
                sizeBytes = actualSize,
                pdfBytes = rawBytes
            )
        }

        if (isLikelyBinary(rawBytes)) {
            throw IllegalStateException(
                "Este archivo binario ($mimeType) no es legible directamente como texto, imagen o PDF."
            )
        }

        val fullText = rawBytes.toString(Charsets.UTF_8)
        val isTruncated = fullText.length > MAX_TEXT_CHARS
        val clipped = if (isTruncated) fullText.take(MAX_TEXT_CHARS) else fullText
        val lineCount = if (clipped.isEmpty()) 0 else clipped.lines().size

        AttachedFile(
            name = fileName,
            mimeType = mimeType,
            sizeBytes = actualSize,
            textContent = clipped,
            isTruncated = isTruncated,
            lineCount = lineCount
        )
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > MAX_IMAGE_DIMENSION * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null
        val largest = max(decoded.width, decoded.height)
        if (largest <= MAX_IMAGE_DIMENSION) return decoded
        val scale = MAX_IMAGE_DIMENSION.toFloat() / largest.toFloat()
        val w = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val h = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }

    private fun isLikelyBinary(bytes: ByteArray): Boolean {
        val sampleSize = minOf(bytes.size, 2048)
        if (sampleSize == 0) return false
        var suspicious = 0
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F && b != 0x1B)) {
                suspicious++
            }
        }
        return suspicious > sampleSize * 0.15
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "txt", "log" -> "text/plain"
            "md" -> "text/markdown"
            "lua", "luau" -> "text/x-lua"
            "kt", "kts" -> "text/x-kotlin"
            "py" -> "text/x-python"
            "js", "ts" -> "text/javascript"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "csv" -> "text/csv"
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "text/plain"
        }
    }

    suspend fun saveBitmapToAppStorage(context: Context, bitmap: Bitmap, prefix: String = "noxsz"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "generated_images").apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) null else BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun writeTextToUri(context: Context, uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("No se pudo guardar el archivo.")
    }

    suspend fun writeImagePathToUri(context: Context, uri: Uri, sourcePath: String) = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        if (!src.exists()) throw IllegalStateException("La imagen ya no está disponible en disco.")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            src.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("No se pudo guardar la imagen.")
    }

    fun shareTextFile(context: Context, fileName: String, content: String) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(sharedDir, safeName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safeName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir $safeName"))
    }

    fun shareImageFile(context: Context, imagePath: String) {
        val file = File(imagePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir imagen"))
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.1f KB", kb)
            else -> "$bytes B"
        }
    }

    fun parseNoxszFiles(rawText: String, isStreaming: Boolean): Pair<String, List<GeneratedFileAttachment>> {
        val files = mutableListOf<GeneratedFileAttachment>()
        var cleaned = FILE_TAG_REGEX.replace(rawText) { match ->
            val name = match.groupValues[1].trim().ifEmpty { "archivo.txt" }
            val body = match.groupValues[2].trim('\n', '\r')
            val ext = name.substringAfterLast('.', "txt").lowercase()
            files.add(
                GeneratedFileAttachment(
                    fileName = name,
                    extension = ext,
                    content = body
                )
            )
            ""
        }

        if (isStreaming) {
            cleaned = OPEN_FILE_TAG_REGEX.replace(cleaned) { match ->
                val name = match.groupValues[1].trim().ifEmpty { "archivo.txt" }
                "\n\n*Preparando archivo `$name`…*"
            }
        }

        return cleaned.trim() to files
    }
}

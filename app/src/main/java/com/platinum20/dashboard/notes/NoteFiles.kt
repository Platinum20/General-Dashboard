package com.platinum20.dashboard.notes

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * I file dentro le note (idea 9, Antonio 2026-12-08): un PDF o un altro file scelto dal telefono viene copiato fra i
 * file di Canvas (così resta anche se l'originale sparisce) e la nota tiene la riga `[nome](file:percorso)`.
 * Il PDF si sfoglia dentro Canvas ([pages]); il suo testo, letto come le foto, si trova con Cerca ([NotePhotoText]).
 */
object NoteFiles {
    private const val DIR = "note-files"

    /** Copia il file scelto e restituisce la riga da mettere nella nota; null se non si legge. */
    suspend fun keep(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            val dir = File(context.filesDir, DIR).apply { mkdirs() }
            val out = File(dir, "${System.currentTimeMillis()}-${NoteBlocks.safeName(name)}")
            context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
            NoteBlocks.fileLine(name, out.absolutePath)
        }.getOrNull()
    }

    /** Le pagine di un PDF, null se non è un PDF che si apre. */
    suspend fun pageCount(path: String): Int? = withContext(Dispatchers.IO) {
        runCatching { open(path).use { (_, r) -> r.pageCount } }.getOrNull()
    }

    private class Opened(val fd: ParcelFileDescriptor, val renderer: PdfRenderer) : AutoCloseable {
        operator fun component1() = fd
        operator fun component2() = renderer
        override fun close() {
            runCatching { renderer.close() }
            runCatching { fd.close() }
        }
    }

    private fun open(path: String) = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY).let { Opened(it, PdfRenderer(it)) }

    /** PdfRenderer disegna una pagina alla volta. */
    private val lock = Mutex()

    /** La pagina [index] larga [width] pixel, su fondo bianco. */
    suspend fun page(path: String, index: Int, width: Int): Bitmap? = lock.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                open(path).use { (_, r) ->
                    r.openPage(index).use { p ->
                        val w = width.coerceIn(200, 2400)
                        val h = (w.toFloat() * p.height / p.width).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }.getOrNull()
        }
    }

    /**
     * Il testo di un file per Cerca: i PDF letti pagina per pagina come le foto (al più [maxPages]), i file di testo
     * così come sono. Gli altri non hanno testo.
     */
    suspend fun text(context: Context, path: String, maxPages: Int = 6): String {
        val name = File(path).name
        if (NoteBlocks.isText(name)) return withContext(Dispatchers.IO) { runCatching { File(path).readText().take(20_000) }.getOrDefault("") }
        if (!NoteBlocks.isPdf(name)) return ""
        val count = pageCount(path) ?: return ""
        val dir = File(context.cacheDir, "note-file-ocr").apply { mkdirs() }
        val rows = mutableListOf<String>()
        for (i in 0 until minOf(count, maxPages)) {
            val bmp = page(path, i, 1400) ?: continue
            val tmp = File(dir, "pagina.jpg")
            withContext(Dispatchers.IO) { tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
            bmp.recycle()
            rows += com.platinum20.dashboard.capture.PhotoAttach.rows(context, Uri.fromFile(tmp))
        }
        return rows.joinToString("\n")
    }

    /** Manda il file a un'altra app (Condividi › Manda a…): una copia in cache, l'unica cartella aperta al FileProvider. */
    fun share(context: Context, path: String, name: String) {
        runCatching {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val copy = File(dir, NoteBlocks.safeName(name))
            File(path).copyTo(copy, overwrite = true)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
            val type = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
            val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri(name, uri)
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
    }
}

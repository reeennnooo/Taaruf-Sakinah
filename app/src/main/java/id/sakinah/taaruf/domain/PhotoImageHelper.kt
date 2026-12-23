package id.sakinah.taaruf.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import id.sakinah.taaruf.data.model.NadzorInfo
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Utilitas kompresi foto profil (JPEG -> Data URL Base64), dekode gambar ringan dengan LruCache,
 * serta pemformat nomor & tautan WhatsApp Wali untuk proses Ta'aruf & Nadzor.
 */
object PhotoImageHelper {

    private val bitmapCache = LruCache<Int, ImageBitmap>(36)

    /**
     * Mengonversi foto yang dipilih dari galeri menjadi Data URL JPEG ringan (maks. 560px)
     * agar cepat diunggah & tampil jernih di semua backend (cPanel, Supabase, maupun Mode Demo).
     */
    fun encodeImageUriToDataUrl(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 560,
        quality: Int = 78
    ): String {
        val resolver = context.contentResolver

        // Langkah 1: baca dimensi asli tanpa mengalokasikan seluruh piksel
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) {
            throw IllegalArgumentException("Berkas gambar tidak dapat dibaca. Pilih foto lain.")
        }

        var sampleSize = 1
        while ((srcW / sampleSize) > maxDimensionPx * 2 || (srcH / sampleSize) > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalArgumentException("Gagal membuka gambar dari perangkat.")

        val maxSide = max(decoded.width, decoded.height)
        val scaled: Bitmap = if (maxSide > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
            val matrix = Matrix().apply { postScale(targetW.toFloat() / decoded.width, targetH.toFloat() / decoded.height) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
        scaled.recycle()

        val bytes = output.toByteArray()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    /**
     * Mendekode Data URL Base64 menjadi ImageBitmap Compose dengan cache di memori.
     */
    fun decodeDataUrlToImageBitmap(photoUrl: String): ImageBitmap? {
        val trimmed = photoUrl.trim()
        if (!trimmed.startsWith("data:image/", ignoreCase = true)) return null
        val commaIndex = trimmed.indexOf(',')
        if (commaIndex < 0 || commaIndex + 1 >= trimmed.length) return null

        val cacheKey = trimmed.hashCode()
        bitmapCache.get(cacheKey)?.let { return it }

        return runCatching {
            val base64Part = trimmed.substring(commaIndex + 1)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            bitmapCache.put(cacheKey, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    /**
     * Menormalisasi nomor HP/WA Indonesia ke format internasional tanpa '+' (mis. 0812-3456 -> 628123456).
     */
    fun normalizeWhatsappForWaMe(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        return when {
            digitsOnly.startsWith("620") -> "62" + digitsOnly.drop(3)
            digitsOnly.startsWith("62") -> digitsOnly
            digitsOnly.startsWith("0") -> "62" + digitsOnly.drop(1)
            digitsOnly.startsWith("8") -> "62$digitsOnly"
            else -> digitsOnly
        }
    }

    /**
     * Memformat tampilan nomor WA wali agar mudah dibaca (mis. 0812-3456-7890).
     */
    fun formatDisplayWhatsapp(raw: String): String {
        val clean = raw.trim().replace(Regex("[^0-9+]"), "")
        if (clean.isBlank()) return ""
        val local = when {
            clean.startsWith("+62") -> "0" + clean.drop(3)
            clean.startsWith("62") && clean.length >= 10 -> "0" + clean.drop(2)
            else -> clean
        }
        return if (local.length >= 10) {
            "${local.substring(0, 4)}-${local.substring(4, 8)}-${local.substring(8)}"
        } else {
            local
        }
    }

    /**
     * Membuat tautan WhatsApp resmi `https://wa.me/...` dengan salam sopan kepada wali perempuan
     * beserta jadwal nadzor (hari, tanggal, bulan, jam) bila sudah ditentukan.
     */
    fun buildWaliWhatsappUrl(
        waliWhatsapp: String,
        ikhwanName: String,
        akhwatName: String,
        nadzorInfo: NadzorInfo?
    ): String {
        val waNumber = normalizeWhatsappForWaMe(waliWhatsapp)
        if (waNumber.isBlank()) return ""

        val schedule = nadzorInfo?.formattedSchedule().orEmpty()
        val notes = nadzorInfo?.notes.orEmpty().trim()
        val greeting = buildString {
            append("Assalamu'alaikum warahmatullahi wabarakatuh")
            val waliLabel = nadzorInfo?.waliName.orEmpty().trim()
            if (waliLabel.isNotBlank()) {
                append(" $waliLabel")
            }
            append(". ")
            append("Perkenalkan, saya $ikhwanName dari aplikasi Ta'aruf Sakinah. ")
            append("Alhamdulillah saya dan $akhwatName telah saling cocok dalam proses ta'aruf dan saya telah melihat biodata serta foto beliau. ")
            append("Dengan penuh hormat, saya bermaksud meminta izin silaturahim dan menyampaikan niat baik untuk proses nadzor bersama keluarga/wali.")
            if (schedule.isNotBlank()) {
                append(" InsyaAllah rencana waktu nadzor yang saya ajukan: $schedule.")
            }
            if (notes.isNotBlank()) {
                append(" Catatan: $notes.")
            }
            append(" Mohon arahan dan kesediaan waktu dari Bapak/Wali. Jazakumullahu khairan.")
        }
        val encodedText = URLEncoder.encode(greeting, "UTF-8").replace("+", "%20")
        return "https://wa.me/$waNumber?text=$encodedText"
    }
}

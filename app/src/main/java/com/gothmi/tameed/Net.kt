package com.gothmi.tameed

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

/** ملف حفظ على الجهاز: رابطه للفتح، واسمه، ونوعه. */
class Saved(val uri: Uri, val name: String, val mime: String)

object Net {

    const val UA_TAG = "TameedApp/2.0"

    private fun cookies(url: String): String? = CookieManager.getInstance().getCookie(url)

    fun hasSession(): Boolean = !cookies(BuildConfig.SITE_URL).isNullOrEmpty()

    /** نبضة البرنامج بجلسة المستخدم نفسها: عدد ردود الموردين وآخر وصول. */
    fun pulse(): Pair<Int, String>? {
        val conn = URL(BuildConfig.SITE_URL + "/api/pulse").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.instanceFollowRedirects = false
            cookies(BuildConfig.SITE_URL)?.let { conn.setRequestProperty("Cookie", it) }
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            val replies = JSONObject(text).optJSONObject("replies") ?: return Pair(0, "")
            val last = if (replies.isNull("last")) "" else replies.optString("last", "")
            return Pair(replies.optInt("count", 0), last)
        } catch (_: Exception) {
            return null
        } finally {
            conn.disconnect()
        }
    }

    /** اسم الملف من ترويسة Content-Disposition (ويفهم filename*=UTF-8''). */
    fun fileName(disposition: String?, url: String, mime: String?): String {
        var name: String? = null
        if (disposition != null) {
            val star = Regex("filename\\*\\s*=\\s*(?:UTF-8|utf-8)''([^;]+)").find(disposition)
            if (star != null) {
                name = try { URLDecoder.decode(star.groupValues[1].trim(), "UTF-8") } catch (_: Exception) { null }
            }
            if (name.isNullOrBlank()) {
                val plain = Regex("filename\\s*=\\s*\"?([^\";]+)\"?").find(disposition)
                if (plain != null) name = plain.groupValues[1].trim()
            }
        }
        if (name.isNullOrBlank()) {
            val path = Uri.parse(url).lastPathSegment ?: "file"
            name = if (path.contains('.')) path else path + extFor(mime)
        }
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(120)
    }

    fun extFor(mime: String?): String {
        val clean = mime?.substringBefore(';')?.trim()?.lowercase()
        return when (clean) {
            "application/pdf" -> ".pdf"
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> ".xlsx"
            null, "" -> ""
            else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(clean)?.let { ".$it" } ?: ""
        }
    }

    fun mimeFor(name: String, given: String?): String {
        val clean = given?.substringBefore(';')?.trim()
        if (!clean.isNullOrEmpty() && clean != "application/octet-stream") return clean
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> "application/pdf"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    /** ينزل ملفا من الموقع بجلسة المستخدم ويحفظه في «التنزيلات». يعمل خارج الخيط الرئيسي. */
    fun download(ctx: Context, url: String, userAgent: String): Saved {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 20000
            conn.readTimeout = 120000
            cookies(url)?.let { conn.setRequestProperty("Cookie", it) }
            conn.setRequestProperty("User-Agent", userAgent)
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = (conn.errorStream ?: conn.inputStream)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                val why = try { JSONObject(err).optString("error") } catch (_: Exception) { "" }
                throw IOException(why.ifBlank { "تعذر تنزيل الملف ($code)" })
            }
            val name = fileName(conn.getHeaderField("Content-Disposition"), url, conn.contentType)
            val mime = mimeFor(name, conn.contentType)
            val bytes = conn.inputStream.use { it.readBytes() }
            return save(ctx, name, mime, bytes)
        } finally {
            conn.disconnect()
        }
    }

    /** يحفظ البايتات في مجلد التنزيلات العام (أندرويد 10 فأحدث) أو مجلد التطبيق. */
    fun save(ctx: Context, name: String, mime: String, bytes: ByteArray): Saved {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Tameed")
            }
            val resolver = ctx.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("تعذر حفظ الملف")
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IOException("تعذر حفظ الملف")
            return Saved(uri, name, mime)
        }
        val dir = File(ctx.getExternalFilesDir(null), "Download").apply { mkdirs() }
        var file = File(dir, name)
        var n = 1
        while (file.exists()) {
            val base = name.substringBeforeLast('.')
            val ext = name.substringAfterLast('.', "")
            file = File(dir, if (ext.isEmpty()) "$base ($n)" else "$base ($n).$ext")
            n++
        }
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        return Saved(uri, file.name, mime)
    }

    /** ملف مؤقت للعرض فقط (مثل معاينة PDF قبل الاستيراد) */
    fun temp(ctx: Context, name: String, mime: String, bytes: ByteArray): Saved {
        val dir = File(ctx.cacheDir, "view").apply { mkdirs() }
        val file = File(dir, name)
        file.writeBytes(bytes)
        return Saved(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file), name, mime)
    }
}

package com.gothmi.tameed.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** خطأ من الخادم برسالته العربية كما كتبها الخادم. */
class ApiException(val status: Int, message: String) : Exception(message)

/**
 * الاتصال بالموقع: نفس نداءات صفحة البرنامج (/api/...) ونفس كعكة الجلسة.
 * لا مكتبات خارجية: HttpURLConnection و org.json المضمنان في أندرويد.
 */
class Api(context: Context, private val baseUrl: String) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tameed_session", Context.MODE_PRIVATE)

    /** كعكات الموقع (sp_session وغيرها) محفوظة بين فتحات التطبيق. */
    private val cookies: MutableMap<String, String> = loadCookies()

    /** رقم الطلب الذي تعرضه الشاشة: يرسل مع كل نداء كما تفعل صفحة البرنامج. */
    @Volatile var orderHeader: String? = null

    /** شركة الجلسة: يرسل مع كل نداء. */
    @Volatile var companyHeader: String? = null

    /** يستدعى حين تنتهي الجلسة (401). */
    @Volatile var onUnauthorized: (() -> Unit)? = null

    val hasSession: Boolean get() = cookies.containsKey(SESSION_COOKIE)

    val site: String get() = baseUrl

    private fun loadCookies(): MutableMap<String, String> {
        val out = mutableMapOf<String, String>()
        val raw = prefs.getString("cookies", null) ?: return out
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.getString(k)
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun saveCookies() {
        val obj = JSONObject()
        synchronized(cookies) { for ((k, v) in cookies) obj.put(k, v) }
        prefs.edit().putString("cookies", obj.toString()).apply()
    }

    fun clearSession() {
        synchronized(cookies) { cookies.clear() }
        orderHeader = null
        companyHeader = null
        prefs.edit().remove("cookies").apply()
    }

    private fun readSetCookies(conn: HttpURLConnection) {
        val headers = conn.headerFields ?: return
        var changed = false
        for ((name, values) in headers) {
            if (name == null || !name.equals("Set-Cookie", ignoreCase = true)) continue
            for (line in values) {
                val first = line.split(";").firstOrNull()?.trim() ?: continue
                val eq = first.indexOf('=')
                if (eq <= 0) continue
                val key = first.substring(0, eq).trim()
                val value = first.substring(eq + 1).trim().trim('"')
                val expired = line.contains("Max-Age=0", ignoreCase = true) ||
                    line.contains("expires=Thu, 01 Jan 1970", ignoreCase = true) || value.isEmpty()
                synchronized(cookies) {
                    if (expired) cookies.remove(key) else cookies[key] = value
                }
                changed = true
            }
        }
        if (changed) saveCookies()
    }

    private fun cookieHeader(): String =
        synchronized(cookies) { cookies.entries.joinToString("; ") { "${it.key}=${it.value}" } }

    /** نداء عام يرجع JSON (كائن). */
    suspend fun call(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) { callBlocking(method, path, body) }

    fun callBlocking(method: String, path: String, body: JSONObject? = null): JSONObject {
        val conn = (URL(baseUrl + "/api" + path).openConnection() as HttpURLConnection)
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20000
            conn.readTimeout = 60000
            conn.useCaches = false
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Accept-Language", "ar")
            conn.setRequestProperty("User-Agent", "TameedAndroid/1.0")
            val c = cookieHeader()
            if (c.isNotEmpty()) conn.setRequestProperty("Cookie", c)
            orderHeader?.let { conn.setRequestProperty("X-Order", it) }
            companyHeader?.let { conn.setRequestProperty("X-Company", it) }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            readSetCookies(conn)
            val stream = if (status in 200..399) conn.inputStream else conn.errorStream
            val text = stream?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            val json = try {
                if (text.trim().startsWith("{")) JSONObject(text) else JSONObject()
            } catch (_: Exception) {
                JSONObject()
            }
            if (status == 401 && path != "/login") {
                clearSession()
                onUnauthorized?.invoke()
                throw ApiException(401, json.optString("error").ifEmpty { "انتهت الجلسة. سجل الدخول من جديد." })
            }
            if (status >= 400) {
                var why = json.optString("error")
                if (why.isEmpty()) {
                    val detail = json.opt("detail")
                    why = when (detail) {
                        is String -> detail
                        is JSONArray -> (0 until detail.length())
                            .mapNotNull { detail.optJSONObject(it)?.optString("msg") }
                            .filter { it.isNotEmpty() }.joinToString("، ")
                        else -> ""
                    }
                }
                if (why.isEmpty()) why = when (status) {
                    413 -> "الملف أكبر من المسموح برفعه على الخادم."
                    in 500..599 -> "الخادم لا يستجيب الآن. حاول بعد قليل. ($status)"
                    else -> "تعذر تنفيذ الطلب. ($status)"
                }
                throw ApiException(status, why)
            }
            return json
        } catch (e: IOException) {
            throw ApiException(0, "تعذر الاتصال بالموقع. تأكد من الإنترنت ثم حاول مرة أخرى.")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun get(path: String): JSONObject = call("GET", path)
    suspend fun post(path: String, body: JSONObject = JSONObject()): JSONObject = call("POST", path, body)

    companion object {
        const val SESSION_COOKIE = "sp_session"
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    }
}

/** بناء جسم JSON مختصر: json("item" to "x", "qty" to "2"). */
fun json(vararg pairs: Pair<String, Any?>): JSONObject {
    val o = JSONObject()
    for ((k, v) in pairs) {
        when (v) {
            null -> o.put(k, JSONObject.NULL)
            is Collection<*> -> o.put(k, JSONArray(v.toList()))
            else -> o.put(k, v)
        }
    }
    return o
}

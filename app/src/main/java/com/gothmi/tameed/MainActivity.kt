package com.gothmi.tameed

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.gothmi.tameed.work.RepliesWorker
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private lateinit var root: FrameLayout
    private lateinit var web: WebView
    private lateinit var splash: LinearLayout
    private lateinit var errorBox: LinearLayout
    private lateinit var errorText: TextView
    private lateinit var progress: ProgressBar
    private var firstLoad = true
    private var mainFailed = false
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var injectedAtStart = false

    private val site = Uri.parse(BuildConfig.SITE_URL)
    private val startUrl = BuildConfig.SITE_URL + "/dashboard"

    private val pickFiles = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val cb = fileCallback
        fileCallback = null
        if (cb == null) return@registerForActivityResult
        var uris: Array<Uri>? = null
        val data = res.data
        if (res.resultCode == Activity.RESULT_OK && data != null) {
            val clip = data.clipData
            uris = if (clip != null && clip.itemCount > 0) {
                Array(clip.itemCount) { clip.getItemAt(it).uri }
            } else {
                data.data?.let { arrayOf(it) }
            }
        }
        cb.onReceiveValue(uris)
    }

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        buildViews()
        setupWeb()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goBack()
        })
        val restored = savedInstanceState != null && web.restoreState(savedInstanceState) != null
        if (!restored) web.loadUrl(urlFromIntent(intent) ?: startUrl)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        urlFromIntent(intent)?.let { web.loadUrl(it) }
    }

    /** رابط من إشعار أو من رابط البرنامج خارج التطبيق */
    private fun urlFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.getStringExtra(EXTRA_OPEN) == "replies") return startUrl
        val data = intent.data ?: return null
        return if (isOurs(data)) data.toString() else null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onPause() {
        web.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        (web.parent as? ViewGroup)?.removeView(web)
        web.destroy()
        super.onDestroy()
    }

    // ================= الواجهة =================

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildViews() {
        root = FrameLayout(this)
        root.setBackgroundColor(NAVY)
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL

        web = WebView(this)
        web.setBackgroundColor(Color.TRANSPARENT)
        root.addView(web, FrameLayout.LayoutParams(-1, -1))

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(GOLD)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
            visibility = View.GONE
        }
        root.addView(progress, FrameLayout.LayoutParams(-1, dp(3), Gravity.TOP))

        // شاشة البداية: الشعار على الكحلي حتى تظهر الصفحة الأولى
        splash = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(NAVY)
            isClickable = true
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_launcher_foreground) },
                LinearLayout.LayoutParams(dp(160), dp(160)))
            addView(TextView(context).apply {
                text = "تعميد"
                setTextColor(Color.WHITE)
                textSize = 26f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = "إدارة المشتريات ومقارنة أسعار الموردين"
                setTextColor(Color.argb(190, 255, 255, 255))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, dp(24))
            })
            addView(ProgressBar(context).apply {
                indeterminateTintList = android.content.res.ColorStateList.valueOf(GOLD)
            }, LinearLayout.LayoutParams(dp(36), dp(36)))
        }
        root.addView(splash, FrameLayout.LayoutParams(-1, -1))

        // لا اتصال: رسالة وزر إعادة المحاولة
        errorText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(20))
        }
        val retry = Button(this).apply {
            text = "إعادة المحاولة"
            setTextColor(NAVY)
            textSize = 15f
            isAllCaps = false
            background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(GOLD) }
            setPadding(dp(28), dp(10), dp(28), dp(10))
            setOnClickListener { retry() }
        }
        errorBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(NAVY)
            isClickable = true
            visibility = View.GONE
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_launcher_foreground) },
                LinearLayout.LayoutParams(dp(120), dp(120)))
            addView(errorText)
            addView(retry)
        }
        root.addView(errorBox, FrameLayout.LayoutParams(-1, -1))

        setContentView(root)

        // الحواف: شريط الحالة وشريط التنقل ولوحة المفاتيح
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            insets
        }
        setBars(NAVY)
    }

    /** لون خلفية الصفحة يمتد خلف شريط الحالة وشريط التنقل */
    private fun setBars(color: Int) {
        root.setBackgroundColor(color)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = color
            window.navigationBarColor = color
        }
        val light = luminance(color) > 0.6
        val ctl = WindowInsetsControllerCompat(window, root)
        ctl.isAppearanceLightStatusBars = light
        ctl.isAppearanceLightNavigationBars = light
    }

    private fun luminance(c: Int): Double =
        (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0

    private fun showError(message: String) {
        errorText.text = message
        errorBox.visibility = View.VISIBLE
        splash.visibility = View.GONE
    }

    private fun retry() {
        errorBox.visibility = View.GONE
        mainFailed = false
        val url = web.url
        if (url.isNullOrEmpty() || url.startsWith("about:") || url.startsWith("data:")) web.loadUrl(startUrl) else web.reload()
    }

    private fun online(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return true
        return cm.activeNetwork != null
    }

    // ================= المتصفح =================

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWeb() {
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(web, true)

        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.setSupportMultipleWindows(true)
        s.setSupportZoom(false)
        s.builtInZoomControls = false
        s.displayZoomControls = false
        s.textZoom = 100
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.allowFileAccess = false
        s.allowContentAccess = true
        s.mediaPlaybackRequiresUserGesture = true
        s.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.userAgentString = s.userAgentString + " " + Net.UA_TAG

        web.isVerticalScrollBarEnabled = false
        web.overScrollMode = View.OVER_SCROLL_NEVER
        web.addJavascriptInterface(Bridge(), Inject.BRIDGE)

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            try {
                WebViewCompat.addDocumentStartJavaScript(web, Inject.SCRIPT, setOf(BuildConfig.SITE_URL))
                injectedAtStart = true
            } catch (_: Exception) {
            }
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                return route(request.url, fromMain = true)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String?) {
                progress.visibility = View.GONE
                if (!injectedAtStart) view.evaluateJavascript(Inject.SCRIPT, null)
                if (!mainFailed) {
                    errorBox.visibility = View.GONE
                    if (firstLoad && url != null && !url.startsWith("about:")) {
                        firstLoad = false
                        splash.animate().alpha(0f).setDuration(250).withEndAction {
                            splash.visibility = View.GONE
                        }.start()
                    }
                }
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                mainFailed = true
                showError(
                    if (online()) "تعذر فتح البرنامج الآن. حاول بعد قليل."
                    else "لا يوجد اتصال بالإنترنت.\nتأكد من الاتصال ثم أعد المحاولة."
                )
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                recreate()
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                if (newProgress >= 100) progress.visibility = View.GONE
            }

            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams,
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try {
                    val intent = params.createIntent()
                    if (params.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    pickFiles.launch(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    fileCallback = null
                    toast("لا يوجد تطبيق لاختيار الملفات")
                    false
                }
            }

            /** window.open: نافذة مؤقتة تلتقط الرابط ثم ترسله إلى مكانه (واتساب، ملف، أو الصفحة نفسها) */
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val child = WebView(this@MainActivity)
                child.settings.javaScriptEnabled = true
                child.settings.userAgentString = web.settings.userAgentString
                var done = false
                fun handle(uri: Uri?): Boolean {
                    if (uri == null || done) return true
                    val u = uri.toString()
                    if (u.isEmpty() || u.startsWith("about:")) return false
                    done = true
                    if (isOurs(uri) && !isFile(uri)) web.loadUrl(u) else route(uri, fromMain = false)
                    child.post { child.stopLoading(); child.destroy() }
                    return true
                }
                child.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean =
                        handle(request.url)

                    override fun onPageStarted(v: WebView, url: String?, favicon: Bitmap?) {
                        if (url != null) handle(Uri.parse(url))
                    }
                }
                val transport = resultMsg.obj as WebView.WebViewTransport
                transport.webView = child
                resultMsg.sendToTarget()
                return true
            }
        }

        web.setDownloadListener { url, userAgent, _, _, _ ->
            if (url.startsWith("blob:") || url.startsWith("data:")) {
                toast("تعذر حفظ الملف")
            } else {
                download(url, userAgent)
            }
        }
    }

    private fun isOurs(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        val mine = site.host?.lowercase() ?: return false
        return (uri.scheme == "https" || uri.scheme == "http") && (host == mine || host == "www.$mine")
    }

    /** روابط ملفات البرنامج: تنزل وتفتح بدل عرضها في الصفحة */
    private fun isFile(uri: Uri): Boolean {
        val p = uri.path ?: return false
        return p.endsWith(".pdf") || p.startsWith("/api/export") || p.startsWith("/api/pdf") ||
            p.startsWith("/api/directory/export") || p.startsWith("/api/audit/export") ||
            p.startsWith("/api/backup/download") || p.startsWith("/api/supplier-file") ||
            (p.startsWith("/api/exports/") && p.endsWith("/file"))
    }

    /** أين يذهب الرابط: true = عولج خارج الصفحة */
    private fun route(uri: Uri, fromMain: Boolean): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (isOurs(uri)) {
            if (isFile(uri)) {
                download(uri.toString(), web.settings.userAgentString)
                return true
            }
            return false
        }
        if (scheme == "intent") {
            try {
                val i = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                startActivity(i)
            } catch (_: Exception) {
                toast("لا يوجد تطبيق لفتح الرابط")
            }
            return true
        }
        if (scheme == "blob" || scheme == "data" || scheme == "about" || scheme == "javascript") return !fromMain
        // واتساب والاتصال والبريد والمواقع الأخرى: خارج التطبيق
        openExternal(uri)
        return true
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            toast(if (uri.host?.contains("wa.me") == true) "ثبت واتساب أولا" else "لا يوجد تطبيق لفتح الرابط")
        }
    }

    // ================= الملفات =================

    private fun download(url: String, userAgent: String) {
        toast("جار تنزيل الملف…")
        thread {
            try {
                val saved = Net.download(this, url, userAgent)
                runOnUiThread { opened(saved, true) }
            } catch (e: Exception) {
                runOnUiThread { toast(e.message ?: "تعذر تنزيل الملف") }
            }
        }
    }

    private fun opened(saved: Saved, announce: Boolean) {
        if (announce) toast("حفظ في التنزيلات: ${saved.name}")
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(saved.uri, saved.mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(Intent.createChooser(view, saved.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    // ================= الرجوع =================

    private fun goBack() {
        if (errorBox.visibility == View.VISIBLE) {
            finish()
            return
        }
        web.evaluateJavascript(Inject.BACK) { closed ->
            if (closed == "1") return@evaluateJavascript
            // لا رجوع إلى صفحة الدخول بعد الدخول: يخرج من التطبيق
            val list = web.copyBackForwardList()
            val prev = if (list.currentIndex > 0) list.getItemAtIndex(list.currentIndex - 1)?.url else null
            if (web.canGoBack() && prev != null && !prev.contains("/login")) web.goBack() else finish()
        }
    }

    // ================= جسر الصفحة =================

    private inner class Bridge {
        @JavascriptInterface
        fun saveFile(base64: String, name: String, mime: String, open: Boolean) {
            thread {
                try {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    val fname = if (name.isNotBlank()) Net.fileName(null, name, mime)
                                else "tameed" + Net.extFor(mime).ifEmpty { ".bin" }
                    val type = Net.mimeFor(fname, mime)
                    val saved = if (open) Net.temp(this@MainActivity, fname, type, bytes)
                                else Net.save(this@MainActivity, fname, type, bytes)
                    runOnUiThread { opened(saved, !open) }
                } catch (e: Exception) {
                    runOnUiThread { toast(e.message ?: "تعذر حفظ الملف") }
                }
            }
        }

        @JavascriptInterface
        fun copy(text: String) {
            runOnUiThread {
                val cm = getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("تعميد", text))
                if (Build.VERSION.SDK_INT < 33) toast("نسخ")
            }
        }

        @JavascriptInterface
        fun toast(text: String) {
            runOnUiThread { this@MainActivity.toast(text) }
        }

        /** "rgb(15, 61, 107)" أو "rgba(…)" */
        @JavascriptInterface
        fun bars(css: String) {
            val m = Regex("rgba?\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s*,\\s*([\\d.]+))?").find(css) ?: return
            val alpha = m.groupValues[4].toDoubleOrNull() ?: 1.0
            if (alpha < 0.5) return
            val c = Color.rgb(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            runOnUiThread { setBars(c) }
        }
    }

    companion object {
        const val EXTRA_OPEN = RepliesWorker.EXTRA_OPEN
        val NAVY = Color.rgb(15, 61, 107)
        val GOLD = Color.rgb(242, 184, 75)
    }
}

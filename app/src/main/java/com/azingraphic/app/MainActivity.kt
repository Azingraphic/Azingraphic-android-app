package com.azingraphic.app

import android.app.Activity
import android.app.DownloadManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var webContainer: LinearLayout
    private lateinit var homeScreen: View
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private val fileRequestCode = 4102
    private val homeUrl = "https://azingraphic.com/"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.rgb(9, 12, 31))
        }

        webContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))
        }
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return routeUrl(request.url)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    this@MainActivity.progress.progress = newProgress
                    this@MainActivity.progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                }
                override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                    fileCallback?.onReceiveValue(null)
                    fileCallback = callback
                    return try {
                        val intent = params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            type = "*/*"
                            addCategory(Intent.CATEGORY_OPENABLE)
                        }
                        startActivityForResult(intent, fileRequestCode)
                        true
                    } catch (_: Exception) {
                        fileCallback = null
                        false
                    }
                }
            }
            setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                try {
                    val request = DownloadManager.Request(Uri.parse(url))
                    request.addRequestHeader("User-Agent", userAgent)
                    CookieManager.getInstance().getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
                    request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                    request.setDescription("Downloading from AzinGraphic")
                    request.setMimeType(mimeType)
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, contentDisposition, mimeType))
                    (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                    Toast.makeText(this@MainActivity, "دانلود آغاز شد", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "دانلود انجام نشد", Toast.LENGTH_SHORT).show()
                }
            })
        }
        webContainer.addView(progress)
        webContainer.addView(webView)
        root.addView(webContainer, FrameLayout.LayoutParams(-1, -1))

        homeScreen = createHomeScreen()
        root.addView(homeScreen, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
            if (savedInstanceState.getBoolean("show_web", false)) showWebsite()
        }
    }

    private fun createHomeScreen(): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackground(GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 12, 34), Color.rgb(25, 18, 61), Color.rgb(10, 16, 42))
            ))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(34), dp(24), dp(28))
        }

        val brand = TextView(this).apply {
            text = "AG"
            textSize = 34f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(112, 83, 255), Color.rgb(38, 190, 235))).apply {
                cornerRadius = dp(25).toFloat()
                setStroke(dp(1), Color.argb(110, 255, 255, 255))
            }
            elevation = dp(10).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(86), dp(86)).apply { bottomMargin = dp(22) }
        }
        content.addView(brand)

        val title = TextView(this).apply {
            text = "AzinGraphic"
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "دنیای خلاقیت، بازی و طراحی"
            textSize = 15f
            setTextColor(Color.rgb(190, 194, 224))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(28))
        }
        content.addView(subtitle)

        val mainButton = makeMenuButton("ورود به وب‌سایت", "مشاهده کامل آذین گرافیک", true) {
            openPage(homeUrl)
        }
        content.addView(mainButton, buttonParams())
        content.addView(makeMenuButton("بازی‌های تعاملی", "بازی‌ها و تجربه‌های سرگرم‌کننده", false) {
            openPage("https://azingraphic.com/azin-graphic-interactive-games-showcase/")
        }, buttonParams())
        content.addView(makeMenuButton("نمونه‌کارها", "دیدن پروژه‌ها و آثار گرافیکی", false) {
            openPage("https://azingraphic.com/portfolio/portfolio/")
        }, buttonParams())
        content.addView(makeMenuButton("درباره آذین گرافیک", "آشنایی با وب‌سایت و خدمات", false) {
            openPage(homeUrl)
        }, buttonParams())

        val footer = TextView(this).apply {
            text = "© AzinGraphic 2026"
            textSize = 11f
            setTextColor(Color.rgb(135, 143, 181))
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, 0)
        }
        content.addView(footer)
        scroll.addView(content)
        return scroll
    }

    private fun makeMenuButton(title: String, caption: String, primary: Boolean, action: () -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                if (primary) intArrayOf(Color.rgb(104, 76, 245), Color.rgb(37, 155, 214))
                else intArrayOf(Color.argb(220, 37, 43, 78), Color.argb(220, 29, 34, 66))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), if (primary) Color.argb(130, 210, 210, 255) else Color.argb(90, 150, 160, 220))
            }
            isClickable = true
            isFocusable = true
            elevation = if (primary) dp(7).toFloat() else dp(2).toFloat()
            setOnClickListener { action() }
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val detail = TextView(this).apply {
            text = caption
            textSize = 11f
            setTextColor(Color.rgb(218, 221, 242))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }
        box.addView(heading)
        box.addView(detail)
        return box
    }

    private fun buttonParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        }

    private fun openPage(url: String) {
        showWebsite()
        webView.loadUrl(url)
    }

    private fun showWebsite() {
        homeScreen.visibility = View.GONE
        webContainer.visibility = View.VISIBLE
    }

    private fun showHome() {
        webContainer.visibility = View.GONE
        homeScreen.visibility = View.VISIBLE
    }

    private fun routeUrl(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            val host = uri.host?.lowercase().orEmpty()
            if (host == "azingraphic.com" || host == "www.azingraphic.com") return false
        }
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: Exception) {
            true
        }
    }

    @Deprecated("Deprecated in Android API; retained for compatibility with WebView file chooser")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == fileRequestCode) {
            val result = if (resultCode == RESULT_OK && data?.data != null) arrayOf(data.data!!) else null
            fileCallback?.onReceiveValue(result)
            fileCallback = null
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized && webContainer.visibility == View.VISIBLE) {
            if (webView.canGoBack()) webView.goBack() else showHome()
        } else {
            super.onBackPressed()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::webView.isInitialized) webView.saveState(outState)
        outState.putBoolean("show_web", ::webContainer.isInitialized && webContainer.visibility == View.VISIBLE)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        fileCallback = null
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
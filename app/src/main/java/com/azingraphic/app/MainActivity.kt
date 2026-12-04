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
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackground(GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 10, 31), Color.rgb(27, 17, 66), Color.rgb(8, 18, 45))
            ))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            clipToPadding = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(28), dp(22), dp(20))
        }

        val topLabel = TextView(this).apply {
            text = "خوش آمدید به دنیای آذین گرافیک"
            textSize = 12f
            letterSpacing = 0.06f
            setTextColor(Color.rgb(166, 184, 235))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        }
        content.addView(topLabel)

        val logo = TextView(this).apply {
            text = "AG"
            textSize = 36f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(126, 83, 255), Color.rgb(30, 190, 235))).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.argb(150, 255, 255, 255))
            }
            elevation = dp(12).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(88), dp(88)).apply { bottomMargin = dp(16) }
        }
        content.addView(logo)

        val title = TextView(this).apply {
            text = "AzinGraphic"
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "دنیای خلاقیت، بازی و طراحی"
            textSize = 14f
            setTextColor(Color.rgb(190, 198, 231))
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(22))
        }
        content.addView(subtitle)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(72, 54, 157), Color.rgb(25, 107, 151))).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.argb(110, 161, 204, 255))
            }
            elevation = dp(5).toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener { openPage(homeUrl) }
        }
        val heroEyebrow = TextView(this).apply {
            text = "خلاقیت را تجربه کن"
            textSize = 11f
            setTextColor(Color.rgb(203, 224, 255))
        }
        val heroTitle = TextView(this).apply {
            text = "یک دنیا ایده،\nدر یک جا"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(5))
        }
        val heroCaption = TextView(this).apply {
            text = "بازی‌های تعاملی، طراحی و پروژه‌های خلاقانه آذین گرافیک"
            textSize = 11f
            setTextColor(Color.rgb(221, 229, 255))
        }
        hero.addView(heroEyebrow)
        hero.addView(heroTitle)
        hero.addView(heroCaption)
        content.addView(hero, LinearLayout.LayoutParams(-1, dp(142)).apply { bottomMargin = dp(22) })

        val section = TextView(this).apply {
            text = "سریع به بخش موردنظرت برو"
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setPadding(0, 0, dp(3), dp(12))
        }
        content.addView(section)

        val rowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowOne.addView(makeMenuButton("🎮", "بازی‌های تعاملی", "بازی و سرگرمی", true) {
            openPage("https://azingraphic.com/azin-graphic-interactive-games-showcase/")
        }, tileParams(true))
        rowOne.addView(makeMenuButton("✦", "نمونه‌کارها", "پروژه‌ها و آثار", false) {
            openPage("https://azingraphic.com/portfolio/portfolio/")
        }, tileParams(false))
        content.addView(rowOne)

        val rowTwo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowTwo.addView(makeMenuButton("⌂", "وب‌سایت", "ورود به آذین گرافیک", false) {
            openPage(homeUrl)
        }, tileParams(true))
        rowTwo.addView(makeMenuButton("i", "درباره ما", "معرفی و خدمات", false) {
            openPage("https://azingraphic.com/about-us/")
        }, tileParams(false))
        content.addView(rowTwo)

        val footer = TextView(this).apply {
            text = "© AzinGraphic 2026  •  تمامی حقوق محفوظ است"
            textSize = 10f
            setTextColor(Color.rgb(133, 148, 190))
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(4))
        }
        content.addView(footer)
        scroll.addView(content)
        shell.addView(scroll)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(9), dp(8), dp(9))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 17, 43))
                setStroke(dp(1), Color.argb(90, 114, 129, 202))
            }
        }
        bottomBar.addView(makeNavItem("⌂", "خانه") { showHome() })
        bottomBar.addView(makeNavItem("▣", "بازی‌ها") {
            openPage("https://azingraphic.com/azin-graphic-interactive-games-showcase/")
        })
        bottomBar.addView(makeNavItem("✦", "نمونه‌کار") {
            openPage("https://azingraphic.com/portfolio/portfolio/")
        })
        bottomBar.addView(makeNavItem("↗", "وب‌سایت") { openPage(homeUrl) })
        shell.addView(bottomBar, LinearLayout.LayoutParams(-1, dp(64)))
        return shell
    }

    private fun makeMenuButton(icon: String, title: String, caption: String, primary: Boolean, action: () -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(15), dp(10), dp(15))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if (primary) intArrayOf(Color.rgb(75, 65, 157), Color.rgb(35, 93, 143))
                else intArrayOf(Color.rgb(34, 39, 78), Color.rgb(24, 32, 65))).apply {
                cornerRadius = dp(19).toFloat()
                setStroke(dp(1), Color.argb(100, 145, 165, 235))
            }
            isClickable = true
            isFocusable = true
            elevation = dp(3).toFloat()
            setOnClickListener { action() }
        }
        val iconView = TextView(this).apply {
            text = icon
            textSize = 25f
            setTextColor(Color.rgb(139, 222, 255))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(7))
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val detail = TextView(this).apply {
            text = caption
            textSize = 10f
            setTextColor(Color.rgb(185, 198, 230))
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        box.addView(iconView)
        box.addView(heading)
        box.addView(detail)
        return box
    }

    private fun tileParams(first: Boolean): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, dp(124), 1f).apply {
            if (first) rightMargin = dp(7) else leftMargin = dp(7)
            bottomMargin = dp(14)
        }

    private fun makeNavItem(icon: String, label: String, action: () -> Unit): View {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(7), dp(2), dp(7), dp(2))
            setOnClickListener { action() }
        }
        item.addView(TextView(this).apply {
            text = icon
            textSize = 20f
            setTextColor(Color.rgb(115, 204, 255))
            gravity = Gravity.CENTER
        })
        item.addView(TextView(this).apply {
            text = label
            textSize = 9f
            setTextColor(Color.rgb(198, 207, 233))
            gravity = Gravity.CENTER
        })
        return item.apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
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
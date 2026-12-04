package com.azingraphic.app

import android.app.Activity
import android.app.DownloadManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.animation.DecelerateInterpolator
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
import android.widget.ImageView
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
    private lateinit var selectionFrame: View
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
        val pageNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.rgb(7, 15, 42))
                setStroke(dp(1), Color.rgb(205, 155, 55))
            }
        }
        pageNav.addView(makePageNavButton("⌂  صفحه نخست") { showHome() },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(5) })
        pageNav.addView(makePageNavButton("‹  بازگشت") {
            if (webView.canGoBack()) webView.goBack() else showHome()
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(5) })
        webContainer.addView(pageNav, LinearLayout.LayoutParams(-1, dp(54)))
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
        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setBackgroundColor(Color.rgb(5, 10, 34))
        }

        // The supplied AzinGraphic artwork is downloaded by the Android build workflow
        // into res/drawable-nodpi/azin_home.jpg, so it remains crisp and offline-ready.
        val backgroundImage = ImageView(this).apply {
            setImageResource(R.drawable.azin_home)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "AzinGraphic"
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        root.addView(backgroundImage)

        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }

        // Keep the original AG logo and film artwork unobstructed.
        overlay.addView(View(this), LinearLayout.LayoutParams(1, 0, 0.48f))

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }

        val rowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowOne.addView(makeMenuButton("⌂", "ورود به وب‌سایت", "دسترسی به آذین گرافیک", true) {
            openPage(homeUrl)
        }, tileParams(true))
        rowOne.addView(makeMenuButton("🎮", "بازی‌های تعاملی", "بازی و سرگرمی", false) {
            openPage("https://azingraphic.com/azin-graphic-interactive-games-showcase/")
        }, tileParams(false))
        grid.addView(rowOne)

        val rowTwo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowTwo.addView(makeMenuButton("✦", "نمونه‌کارها", "پروژه‌ها و آثار", false) {
            openPage("https://azingraphic.com/portfolio/portfolio/")
        }, tileParams(true))
        rowTwo.addView(makeMenuButton("i", "درباره آذین", "معرفی و خدمات", false) {
            openPage("https://azingraphic.com/about-us/")
        }, tileParams(false))
        grid.addView(rowTwo)

        overlay.addView(grid, LinearLayout.LayoutParams(-1, dp(204)))
        overlay.addView(View(this), LinearLayout.LayoutParams(1, 0, 0.08f))

        val footer = TextView(this).apply {
            text = "CREATE  •  PLAY  •  INSPIRE"
            textSize = 9f
            letterSpacing = 0.18f
            setTextColor(Color.rgb(190, 207, 255))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        overlay.addView(footer)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(7), dp(7), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.argb(205, 5, 13, 43))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.argb(150, 67, 164, 255))
            }
            elevation = dp(8).toFloat()
        }
        bottomBar.addView(makeNavItem("⌂", "خانه") { showHome() })
        bottomBar.addView(makeNavItem("▣", "بازی‌ها") {
            openPage("https://azingraphic.com/azin-graphic-interactive-games-showcase/")
        })
        bottomBar.addView(makeNavItem("✦", "نمونه‌کار") {
            openPage("https://azingraphic.com/portfolio/portfolio/")
        })
        bottomBar.addView(makeNavItem("↗", "وب‌سایت") { openPage(homeUrl) })
        overlay.addView(bottomBar, LinearLayout.LayoutParams(-1, dp(58)))

        root.addView(overlay)

        // Animated gold focus frame follows the control being touched.
        selectionFrame = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke(dp(3), Color.rgb(255, 195, 64))
                cornerRadius = dp(20).toFloat()
            }
            visibility = View.GONE
            isClickable = false
            isFocusable = false
            elevation = dp(24).toFloat()
        }
        root.addView(selectionFrame, FrameLayout.LayoutParams(dp(160), dp(80)))

        // Keep navigation clear of Android's system navigation area.
        root.setOnApplyWindowInsetsListener { _, insets ->
            val safeInsets = if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                intArrayOf(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                intArrayOf(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            // Keep content below the selfie camera/status icons and above system navigation.
            overlay.setPadding(
                dp(18) + safeInsets[0],
                dp(12) + safeInsets[1],
                dp(18) + safeInsets[2],
                dp(8) + safeInsets[3]
            )
            webContainer.setPadding(0, safeInsets[1], 0, safeInsets[3])
            insets
        }
        root.requestApplyInsets()
        return root    }


    private fun makePageNavButton(label: String, action: () -> Unit): View =
        TextView(this).apply {
            text = label
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(255, 211, 112))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.rgb(16, 34, 72))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(190, 145, 55))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    private fun makeMenuButton(icon: String, title: String, caption: String, primary: Boolean, action: () -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                if (primary) intArrayOf(Color.argb(225, 22, 43, 91), Color.argb(215, 8, 25, 64))
                else intArrayOf(Color.argb(215, 11, 34, 76), Color.argb(205, 18, 24, 67))
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), if (primary) Color.rgb(255, 190, 57) else Color.argb(220, 65, 190, 255))
            }
            isClickable = true
            isFocusable = true
            elevation = dp(7).toFloat()
            setOnClickListener { action() }
            setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) animateFocusTo(v)
                false
            }
        }
        box.addView(TextView(this).apply {
            text = icon
            textSize = 25f
            setTextColor(if (primary) Color.rgb(255, 194, 66) else Color.rgb(112, 218, 255))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(5))
        })
        box.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        box.addView(TextView(this).apply {
            text = caption
            textSize = 9f
            setTextColor(Color.rgb(205, 218, 247))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        })
        return box
    }

    private fun tileParams(first: Boolean): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, dp(96), 1f).apply {
            if (first) rightMargin = dp(7) else leftMargin = dp(7)
            bottomMargin = dp(8)
        }

    private fun makeNavItem(icon: String, label: String, action: () -> Unit): View {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(7), dp(2), dp(7), dp(2))
            setOnClickListener { action() }
            setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) animateFocusTo(v)
                false
            }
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

    private fun animateFocusTo(target: View) {
        if (!::selectionFrame.isInitialized || target.width == 0 || target.height == 0) return
        val targetLocation = IntArray(2)
        val rootLocation = IntArray(2)
        target.getLocationInWindow(targetLocation)
        (selectionFrame.parent as? View)?.getLocationInWindow(rootLocation) ?: return
        val baseWidth = dp(160).toFloat()
        val baseHeight = dp(80).toFloat()
        val targetWidth = target.width.toFloat() + dp(8)
        val targetHeight = target.height.toFloat() + dp(8)
        val x = targetLocation[0] - rootLocation[0] - dp(4).toFloat()
        val y = targetLocation[1] - rootLocation[1] - dp(4).toFloat()
        if (selectionFrame.visibility != View.VISIBLE) {
            selectionFrame.x = x
            selectionFrame.y = y
            selectionFrame.scaleX = targetWidth / baseWidth
            selectionFrame.scaleY = targetHeight / baseHeight
            selectionFrame.alpha = 0.35f
            selectionFrame.visibility = View.VISIBLE
        }
        selectionFrame.animate().cancel()
        selectionFrame.animate()
            .x(x)
            .y(y)
            .scaleX(targetWidth / baseWidth)
            .scaleY(targetHeight / baseHeight)
            .alpha(1f)
            .setDuration(260)
            .setInterpolator(DecelerateInterpolator())
            .start()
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
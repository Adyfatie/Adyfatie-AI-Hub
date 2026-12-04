package com.v15h4l.template

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Message
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

    private lateinit var webContainer: FrameLayout
    private lateinit var titleText: TextView
    private lateinit var profileBadge: TextView

    private val webViews = mutableMapOf<String, WebView>()
    private val profiles = mutableListOf("Akun Utama", "Akun Cadangan 1", "Akun Cadangan 2")
    private var currentService = "Adyfatie Studio"
    private var currentProfile = "Akun Utama"

    private val defaultUrls = mutableMapOf(
        "Adyfatie Studio" to "https://gemini.google.com/canvas",
        "Google Flow" to "https://labs.google/fx/tools/flow",
        "Gemini" to "https://gemini.google.com",
        "ChatGPT" to "https://chatgpt.com"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("adyfatie_hub_prefs", Context.MODE_PRIVATE)
        val savedStudioUrl = prefs.getString("studio_url", null)
        if (!savedStudioUrl.isNullOrBlank()) {
            defaultUrls["Adyfatie Studio"] = savedStudioUrl
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0A0A0D"))
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        // 1. SIDEBAR KIRI (Hitam & Emas)
        val sidebar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111116"))
            setPadding(10, 28, 10, 20)
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(165, -1)
        }

        val brandLabel = TextView(this).apply {
            text = "ADYFATIE\nHUB"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F5D061"))
            setPadding(0, 0, 0, 24)
        }
        sidebar.addView(brandLabel)

        val menuItems = listOf(
            "Adyfatie Studio" to "🎬\nStudio",
            "Google Flow" to "🎥\nFlow",
            "Gemini" to "✨\nGemini",
            "ChatGPT" to "🤖\nGPT"
        )

        menuItems.forEach { (serviceName, label) ->
            val btnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#1A1A22"))
                cornerRadius = 18f
                setStroke(2, Color.parseColor("#3D3214"))
            }
            val btn = Button(this).apply {
                text = label
                textSize = 11f
                isAllCaps = false
                setTextColor(Color.parseColor("#E5C158"))
                background = btnBg
                val lp = LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 16 }
                layoutParams = lp
                setOnClickListener {
                    currentService = serviceName
                    loadWorkspace()
                }
            }
            sidebar.addView(btn)
        }

        // 2. AREA KANAN (Top Bar + Layar Kerja)
        val rightArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#14141A"))
            setPadding(20, 16, 20, 16)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }

        titleText = TextView(this).apply {
            text = currentService
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5D061"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }

        profileBadge = TextView(this).apply {
            text = "[$currentProfile] "
            textSize = 11f
            setTextColor(Color.parseColor("#CCCCCC"))
        }

        val urlBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#24242E"))
            cornerRadius = 14f
        }
        val btnUrl = Button(this).apply {
            text = "🔗 URL"
            textSize = 11f
            isAllCaps = false
            setTextColor(Color.parseColor("#F5D061"))
            background = urlBtnBg
            val lp = LinearLayout.LayoutParams(-2, 95).apply { rightMargin = 10 }
            layoutParams = lp
            setOnClickListener { showUrlDialog() }
        }

        val accBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#D4AF37"))
            cornerRadius = 14f
        }
        val btnAccount = Button(this).apply {
            text = "+ Akun"
            textSize = 11f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.BLACK)
            background = accBtnBg
            layoutParams = LinearLayout.LayoutParams(-2, 95)
            setOnClickListener { showProfileDialog() }
        }

        topBar.addView(titleText)
        topBar.addView(profileBadge)
        topBar.addView(btnUrl)
        topBar.addView(btnAccount)

        webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }

        rightArea.addView(topBar)
        rightArea.addView(webContainer)
        root.addView(sidebar)
        root.addView(rightArea)
        setContentView(root)

        loadWorkspace()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun loadWorkspace() {
        titleText.text = currentService
        profileBadge.text = "[$currentProfile] "
        val key = "$currentService|$currentProfile"

        val wv = webViews.getOrPut(key) {
            createConfiguredWebView(defaultUrls[currentService] ?: "https://google.com")
        }

        webContainer.removeAllViews()
        if (wv.parent != null) (wv.parent as ViewGroup).removeView(wv)
        webContainer.addView(wv, FrameLayout.LayoutParams(-1, -1))
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(initialUrl: String?): WebView {
        return WebView(this).apply {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                val safeProfileName = currentProfile.replace(" ", "_")
                WebViewCompat.setProfile(this, safeProfileName)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                // Membersihkan tag "; wv" dari User-Agent asli Android WebView agar login Google diizinkan
                val cleanUa = WebSettings.getDefaultUserAgent(this@MainActivity)
                    .replace("; wv", "")
                    .replace("Version/4.0 ", "")
                userAgentString = cleanUa
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    return false
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val popupWebView = createConfiguredWebView(null)
                    popupWebView.webChromeClient = object : WebChromeClient() {
                        override fun onCloseWindow(window: WebView?) {
                            webContainer.removeView(popupWebView)
                        }
                    }
                    webContainer.addView(popupWebView, FrameLayout.LayoutParams(-1, -1))
                    val transport = resultMsg?.obj as? WebView.WebViewTransport
                    transport?.webView = popupWebView
                    resultMsg?.sendToTarget()
                    return true
                }
            }

            if (!initialUrl.isNullOrBlank()) {
                loadUrl(initialUrl)
            }
        }
    }

    private fun showUrlDialog() {
        val currentUrl = defaultUrls[currentService] ?: ""
        val input = EditText(this).apply {
            setText(currentUrl)
            hint = "Masukkan link https://..."
        }
        AlertDialog.Builder(this)
            .setTitle("Atur URL untuk $currentService")
            .setView(input)
            .setPositiveButton("Muat & Simpan") { _, _ ->
                val newUrl = input.text.toString().trim()
                if (newUrl.startsWith("http")) {
                    defaultUrls[currentService] = newUrl
                    if (currentService == "Adyfatie Studio") {
                        getSharedPreferences("adyfatie_hub_prefs", Context.MODE_PRIVATE)
                            .edit().putString("studio_url", newUrl).apply()
                    }
                    val key = "$currentService|$currentProfile"
                    webViews[key]?.loadUrl(newUrl)
                    Toast.makeText(this, "URL diperbarui!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "URL harus diawali http:// atau https://", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showProfileDialog() {
        val options = (profiles + "+ Tambah Profil Baru").toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Profil Sesi ($currentService)")
            .setItems(options) { _, which ->
                if (which == profiles.size) {
                    val input = EditText(this).apply { hint = "Contoh: Akun Flow 3" }
                    AlertDialog.Builder(this)
                        .setTitle("Buat Profil Terpisah")
                        .setView(input)
                        .setPositiveButton("Buat") { _, _ ->
                            val newName = input.text.toString().trim()
                            if (newName.isNotEmpty()) {
                                profiles.add(newName)
                                currentProfile = newName
                                loadWorkspace()
                            }
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                } else {
                    currentProfile = profiles[which]
                    loadWorkspace()
                }
            }
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webContainer.childCount > 1) {
            webContainer.removeViewAt(webContainer.childCount - 1)
            return
        }
        val activeWv = webViews["$currentService|$currentProfile"]
        if (activeWv != null && activeWv.canGoBack()) {
            activeWv.goBack()
        } else {
            super.onBackPressed()
        }
    }
}

package com.v15h4l.template

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

    private lateinit var webContainer: FrameLayout
    private lateinit var titleText: TextView
    private lateinit var profileChip: TextView
    private lateinit var topBar: LinearLayout
    private lateinit var bottomWrapper: LinearLayout
    private lateinit var bottomNavContainer: LinearLayout
    private lateinit var loadingBar: ProgressBar
    private lateinit var hideToggleBtn: TextView

    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback == null) return@registerForActivityResult

        val results: Array<Uri>? = if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            when {
                data?.clipData != null -> {
                    val count = data.clipData!!.itemCount
                    Array(count) { idx -> data.clipData!!.getItemAt(idx).uri }
                }
                data?.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else {
            null
        }
        callback.onReceiveValue(results)
    }

    private val webViews = mutableMapOf<String, WebView>()
    private val profiles = mutableListOf("Akun 1", "Akun 2", "Akun 3")
    private var currentService = "Adyfatie Studio"
    private var currentProfile = "Akun 1"
    private var isChromeHidden = false

    private val services = linkedMapOf(
        "Adyfatie Studio" to ("🎬" to "https://gemini.google.com/canvas"),
        "Flow" to ("🎥" to "https://labs.google/fx/tools/flow"),
        "Gemini" to ("✨" to "https://gemini.google.com"),
        "GPT" to ("🤖" to "https://chatgpt.com"),
        "Dreamina" to ("🎞️" to "https://dreamina.capcut.com")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val neededPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.CAMERA)
        }
        permissionLauncher.launch(neededPermissions)

        val prefs = getSharedPreferences("adyfatie_studio_exec_v1", Context.MODE_PRIVATE)
        services.keys.forEach { name ->
            val saved = prefs.getString("url_$name", null)
            if (!saved.isNullOrBlank()) {
                val icon = services[name]?.first ?: "🌐"
                services[name] = icon to saved
            }
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#07070A"))
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        val mainColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }

        val headerBg = GradientDrawable().apply {
            setColor(Color.parseColor("#13131A"))
            cornerRadius = 40f
            setStroke(2, Color.parseColor("#7A5C18"))
        }
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = headerBg
            setPadding(22, 16, 18, 16)
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(16, 18, 16, 6)
            }
            layoutParams = lp
        }

        val crownBadge = TextView(this).apply {
            text = "👑"
            textSize = 18f
            gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(64, 64).apply { rightMargin = 12 }
            layoutParams = lp
        }

        val brandCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }

        val studioTag = TextView(this).apply {
            text = "ADYFATIE STUDIO"
            textSize = 9f
            letterSpacing = 0.14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#D4AF37"))
        }

        titleText = TextView(this).apply {
            text = currentService
            textSize = 15f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF4C8"))
        }
        brandCol.addView(studioTag)
        brandCol.addView(titleText)

        val chipBg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#F5D061"), Color.parseColor("#C29723"))
        ).apply {
            cornerRadius = 50f
        }
        profileChip = TextView(this).apply {
            text = "$currentProfile ▾"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#09090C"))
            background = chipBg
            setPadding(22, 12, 22, 12)
            val lp = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 10 }
            layoutParams = lp
            setOnClickListener { showProfileDialog() }
        }

        val circleBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#1B1B24"))
            shape = GradientDrawable.OVAL
            setStroke(2, Color.parseColor("#4F3D13"))
        }

        val btnUrl = TextView(this).apply {
            text = "🔗"
            textSize = 13f
            gravity = Gravity.CENTER
            background = circleBtnBg
            val lp = LinearLayout.LayoutParams(76, 76).apply { rightMargin = 8 }
            layoutParams = lp
            setOnClickListener { showEditUrlDialog() }
        }

        val btnReload = TextView(this).apply {
            text = "🔄"
            textSize = 13f
            gravity = Gravity.CENTER
            background = circleBtnBg
            layoutParams = LinearLayout.LayoutParams(76, 76)
            setOnClickListener {
                webViews["$currentService|$currentProfile"]?.reload()
            }
        }

        topBar.addView(crownBadge)
        topBar.addView(brandCol)
        topBar.addView(profileChip)
        topBar.addView(btnUrl)
        topBar.addView(btnReload)

        loadingBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable.setColorFilter(
                Color.parseColor("#F5D061"),
                PorterDuff.Mode.SRC_IN
            )
            val lp = LinearLayout.LayoutParams(-1, 5).apply {
                setMargins(24, 0, 24, 6)
            }
            layoutParams = lp
        }

        webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }

        val dockBg = GradientDrawable().apply {
            setColor(Color.parseColor("#121218"))
            cornerRadius = 48f
            setStroke(2, Color.parseColor("#7A5C18"))
        }
        bottomWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = dockBg
            setPadding(14, 12, 14, 12)
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(16, 8, 16, 18)
            }
            layoutParams = lp
        }

        val navScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                rightMargin = 10
            }
        }

        bottomNavContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        navScroll.addView(bottomNavContainer)

        val addBg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#F5D061"), Color.parseColor("#C29723"))
        ).apply {
            cornerRadius = 38f
        }
        val addWebBtn = TextView(this).apply {
            text = "+ Web"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#09090C"))
            background = addBg
            setPadding(26, 16, 26, 16)
            setOnClickListener { showAddCustomServiceDialog() }
        }

        bottomWrapper.addView(navScroll)
        bottomWrapper.addView(addWebBtn)

        mainColumn.addView(topBar)
        mainColumn.addView(loadingBar)
        mainColumn.addView(webContainer)
        mainColumn.addView(bottomWrapper)

        val floatHideBg = GradientDrawable().apply {
            setColor(Color.parseColor("#E614141C"))
            shape = GradientDrawable.OVAL
            setStroke(2, Color.parseColor("#D4AF37"))
        }
        hideToggleBtn = TextView(this).apply {
            text = "👁️"
            textSize = 13f
            gravity = Gravity.CENTER
            background = floatHideBg
            val lp = FrameLayout.LayoutParams(76, 76).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                setMargins(0, 0, 22, 118)
            }
            layoutParams = lp
            setOnClickListener { toggleChromeVisibility() }
        }

        root.addView(mainColumn)
        root.addView(hideToggleBtn)
        setContentView(root)

        renderBottomNav()
        loadWorkspace()
    }

    private fun toggleChromeVisibility() {
        isChromeHidden = !isChromeHidden
        val vis = if (isChromeHidden) View.GONE else View.VISIBLE
        topBar.visibility = vis
        bottomWrapper.visibility = vis
        loadingBar.visibility = if (isChromeHidden) View.GONE else loadingBar.visibility
        hideToggleBtn.text = if (isChromeHidden) "✨" else "👁️"
        val lp = hideToggleBtn.layoutParams as FrameLayout.LayoutParams
        lp.bottomMargin = if (isChromeHidden) 36 else 118
        hideToggleBtn.layoutParams = lp
    }

    private fun renderBottomNav() {
        bottomNavContainer.removeAllViews()

        services.forEach { (serviceName, pair) ->
            val isSelected = serviceName == currentService
            val pillBg = GradientDrawable().apply {
                if (isSelected) {
                    setColor(Color.parseColor("#2E230B"))
                    setStroke(2, Color.parseColor("#F5D061"))
                } else {
                    setColor(Color.parseColor("#181822"))
                    setStroke(1, Color.parseColor("#2A2A38"))
                }
                cornerRadius = 36f
            }

            val tab = TextView(this).apply {
                val shortName = if (serviceName == "Adyfatie Studio") "Studio" else serviceName
                text = "${pair.first} $shortName"
                textSize = 12f
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (isSelected) Color.parseColor("#F5D061") else Color.parseColor("#B4B4C6"))
                background = pillBg
                setPadding(24, 15, 24, 15)
                val lp = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 10 }
                layoutParams = lp
                setOnClickListener {
                    currentService = serviceName
                    renderBottomNav()
                    loadWorkspace()
                }
            }
            bottomNavContainer.addView(tab)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun loadWorkspace() {
        titleText.text = currentService
        profileChip.text = "$currentProfile ▾"
        val key = "$currentService|$currentProfile"
        val targetUrl = services[currentService]?.second ?: "https://google.com"

        val wv = webViews.getOrPut(key) {
            createConfiguredWebView(targetUrl)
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
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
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
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    if (!isChromeHidden) {
                        loadingBar.visibility = if (newProgress < 100) View.VISIBLE else View.INVISIBLE
                        loadingBar.progress = newProgress
                    }
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    request?.grant(request.resources)
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    callback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = callback

                    val acceptTypes = fileChooserParams?.acceptTypes
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        ?.toTypedArray()

                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (!acceptTypes.isNullOrEmpty()) {
                            type = acceptTypes.first()
                            if (acceptTypes.size > 1) {
                                putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes)
                            }
                        } else {
                            type = "image/*"
                            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "*/*"))
                        }
                        if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                        }
                    }

                    return try {
                        fileChooserLauncher.launch(Intent.createChooser(intent, "Pilih Foto atau File"))
                        true
                    } catch (_: Exception) {
                        filePathCallback = null
                        Toast.makeText(
                            this@MainActivity,
                            "Pemilih file tidak tersedia di perangkat",
                            Toast.LENGTH_SHORT
                        ).show()
                        false
                    }
                }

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

            if (!initialUrl.isNullOrBlank()) {di 
                loadUrl(initialUrl)
            }
        }
    }

    private fun showEditUrlDialog() {
        val currentUrl = services[currentService]?.second ?: ""
        val input = EditText(this).apply {
            setText(currentUrl)
            hint = "https://... atau file:///sdcard/..."
        }
        AlertDialog.Builder(this)
            .setTitle("Atur URL $currentService")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val newUrl = input.text.toString().trim()
                if (newUrl.startsWith("http") || newUrl.startsWith("file://")) {
                    val icon = services[currentService]?.first ?: "🌐"
                    services[currentService] = icon to newUrl
                    getSharedPreferences("adyfatie_studio_exec_v1", Context.MODE_PRIVATE)
                        .edit().putString("url_$currentService", newUrl).apply()
                    webViews["$currentService|$currentProfile"]?.loadUrl(newUrl)
                    Toast.makeText(this, "URL $currentService disimpan", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAddCustomServiceDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val nameInput = EditText(this).apply { hint = "Nama Tab (misal: Kling / Reels)" }
        val urlInput = EditText(this).apply { hint = "Alamat URL (https://...)" }
        layout.addView(nameInput)
        layout.addView(urlInput)

        AlertDialog.Builder(this)
            .setTitle("Tambah Web Baru ke Adyfatie Studio")
            .setView(layout)
            .setPositiveButton("Tambahkan") { _, _ ->
                val name = nameInput.text.toString().trim()
                val url = urlInput.text.toString().trim()
                if (name.isNotEmpty() && (url.startsWith("http") || url.startsWith("file://"))) {
                    services[name] = "🌐" to url
                    getSharedPreferences("adyfatie_studio_exec_v1", Context.MODE_PRIVATE)
                        .edit().putString("url_$name", url).apply()
                    currentService = name
                    renderBottomNav()
                    loadWorkspace()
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
                    val input = EditText(this).apply { hint = "Contoh: Akun Flow 4" }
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

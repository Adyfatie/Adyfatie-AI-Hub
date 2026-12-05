package com.v15h4l.template

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.speech.tts.TextToSpeech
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
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    data class AppItem(
        val name: String,
        val subtitle: String,
        val labelMatch: String,
        val candidatePackages: List<String>,
        val fallbackUrl: String,
        val startColor: String,
        val endColor: String,
        val vectorType: String
    )

    private val fontBold = Typeface.create("sans-serif-medium", Typeface.BOLD)
    private val fontRegular = Typeface.create("sans-serif", Typeface.NORMAL)

    private lateinit var rootFrame: FrameLayout
    private lateinit var workspaceOverlay: LinearLayout
    private lateinit var studioManager: StudioOverlay
    private lateinit var webContainer: FrameLayout
    private lateinit var workspaceTitle: TextView
    private lateinit var workspaceProfileChip: TextView
    private lateinit var premiumStatusText: TextView
    private lateinit var loadingBar: ProgressBar
    private lateinit var aiGrid: GridLayout
    private lateinit var sosmedRow: LinearLayout

    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false
    private var isProUnlocked = false

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val webViews = mutableMapOf<String, WebView>()
    private val profiles = mutableListOf("Akun 1", "Akun 2", "Akun 3")
    private var currentService = "Google Flow"
    private var currentUrl = "https://labs.google/fx/tools/flow"
    private var currentProfile = "Akun 1"
    private var activeSidebarMenu = "Beranda"

    private val sidebarViews = mutableMapOf<String, LinearLayout>()
    private val customAiApps = mutableListOf<AppItem>()
    private val customSosmedApps = mutableListOf<AppItem>()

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
                data?.clipData != null -> Array(data.clipData!!.itemCount) { idx -> data.clipData!!.getItemAt(idx).uri }
                data?.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else null
        callback.onReceiveValue(results)
    }

    private val baseAiApps = listOf(
        AppItem("Gemini", "Google AI", "Gemini", listOf("com.google.android.apps.bard"), "https://gemini.google.com", "#2563EB", "#38BDF8", "gemini"),
        AppItem("ChatGPT", "OpenAI", "ChatGPT", listOf("com.openai.chatgpt"), "https://chatgpt.com", "#059669", "#34D399", "gpt"),
        AppItem("Claude", "Anthropic", "Claude", listOf("com.anthropic.claude"), "https://claude.ai", "#EA580C", "#FDBA74", "claude"),
        AppItem("Google Flow", "AI Video", "Google Flow", listOf("com.google.android.apps.labs.flow", "com.google.android.apps.video", "com.google.android.apps.flow"), "https://labs.google/fx/tools/flow", "#0284C7", "#38BDF8", "flow"),
        AppItem("Muse AI", "Gambar AI", "Muse", listOf("ai.muse.app", "com.muse.ai"), "https://muse.ai", "#6D28D9", "#A78BFA", "muse"),
        AppItem("Dola AI", "AI Kreatif", "Dola", listOf("com.larus.nova", "com.cici.ai"), "https://www.cici.com", "#7C3AED", "#C084FC", "dola"),
        AppItem("Migo AI", "Asisten AI", "Migo", listOf("com.facebook.stella", "com.migo.ai"), "https://www.meta.ai", "#1D4ED8", "#60A5FA", "migo"),
        AppItem("Dreamina", "AI Creator", "Dreamina", listOf("com.lemon.dreamina", "com.bytedance.dreamina"), "https://dreamina.capcut.com", "#0891B2", "#22D3EE", "dreamina")
    )

    private val baseSosmedApps = listOf(
        AppItem("TikTok", "Video", "TikTok", listOf("com.ss.android.ugc.trill", "com.zhiliaoapp.musically"), "https://www.tiktok.com", "#111827", "#EC4899", "tiktok"),
        AppItem("Instagram", "Reels", "Instagram", listOf("com.instagram.android"), "https://www.instagram.com", "#C026D3", "#F43F5E", "ig"),
        AppItem("Facebook", "Sosmed", "Facebook", listOf("com.facebook.katana", "com.facebook.lite"), "https://www.facebook.com", "#1D4ED8", "#3B82F6", "fb"),
        AppItem("YouTube", "Shorts", "YouTube", listOf("com.google.android.youtube"), "https://www.youtube.com", "#DC2626", "#EF4444", "yt")
    )
        override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ttsEngine = TextToSpeech(this, this)
        val prefs = getSharedPreferences("adyfatie_super_app_v2", Context.MODE_PRIVATE)
        isProUnlocked = prefs.getBoolean("is_pro_unlocked", false)
        loadPinnedAppsFromPrefs()

        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.CAMERA)
        }
        permissionLauncher.launch(perms)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    studioManager.rootView.visibility == View.VISIBLE -> closeAllOverlays()
                    workspaceOverlay.visibility == View.VISIBLE -> {
                        val wv = webViews["$currentService|$currentProfile"]
                        if (wv != null && wv.canGoBack()) wv.goBack() else closeAllOverlays()
                    }
                    else -> finish()
                }
            }
        })

        rootFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#060B19"))
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        val mainShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        mainShell.addView(buildTopHeader())

        val middleBody = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        middleBody.addView(buildLeftSidebar())
        middleBody.addView(buildMainDashboard())
        mainShell.addView(middleBody)

        val bottomStack = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(68))
        }
        bottomStack.addView(buildBottomBar())
        bottomStack.addView(buildRocketCenterButton())
        mainShell.addView(bottomStack)

        workspaceOverlay = buildWorkspaceOverlay().apply { visibility = View.GONE }
        studioManager = StudioOverlay(
            context = this,
            fontBold = fontBold,
            fontRegular = fontRegular,
            getTts = { ttsEngine to isTtsReady },
            onClose = { closeAllOverlays() },
            onOpenAppByName = { name ->
                val target = (baseAiApps + customAiApps).firstOrNull { it.name == name }
                if (target != null) launchAppOrWorkspace(target)
            }
        )
        studioManager.rootView.visibility = View.GONE

        rootFrame.addView(mainShell)
        rootFrame.addView(workspaceOverlay)
        rootFrame.addView(studioManager.rootView)
        setContentView(rootFrame)

        renderAiCenterGrid()
        renderSosmedRow()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = ttsEngine?.setLanguage(Locale("id", "ID"))
            isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onDestroy() {
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        super.onDestroy()
    }

    private fun icon(type: String, c1: String, c2: String, size: Int): Drawable =
        IconFactory.create(resources, type, c1, c2, size, fontBold)

    private fun loadPinnedAppsFromPrefs() {
        val prefs = getSharedPreferences("adyfatie_super_app_v2", Context.MODE_PRIVATE)
        customAiApps.clear()
        customSosmedApps.clear()
        prefs.getStringSet("pinned_ai_pkgs", emptySet())?.forEach { pkg ->
            getAppItemFromPackage(pkg, "AI Tool")?.let { customAiApps.add(it) }
        }
        prefs.getStringSet("pinned_sosmed_pkgs", emptySet())?.forEach { pkg ->
            getAppItemFromPackage(pkg, "Aplikasi")?.let { customSosmedApps.add(it) }
        }
    }

    private fun getAppItemFromPackage(pkg: String, sub: String): AppItem? = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        val label = packageManager.getApplicationLabel(info).toString()
        AppItem(label, sub, label, listOf(pkg), "", "#1D4ED8", "#38BDF8", "grid")
    } catch (_: Exception) { null }

    private fun showPinAppDialog(targetSection: String) {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }, PackageManager.MATCH_ALL).sortedBy { it.loadLabel(pm).toString().lowercase() }

        val labels = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("+ Tambah Aplikasi ke $targetSection")
            .setItems(labels) { _, which ->
                val pkg = apps[which].activityInfo.packageName
                val prefs = getSharedPreferences("adyfatie_super_app_v2", Context.MODE_PRIVATE)
                val key = if (targetSection == "AI Center") "pinned_ai_pkgs" else "pinned_sosmed_pkgs"
                val set = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
                set.add(pkg)
                prefs.edit().putStringSet(key, set).apply()
                loadPinnedAppsFromPrefs()
                renderAiCenterGrid()
                renderSosmedRow()
                Toast.makeText(this, "${labels[which]} ditambahkan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showLicenseActivationDialog() {
        if (isProUnlocked) {
            AlertDialog.Builder(this)
                .setTitle("👑 ADYFATIE STUDIO PRO")
                .setMessage("Status Lisensi: AKTIF PERMANEN\nSemua fitur Studio 9:16, Voiceover Offline, dan Multi-Account terbuka penuh.")
                .setPositiveButton("Mantap", null)
                .show()
            return
        }
        val input = EditText(this).apply {
            hint = "Masukkan Kode Lisensi (Contoh: ADYFATIE2026)"
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("👑 Aktivasi ADYFATIE PRO")
            .setMessage("Masukkan kode voucher/lisensi member Adyfatie Studio:")
            .setView(input)
            .setPositiveButton("Aktivasi Sekarang") { _, _ ->
                val code = input.text.toString().trim().uppercase()
                if (code == "ADYFATIE2026" || code == "STUDIOVIP" || code == "PRO999") {
                    isProUnlocked = true
                    getSharedPreferences("adyfatie_super_app_v2", Context.MODE_PRIVATE)
                        .edit().putBoolean("is_pro_unlocked", true).apply()
                    premiumStatusText.text = "PRO AKTIF"
                    Toast.makeText(this, "Selamat! Akun PRO Berhasil Diaktifkan!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Kode tidak valid. Gunakan: ADYFATIE2026", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Nanti", null)
            .show()
    }
        private fun buildTopHeader(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(Color.parseColor("#080E21"))
        setPadding(dp(12), dp(10), dp(12), dp(10))

        addView(ImageView(this@MainActivity).apply {
            setImageDrawable(icon("clapper", "#00D2FF", "#7C3AED", 100))
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { rightMargin = dp(10) }
        })

        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(TextView(this@MainActivity).apply {
                text = "ADYFATIE"; textSize = 17f; typeface = fontBold; setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = "AI SUPER APP"; textSize = 9.5f; typeface = fontBold; setTextColor(Color.parseColor("#00D2FF"))
            })
        })

        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#241C08"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#D4AF37"))
            }
            setPadding(dp(10), dp(5), dp(12), dp(5))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(icon("crown", "#FACC15", "#D97706", 48))
                layoutParams = LinearLayout.LayoutParams(dp(14), dp(14)).apply { rightMargin = dp(5) }
            })
            premiumStatusText = TextView(this@MainActivity).apply {
                text = if (isProUnlocked) "PRO AKTIF" else "PREMIUM"
                textSize = 9.5f; typeface = fontBold; setTextColor(Color.parseColor("#FACC15"))
            }
            addView(premiumStatusText)
            setOnClickListener { showLicenseActivationDialog() }
        })

        addView(FrameLayout(this@MainActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(icon("user_avatar", "#1E3A8A", "#38BDF8", 96))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setStroke(dp(2), Color.parseColor("#38BDF8"))
                }
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
            addView(View(this@MainActivity).apply {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#10B981")); shape = GradientDrawable.OVAL
                }
                layoutParams = FrameLayout.LayoutParams(dp(10), dp(10), Gravity.BOTTOM or Gravity.END)
            })
            setOnClickListener { showMultiAccountManagerDialog() }
        })
    }

    private fun buildLeftSidebar(): ScrollView {
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundColor(Color.parseColor("#080F24"))
            layoutParams = LinearLayout.LayoutParams(dp(76), -1)
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(5), dp(4), dp(5), dp(16))
        }
        val menus = listOf(
            Triple("Beranda", "home", "#38BDF8"),
            Triple("AI Center", "chip", "#00D2FF"),
            Triple("Video & Sosmed", "play_box", "#60A5FA"),
            Triple("Multi Account", "users", "#38BDF8"),
            Triple("App Manager", "grid", "#38BDF8"),
            Triple("Image Studio", "image", "#60A5FA"),
            Triple("Video Studio", "clapper", "#38BDF8"),
            Triple("Audio Studio", "music", "#818CF8"),
            Triple("Tools Lengkap", "star", "#FACC15"),
            Triple("Pengaturan", "gear", "#94A3B8")
        )
        menus.forEach { (label, iconType, tintHex) ->
            val itemBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(3), dp(7), dp(3), dp(7))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(4) }
                setOnClickListener {
                    activeSidebarMenu = label
                    updateSidebarHighlight()
                    handleSidebarAction(label)
                }
            }
            itemBox.addView(ImageView(this).apply {
                setImageDrawable(icon(iconType, tintHex, "#2563EB", 64))
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
            })
            itemBox.addView(TextView(this).apply {
                text = label; textSize = 8.5f; typeface = fontRegular; gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(3), 0, 0)
            })
            sidebarViews[label] = itemBox
            col.addView(itemBox)
        }

        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A160B")); cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#D4AF37"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(icon("crown", "#FACC15", "#D97706", 56))
                layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
            })
            addView(TextView(this@MainActivity).apply {
                text = if (isProUnlocked) "Member\nPRO" else "Upgrade\nPremium"
                textSize = 8.5f; typeface = fontBold; gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#FACC15")); setPadding(0, dp(2), 0, 0)
            })
            setOnClickListener { showLicenseActivationDialog() }
        })

        updateSidebarHighlight()
        scroll.addView(col)
        return scroll
    }

    private fun updateSidebarHighlight() {
        sidebarViews.forEach { (label, box) ->
            val isActive = label == activeSidebarMenu
            box.background = if (isActive) {
                GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#2563EB"))
                ).apply { cornerRadius = dp(11).toFloat(); setStroke(dp(1), Color.parseColor("#7DD3FC")) }
            } else null
            val tv = box.getChildAt(1) as TextView
            tv.setTextColor(if (isActive) Color.WHITE else Color.parseColor("#CBD5E1"))
            tv.typeface = if (isActive) fontBold else fontRegular
        }
    }

    private fun buildMainDashboard(): ScrollView {
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(22))
        }

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#1D4ED8"), Color.parseColor("#3B28CC"), Color.parseColor("#7E22CE"))
            ).apply { cornerRadius = dp(14).toFloat(); setStroke(dp(1), Color.parseColor("#38BDF8")) }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }

            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(icon("robot", "#38BDF8", "#1E3A8A", 140))
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { rightMargin = dp(10) }
            })
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = "Selamat Datang\ndi ADYFATIE AI SUPER APP"
                    textSize = 12.5f; typeface = fontBold; setTextColor(Color.WHITE)
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Satu Aplikasi, Banyak Kemungkinan..."
                    textSize = 9.5f; typeface = fontRegular; setTextColor(Color.parseColor("#E0F2FE"))
                    setPadding(0, dp(2), 0, dp(6))
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Buka Video Studio 9:16  ›"
                    textSize = 9.5f; typeface = fontBold; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0284C7")); cornerRadius = dp(16).toFloat()
                        setStroke(dp(1), Color.parseColor("#7DD3FC"))
                    }
                    setPadding(dp(12), dp(4), dp(12), dp(4))
                    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END }
                    setOnClickListener { openNativeStudio("Video Studio") }
                })
            })
        })

        content.addView(buildSectionContainer("✦ AI Center", "+ Pin App ›") { showPinAppDialog("AI Center") }.apply {
            aiGrid = GridLayout(this@MainActivity).apply {
                columnCount = 3; layoutParams = LinearLayout.LayoutParams(-1, -2)
            }
            addView(aiGrid)
        })

        content.addView(buildSectionContainer("▶ Video & Sosial Media", "+ Pin App ›") { showPinAppDialog("Video & Sosmed") }.apply {
            val hScroll = HorizontalScrollView(this@MainActivity).apply {
                isHorizontalScrollBarEnabled = false; layoutParams = LinearLayout.LayoutParams(-1, -2)
            }
            sosmedRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            hScroll.addView(sosmedRow)
            addView(hScroll)
        })

        content.addView(buildSectionContainer("❖ Multi Account & Dual Space", "Kelola ›") { showMultiAccountManagerDialog() }.apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(ImageView(this@MainActivity).apply {
                    setImageDrawable(icon("users", "#10B981", "#2563EB", 80))
                    layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply { rightMargin = dp(8) }
                })
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(TextView(this@MainActivity).apply {
                        text = "Kelola Banyak Akun & Kloning"; textSize = 10.5f; typeface = fontBold; setTextColor(Color.WHITE)
                    })
                    addView(TextView(this@MainActivity).apply {
                        text = "Sesi aktif: $currentProfile • Dual App Ready"; textSize = 8.5f; setTextColor(Color.parseColor("#94A3B8"))
                    })
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Kelola Akun ›"; textSize = 9.5f; typeface = fontBold; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { setColor(Color.parseColor("#0284C7")); cornerRadius = dp(14).toFloat() }
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    setOnClickListener { showMultiAccountManagerDialog() }
                })
            })
        })

        scroll.addView(content)
        return scroll
    }
        private fun renderAiCenterGrid() {
        aiGrid.removeAllViews()
        val addBtn = AppItem("Tambah", "+ Pin App", "PIN_AI", emptyList(), "", "#1E293B", "#38BDF8", "grid")
        (baseAiApps + customAiApps + addBtn).forEach { app ->
            val params = GridLayout.LayoutParams().apply {
                width = 0; height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            aiGrid.addView(createAiGridCard(app), params)
        }
    }

    private fun renderSosmedRow() {
        sosmedRow.removeAllViews()
        val addBtn = AppItem("Tambah", "Pin App", "PIN_SOSMED", emptyList(), "", "#1E293B", "#475569", "grid")
        (baseSosmedApps + customSosmedApps + addBtn).forEach { app ->
            sosmedRow.addView(createSosmedMiniCard(app), LinearLayout.LayoutParams(dp(58), -2).apply {
                setMargins(dp(3), 0, dp(3), 0)
            })
        }
    }

    private fun buildSectionContainer(title: String, actionText: String, onAction: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#111B33"), Color.parseColor("#0A1124"))
            ).apply { cornerRadius = dp(14).toFloat(); setStroke(dp(1), Color.parseColor("#23437D")) }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }

            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(2), 0, dp(2), dp(6))
                addView(TextView(this@MainActivity).apply {
                    text = title; textSize = 12f; typeface = fontBold; setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                addView(TextView(this@MainActivity).apply {
                    text = actionText; textSize = 9.5f; typeface = fontBold; setTextColor(Color.parseColor("#38BDF8"))
                    setOnClickListener { onAction() }
                })
            })
        }

    private fun createAiGridCard(app: AppItem): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(4), dp(8), dp(4), dp(7))
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#1A2A4F"), Color.parseColor("#0F1830"))
        ).apply { cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.parseColor("#345FA8")) }

        addView(ImageView(this@MainActivity).apply {
            setImageDrawable(getAppIconDrawable(app))
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
        })

        val footerRow = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(5), dp(2), 0); layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        footerRow.addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(TextView(this@MainActivity).apply {
                text = app.name; textSize = 9.5f; typeface = fontBold; maxLines = 1
                ellipsize = TextUtils.TruncateAt.END; setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = app.subtitle; textSize = 7.5f; maxLines = 1; setTextColor(Color.parseColor("#93C5FD"))
            })
        })
        footerRow.addView(TextView(this@MainActivity).apply {
            text = if (app.labelMatch == "PIN_AI") "+" else "›"
            textSize = 10f; typeface = fontBold; setTextColor(Color.parseColor("#93C5FD")); gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E3A8A")); shape = GradientDrawable.OVAL; setStroke(dp(1), Color.parseColor("#3B82F6"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(14), dp(14))
        })
        addView(footerRow)

        setOnClickListener {
            if (app.labelMatch == "PIN_AI") showPinAppDialog("AI Center") else launchAppOrWorkspace(app)
        }
    }

    private fun createSosmedMiniCard(app: AppItem): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(4), dp(6), dp(4), dp(6))
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#121E3B")); cornerRadius = dp(10).toFloat(); setStroke(dp(1), Color.parseColor("#284785"))
        }
        addView(ImageView(this@MainActivity).apply {
            setImageDrawable(getAppIconDrawable(app)); scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        })
        addView(TextView(this@MainActivity).apply {
            text = app.name; textSize = 8.5f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER; setTextColor(Color.WHITE); setPadding(0, dp(4), 0, 0)
        })
        setOnClickListener {
            if (app.labelMatch == "PIN_SOSMED") showPinAppDialog("Video & Sosmed") else launchAppOrWorkspace(app)
        }
    }

    private fun buildBottomBar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(Color.parseColor("#080E21"))
        layoutParams = FrameLayout.LayoutParams(-1, dp(52), Gravity.BOTTOM)

        val tabs = listOf(
            Triple("Home", "home", true), Triple("File", "folder", false),
            Triple("SPACE", "", false), Triple("Studio", "clapper", false), Triple("Menu", "grid", false)
        )
        tabs.forEach { (label, iconType, isSelected) ->
            if (label == "SPACE") {
                addView(View(this@MainActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(64), -1) })
            } else {
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                    addView(ImageView(this@MainActivity).apply {
                        val c = if (isSelected) "#38BDF8" else "#94A3B8"
                        setImageDrawable(icon(iconType, c, c, 56)); layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                    })
                    addView(TextView(this@MainActivity).apply {
                        text = label; textSize = 9f; typeface = if (isSelected) fontBold else fontRegular
                        setTextColor(if (isSelected) Color.parseColor("#38BDF8") else Color.parseColor("#94A3B8"))
                        setPadding(0, dp(2), 0, 0)
                    })
                    setOnClickListener {
                        when (label) {
                            "Home" -> closeAllOverlays()
                            "File" -> openDownloadsFolder()
                            "Studio" -> openNativeStudio("Video Studio")
                            "Menu" -> openInstalledAppPicker()
                        }
                    }
                })
            }
        }
    }

    private fun buildRocketCenterButton(): ImageView = ImageView(this).apply {
        setImageDrawable(icon("rocket", "#FFFFFF", "#BAE6FD", 84))
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#0284C7"), Color.parseColor("#1D4ED8"))
        ).apply { shape = GradientDrawable.OVAL; setStroke(dp(2), Color.parseColor("#38BDF8")) }
        elevation = dp(8).toFloat()
        layoutParams = FrameLayout.LayoutParams(dp(54), dp(54), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(10)
        }
        setOnClickListener { openNativeStudio("Video Studio") }
    }

    private fun openNativeStudio(type: String) {
        studioManager.show(type)
        workspaceOverlay.visibility = View.GONE
        studioManager.rootView.visibility = View.VISIBLE
    }

    private fun handleSidebarAction(label: String) {
        when (label) {
            "Beranda" -> closeAllOverlays()
            "App Manager" -> openInstalledAppPicker()
            "Multi Account" -> showMultiAccountManagerDialog()
            "Image Studio" -> openNativeStudio("Image Studio")
            "Video Studio" -> openNativeStudio("Video Studio")
            "Audio Studio" -> openNativeStudio("Audio Studio")
            "Tools Lengkap" -> showLicenseActivationDialog()
            else -> Toast.makeText(this, "Menu $label aktif", Toast.LENGTH_SHORT).show()
        }
    }

    private fun closeAllOverlays() {
        workspaceOverlay.visibility = View.GONE
        studioManager.rootView.visibility = View.GONE
        activeSidebarMenu = "Beranda"
        updateSidebarHighlight()
    }

    private fun showMultiAccountManagerDialog() {
        val options = arrayOf(
            "🔄 Ganti Profil Sesi Web ($currentProfile)",
            "➕ Tambah Profil Sesi Baru",
            "📱 Buka Aplikasi Ganda HP (Dual Apps)",
            "👥 Kelola Akun Google Perangkat"
        )
        AlertDialog.Builder(this)
            .setTitle("❖ Multi Account & App Cloner")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> AlertDialog.Builder(this).setTitle("Pilih Sesi Akun")
                        .setItems(profiles.toTypedArray()) { _, i ->
                            currentProfile = profiles[i]
                            workspaceProfileChip.text = "$currentProfile ▾"
                            if (workspaceOverlay.visibility == View.VISIBLE) openWebWorkspace(currentService, currentUrl)
                        }.show()
                    1 -> {
                        val input = EditText(this).apply { hint = "Nama profil (Misal: Akun Flow 4)" }
                        AlertDialog.Builder(this).setTitle("Tambah Profil").setView(input)
                            .setPositiveButton("Simpan") { _, _ ->
                                val n = input.text.toString().trim()
                                if (n.isNotEmpty()) { profiles.add(n); currentProfile = n }
                            }.setNegativeButton("Batal", null).show()
                    }
                    2 -> {
                        try { startActivity(Intent().setClassName("com.miui.securitycore", "com.miui.xspace.ui.activity.XSpaceSettingActivity")) }
                        catch (_: Exception) { startActivity(Intent("android.settings.APPLICATION_SETTINGS")) }
                    }
                    3 -> try { startActivity(Intent(android.provider.Settings.ACTION_SYNC_SETTINGS)) } catch (_: Exception) { }
                }
            }
            .setNegativeButton("Tutup", null).show()
    }

    private fun findInstalledPackage(app: AppItem): String? {
        val pm = packageManager
        for (pkg in app.candidatePackages) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        if (app.labelMatch.isNotBlank() && !app.labelMatch.startsWith("PIN_")) {
            val installed = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }, PackageManager.MATCH_ALL)
            val match = installed.firstOrNull {
                val lbl = it.loadLabel(pm).toString()
                lbl.equals(app.labelMatch, ignoreCase = true) ||
                        (app.name == "Google Flow" && lbl.contains("Google Flow", ignoreCase = true))
            }
            if (match != null) return match.activityInfo.packageName
        }
        return null
    }

    private fun getAppIconDrawable(app: AppItem): Drawable {
        findInstalledPackage(app)?.let { pkg ->
            try { return packageManager.getApplicationIcon(pkg) } catch (_: Exception) { }
        }
        return icon(app.vectorType, app.startColor, app.endColor, 96)
    }

    private fun launchAppOrWorkspace(app: AppItem) {
        findInstalledPackage(app)?.let { pkg ->
            packageManager.getLaunchIntentForPackage(pkg)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(it); return
            }
        }
        if (app.fallbackUrl.isNotBlank()) openWebWorkspace(app.name, app.fallbackUrl)
        else Toast.makeText(this, "Aplikasi ${app.name} belum terpasang", Toast.LENGTH_SHORT).show()
    }

    private fun openWebWorkspace(serviceName: String, url: String) {
        currentService = serviceName; currentUrl = url
        workspaceTitle.text = serviceName; workspaceProfileChip.text = "$currentProfile ▾"
        val wv = webViews.getOrPut("$currentService|$currentProfile") { createConfiguredWebView(url) }
        webContainer.removeAllViews()
        if (wv.parent != null) (wv.parent as ViewGroup).removeView(wv)
        webContainer.addView(wv, FrameLayout.LayoutParams(-1, -1))
        studioManager.rootView.visibility = View.GONE
        workspaceOverlay.visibility = View.VISIBLE
    }

    private fun buildWorkspaceOverlay(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#050914"))
        layoutParams = FrameLayout.LayoutParams(-1, -1)
        val bar = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0A1229")); setPadding(dp(12), dp(8), dp(12), dp(8))
            addView(TextView(this@MainActivity).apply {
                text = "‹ Home"; textSize = 11f; typeface = fontBold; setTextColor(Color.WHITE)
                background = GradientDrawable().apply { setColor(Color.parseColor("#1E3A8A")); cornerRadius = dp(12).toFloat() }
                setPadding(dp(10), dp(6), dp(10), dp(6)); setOnClickListener { closeAllOverlays() }
            })
            workspaceTitle = TextView(this@MainActivity).apply {
                text = currentService; textSize = 13f; typeface = fontBold; setTextColor(Color.WHITE)
                setPadding(dp(10), 0, dp(6), 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            workspaceProfileChip = TextView(this@MainActivity).apply {
                text = "$currentProfile ▾"; textSize = 10f; typeface = fontBold; setTextColor(Color.BLACK)
                background = GradientDrawable().apply { setColor(Color.parseColor("#FACC15")); cornerRadius = dp(12).toFloat() }
                setPadding(dp(10), dp(5), dp(10), dp(5)); setOnClickListener { showMultiAccountManagerDialog() }
            }
            addView(workspaceTitle); addView(workspaceProfileChip)
            addView(TextView(this@MainActivity).apply {
                text = " ↻"; textSize = 16f; typeface = fontBold; setTextColor(Color.WHITE); setPadding(dp(8), 0, 0, 0)
                setOnClickListener { webViews["$currentService|$currentProfile"]?.reload() }
            })
        }
        loadingBar = ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; layoutParams = LinearLayout.LayoutParams(-1, dp(3))
        }
        webContainer = FrameLayout(this@MainActivity).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        addView(bar); addView(loadingBar); addView(webContainer)
    }

    private fun openInstalledAppPicker() {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }, PackageManager.MATCH_ALL).sortedBy { it.loadLabel(pm).toString().lowercase() }
        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
        AlertDialog.Builder(this).setTitle("App Manager (${apps.size} Aplikasi)")
            .setItems(names) { _, which ->
                pm.getLaunchIntentForPackage(apps[which].activityInfo.packageName)?.let { startActivity(it) }
            }.setNegativeButton("Tutup", null).show()
    }

    private fun openDownloadsFolder() {
        try { startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS)) }
        catch (_: Exception) { Toast.makeText(this, "Membuka folder Download", Toast.LENGTH_SHORT).show() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(initialUrl: String?): WebView = WebView(this).apply {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            WebViewCompat.setProfile(this, currentProfile.replace(" ", "_"))
        }
        settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true; databaseEnabled = true
            allowFileAccess = true; allowContentAccess = true; useWideViewPort = true
            loadWithOverviewMode = true; setSupportMultipleWindows(true); javaScriptCanOpenWindowsAutomatically = true
            userAgentString = WebSettings.getDefaultUserAgent(this@MainActivity).replace("; wv", "").replace("Version/4.0 ", "")
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                loadingBar.visibility = if (newProgress < 100) View.VISIBLE else View.INVISIBLE
                loadingBar.progress = newProgress
            }
            override fun onPermissionRequest(request: PermissionRequest?) { request?.grant(request.resources) }
            override fun onShowFileChooser(webView: WebView?, callback: ValueCallback<Array<Uri>>?, fileChooserParams: FileChooserParams?): Boolean {
                filePathCallback?.onReceiveValue(null); filePathCallback = callback
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
                return try { fileChooserLauncher.launch(Intent.createChooser(intent, "Pilih File")); true } catch (_: Exception) { filePathCallback = null; false }
            }
            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
                val popup = createConfiguredWebView(null)
                popup.webChromeClient = object : WebChromeClient() { override fun onCloseWindow(window: WebView?) { webContainer.removeView(popup) } }
                webContainer.addView(popup, FrameLayout.LayoutParams(-1, -1))
                (resultMsg?.obj as? WebView.WebViewTransport)?.webView = popup; resultMsg?.sendToTarget()
                return true
            }
        }
        if (!initialUrl.isNullOrBlank()) loadUrl(initialUrl)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

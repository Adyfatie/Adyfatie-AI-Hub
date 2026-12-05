package com.v15h4l.template

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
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
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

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
    private lateinit var dashboardScroll: ScrollView
    private lateinit var workspaceOverlay: LinearLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var workspaceTitle: TextView
    private lateinit var workspaceProfileChip: TextView
    private lateinit var loadingBar: ProgressBar

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val webViews = mutableMapOf<String, WebView>()
    private val profiles = mutableListOf("Akun 1", "Akun 2", "Akun 3")
    private var currentService = "Google Flow"
    private var currentUrl = "https://labs.google/fx/tools/flow"
    private var currentProfile = "Akun 1"
    private var activeSidebarMenu = "Beranda"

    private val sidebarViews = mutableMapOf<String, LinearLayout>()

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

    // 9 Aplikasi AI Center (Otomatis ambil ikon asli APK di HP jika terinstal)
    private val aiCenterApps = listOf(
        AppItem(
            "Gemini", "Google AI", "Gemini",
            listOf("com.google.android.apps.bard"),
            "https://gemini.google.com", "#2563EB", "#38BDF8", "gemini"
        ),
        AppItem(
            "ChatGPT", "OpenAI", "ChatGPT",
            listOf("com.openai.chatgpt"),
            "https://chatgpt.com", "#059669", "#34D399", "gpt"
        ),
        AppItem(
            "Claude", "Anthropic", "Claude",
            listOf("com.anthropic.claude"),
            "https://claude.ai", "#EA580C", "#FDBA74", "claude"
        ),
        AppItem(
            "Google Flow", "AI Video", "Google Flow",
            listOf("com.google.android.apps.labs.flow", "com.google.android.apps.video", "com.google.android.apps.flow"),
            "https://labs.google/fx/tools/flow", "#0284C7", "#38BDF8", "flow"
        ),
        AppItem(
            "Muse AI", "Gambar AI", "Muse",
            listOf("ai.muse.app", "com.muse.ai"),
            "https://muse.ai", "#6D28D9", "#A78BFA", "muse"
        ),
        AppItem(
            "Dola AI", "AI Kreatif", "Dola",
            listOf("com.larus.nova", "com.cici.ai"),
            "https://www.cici.com", "#7C3AED", "#C084FC", "dola"
        ),
        AppItem(
            "Migo AI", "Asisten AI", "Migo",
            listOf("com.facebook.stella", "com.migo.ai"),
            "https://www.meta.ai", "#1D4ED8", "#60A5FA", "migo"
        ),
        AppItem(
            "Dreamina", "AI Creator", "Dreamina",
            listOf("com.lemon.dreamina", "com.bytedance.dreamina"),
            "https://dreamina.capcut.com", "#0891B2", "#22D3EE", "dreamina"
        ),
        AppItem(
            "Lainnya", "AI Lainnya", "OPEN_APP_MANAGER",
            emptyList(),
            "https://gemini.google.com/canvas", "#334155", "#64748B", "grid"
        )
    )

    // 5 Aplikasi Video & Sosial Media (Otomatis ambil ikon asli APK di HP)
    private val sosmedApps = listOf(
        AppItem("TikTok", "Video", "TikTok", listOf("com.ss.android.ugc.trill", "com.zhiliaoapp.musically"), "https://www.tiktok.com", "#111827", "#EC4899", "tiktok"),
        AppItem("Instagram", "Reels", "Instagram", listOf("com.instagram.android"), "https://www.instagram.com", "#C026D3", "#F43F5E", "ig"),
        AppItem("Facebook", "Sosmed", "Facebook", listOf("com.facebook.katana", "com.facebook.lite"), "https://www.facebook.com", "#1D4ED8", "#3B82F6", "fb"),
        AppItem("YouTube", "Shorts", "YouTube", listOf("com.google.android.youtube"), "https://www.youtube.com", "#DC2626", "#EF4444", "yt"),
        AppItem("Lainnya", "App HP", "OPEN_APP_MANAGER", emptyList(), "", "#1E293B", "#475569", "grid")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val neededPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.CAMERA)
        }
        permissionLauncher.launch(neededPermissions)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (workspaceOverlay.visibility == View.VISIBLE) {
                    val wv = webViews["$currentService|$currentProfile"]
                    if (wv != null && wv.canGoBack()) wv.goBack() else closeWorkspace()
                } else {
                    finish()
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

        rootFrame.addView(mainShell)
        rootFrame.addView(workspaceOverlay)
        setContentView(rootFrame)
    }

    // --- DETEKSI APLIKASI ASLI DI HP (TERMASUK GOOGLE FLOW YANG BARU DIINSTAL) ---
    private fun findInstalledPackage(app: AppItem): String? {
        val pm = packageManager
        // 1. Cek daftar package name kandidat
        for (pkg in app.candidatePackages) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        // 2. Cari otomatis berdasarkan nama aplikasi terinstal di HP (misal: "Google Flow")
        if (app.labelMatch.isNotBlank() && app.labelMatch != "OPEN_APP_MANAGER") {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val installed = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            val match = installed.firstOrNull {
                val label = it.loadLabel(pm).toString()
                label.equals(app.labelMatch, ignoreCase = true) ||
                        (app.name == "Google Flow" && label.contains("Google Flow", ignoreCase = true))
            }
            if (match != null) return match.activityInfo.packageName
        }
        return null
    }

    private fun getAppIconDrawable(app: AppItem): Drawable {
        val installedPkg = findInstalledPackage(app)
        if (installedPkg != null) {
            try {
                return packageManager.getApplicationIcon(installedPkg)
            } catch (_: Exception) { }
        }
        // Jika belum terinstal, buat ikon vektor beresolusi tinggi (bukan emoji jelek)
        return createSharpVectorIcon(app.vectorType, app.startColor, app.endColor, 96)
    }

    // --- HEADER ATAS DENGAN LOGO CLAPPERBOARD NEON TAJAM ---
    private fun buildTopHeader(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#080E21"))
            setPadding(dp(12), dp(10), dp(12), dp(10))

            // Logo Clapperboard Neon (Canvas Vector)
            val logoView = ImageView(this@MainActivity).apply {
                setImageDrawable(createSharpVectorIcon("clapper", "#00D2FF", "#7C3AED", 100))
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                    rightMargin = dp(10)
                }
            }

            val titleCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            titleCol.addView(TextView(this@MainActivity).apply {
                text = "ADYFATIE"
                textSize = 17f
                typeface = fontBold
                letterSpacing = 0.04f
                setTextColor(Color.WHITE)
            })
            titleCol.addView(TextView(this@MainActivity).apply {
                text = "AI SUPER APP"
                textSize = 9.5f
                typeface = fontBold
                letterSpacing = 0.08f
                setTextColor(Color.parseColor("#00D2FF"))
            })

            // Pill PREMIUM dengan Ikon Mahkota Vektor Emas
            val premiumBox = LinearLayout(this@MainActivity).apply {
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
                    setImageDrawable(createSharpVectorIcon("crown", "#FACC15", "#D97706", 48))
                    layoutParams = LinearLayout.LayoutParams(dp(14), dp(14)).apply { rightMargin = dp(5) }
                })
                addView(TextView(this@MainActivity).apply {
                    text = "PREMIUM"
                    textSize = 9.5f
                    typeface = fontBold
                    setTextColor(Color.parseColor("#FACC15"))
                })
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "ADYFATIE AI SUPER APP PRO AKTIF", Toast.LENGTH_SHORT).show()
                }
            }

            // Avatar Profil dengan Status Online Hijau
            val avatarFrame = FrameLayout(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                addView(ImageView(this@MainActivity).apply {
                    setImageDrawable(createSharpVectorIcon("user_avatar", "#1E3A8A", "#38BDF8", 96))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setStroke(dp(2), Color.parseColor("#38BDF8"))
                    }
                    layoutParams = FrameLayout.LayoutParams(-1, -1)
                })
                addView(View(this@MainActivity).apply {
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#10B981"))
                        shape = GradientDrawable.OVAL
                        setStroke(dp(1), Color.parseColor("#080E21"))
                    }
                    layoutParams = FrameLayout.LayoutParams(dp(10), dp(10), Gravity.BOTTOM or Gravity.END)
                })
                setOnClickListener { showProfileDialog() }
            }

            addView(logoView)
            addView(titleCol)
            addView(premiumBox)
            addView(avatarFrame)
        }
    }

    // --- SIDEBAR KIRI DENGAN IKON VEKTOR CUSTOM TAJAM ---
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

            val ivIcon = ImageView(this).apply {
                setImageDrawable(createSharpVectorIcon(iconType, tintHex, "#2563EB", 64))
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
            }
            val tvLabel = TextView(this).apply {
                text = label
                textSize = 8.5f
                typeface = fontRegular
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, dp(3), 0, 0)
            }
            itemBox.addView(ivIcon)
            itemBox.addView(tvLabel)
            sidebarViews[label] = itemBox
            col.addView(itemBox)
        }

        // Toggle Mode Gelap
        val darkModeBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(6), dp(4), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F1830"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#1E3A8A"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }
            addView(TextView(this@MainActivity).apply {
                text = "Mode Gelap"
                textSize = 8f
                typeface = fontRegular
                setTextColor(Color.parseColor("#94A3B8"))
            })
            addView(Switch(this@MainActivity).apply {
                isChecked = true
                scaleX = 0.75f
                scaleY = 0.75f
            })
        }
        col.addView(darkModeBox)

        // Kartu Upgrade Premium Emas Bawah Sidebar
        val upgradeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A160B"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#D4AF37"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(createSharpVectorIcon("crown", "#FACC15", "#D97706", 56))
                layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
            })
            addView(TextView(this@MainActivity).apply {
                text = "Upgrade\nPremium"
                textSize = 8.5f
                typeface = fontBold
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#FACC15"))
                setPadding(0, dp(2), 0, 0)
            })
        }
        col.addView(upgradeCard)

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
                ).apply {
                    cornerRadius = dp(11).toFloat()
                    setStroke(dp(1), Color.parseColor("#7DD3FC"))
                }
            } else null
            val textView = box.getChildAt(1) as TextView
            textView.setTextColor(if (isActive) Color.WHITE else Color.parseColor("#CBD5E1"))
            textView.typeface = if (isActive) fontBold else fontRegular
        }
    }

    // --- DASHBOARD UTAMA ---
    private fun buildMainDashboard(): ScrollView {
        dashboardScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(22))
        }

        // HERO BANNER DENGAN ILUSTRASI ROBOT VEKTOR DI KIRI
        val heroBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#1D4ED8"), Color.parseColor("#3B28CC"), Color.parseColor("#7E22CE"))
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }

            // Ilustrasi Robot AI (Kiri)
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(createSharpVectorIcon("robot", "#38BDF8", "#1E3A8A", 140))
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { rightMargin = dp(10) }
            })

            // Teks & Tombol Mulai Sekarang (Kanan)
            val rightCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            rightCol.addView(TextView(this@MainActivity).apply {
                text = "Selamat Datang\ndi ADYFATIE AI SUPER APP"
                textSize = 12.5f
                typeface = fontBold
                setTextColor(Color.WHITE)
            })
            rightCol.addView(TextView(this@MainActivity).apply {
                text = "Satu Aplikasi, Banyak Kemungkinan..."
                textSize = 9.5f
                typeface = fontRegular
                setTextColor(Color.parseColor("#E0F2FE"))
                setPadding(0, dp(2), 0, dp(6))
            })
            rightCol.addView(TextView(this@MainActivity).apply {
                text = "Mulai Sekarang  ›"
                textSize = 9.5f
                typeface = fontBold
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0284C7"))
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), Color.parseColor("#7DD3FC"))
                }
                setPadding(dp(12), dp(4), dp(12), dp(4))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END }
                setOnClickListener {
                    launchAppOrWorkspace(aiCenterApps.first { it.name == "Google Flow" })
                }
            })
            addView(rightCol)
        }
        content.addView(heroBanner)

        // SECTION 1: AI CENTER (GRID 3x3 DENGAN IKON ASLI APK)
        content.addView(buildSectionContainer("✦ AI Center", "Lihat Semua ›") {
            openInstalledAppPicker()
        }.apply {
            val grid = GridLayout(this@MainActivity).apply {
                columnCount = 3
                layoutParams = LinearLayout.LayoutParams(-1, -2)
            }
            aiCenterApps.forEach { app ->
                val card = createAiGridCard(app)
                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                grid.addView(card, params)
            }
            addView(grid)
        })

        // SECTION 2: VIDEO & SOSIAL MEDIA (IKON ASLI APK)
        content.addView(buildSectionContainer("▶ Video & Sosial Media", "Lihat Semua ›") {
            openInstalledAppPicker()
        }.apply {
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2)
            }
            sosmedApps.forEach { app ->
                val item = createSosmedMiniCard(app)
                row.addView(item, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(2), 0, dp(2), 0)
                })
            }
            addView(row)
        })

        // SECTION 3: MULTI ACCOUNT
        content.addView(buildSectionContainer("❖ Multi Account", "Lihat Semua ›") {
            showProfileDialog()
        }.apply {
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(createSharpVectorIcon("users", "#10B981", "#2563EB", 80))
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply { rightMargin = dp(8) }
            })
            val descCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = "Kelola Banyak Akun\nDalam Satu Aplikasi"
                    textSize = 10.5f
                    typeface = fontBold
                    setTextColor(Color.WHITE)
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Aktif: $currentProfile"
                    textSize = 8.5f
                    typeface = fontRegular
                    setTextColor(Color.parseColor("#94A3B8"))
                })
            }
            val btnManage = TextView(this@MainActivity).apply {
                text = "Kelola Akun ›"
                textSize = 9.5f
                typeface = fontBold
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0284C7"))
                    cornerRadius = dp(14).toFloat()
                }
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setOnClickListener { showProfileDialog() }
            }
            row.addView(descCol)
            row.addView(btnManage)
            addView(row)
        })

        dashboardScroll.addView(content)
        return dashboardScroll
    }

    private fun buildSectionContainer(
        title: String,
        actionText: String,
        onAction: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#111B33"), Color.parseColor("#0A1124"))
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#23437D"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }

            val header = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), 0, dp(2), dp(6))
                addView(TextView(this@MainActivity).apply {
                    text = title
                    textSize = 12f
                    typeface = fontBold
                    setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                addView(TextView(this@MainActivity).apply {
                    text = actionText
                    textSize = 9.5f
                    typeface = fontRegular
                    setTextColor(Color.parseColor("#38BDF8"))
                    setOnClickListener { onAction() }
                })
            }
            addView(header)
        }
    }

    private fun createAiGridCard(app: AppItem): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(7))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1A2A4F"), Color.parseColor("#0F1830"))
            ).apply {
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor("#345FA8"))
            }

            // Ikon APK Asli (Jika terinstal di HP) atau Vektor Tajam
            val ivIcon = ImageView(this@MainActivity).apply {
                setImageDrawable(getAppIconDrawable(app))
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            }

            // Baris Bawah: Nama + Subjudul di kiri, Lingkaran Panah › di kanan (Persis Mockup)
            val footerRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(5), dp(2), 0)
                layoutParams = LinearLayout.LayoutParams(-1, -2)
            }

            val textCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = app.name
                    textSize = 9.5f
                    typeface = fontBold
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(Color.WHITE)
                })
                addView(TextView(this@MainActivity).apply {
                    text = app.subtitle
                    textSize = 7.5f
                    typeface = fontRegular
                    maxLines = 1
                    setTextColor(Color.parseColor("#93C5FD"))
                })
            }

            val arrowCircle = TextView(this@MainActivity).apply {
                text = "›"
                textSize = 10f
                typeface = fontBold
                setTextColor(Color.parseColor("#93C5FD"))
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1E3A8A"))
                    shape = GradientDrawable.OVAL
                    setStroke(dp(1), Color.parseColor("#3B82F6"))
                }
                layoutParams = LinearLayout.LayoutParams(dp(14), dp(14))
            }

            footerRow.addView(textCol)
            footerRow.addView(arrowCircle)

            addView(ivIcon)
            addView(footerRow)

            setOnClickListener {
                if (app.labelMatch == "OPEN_APP_MANAGER") {
                    openInstalledAppPicker()
                } else {
                    launchAppOrWorkspace(app)
                }
            }
        }
    }

    private fun createSosmedMiniCard(app: AppItem): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(6), dp(2), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#121E3B"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#284785"))
            }

            val ivIcon = ImageView(this@MainActivity).apply {
                setImageDrawable(getAppIconDrawable(app))
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            }

            addView(ivIcon)
            addView(TextView(this@MainActivity).apply {
                text = app.name
                textSize = 8.5f
                typeface = fontRegular
                maxLines = 1
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(0, dp(4), 0, 0)
            })
            setOnClickListener {
                if (app.labelMatch == "OPEN_APP_MANAGER") {
                    openInstalledAppPicker()
                } else {
                    launchAppOrWorkspace(app)
                }
            }
        }
    }

    // --- BOTTOM BAR + TOMBOL ROKET VEKTOR TENGAH ---
    private fun buildBottomBar(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#080E21"))
            layoutParams = FrameLayout.LayoutParams(-1, dp(52), Gravity.BOTTOM)

            val tabs = listOf(
                Triple("Home", "home", true),
                Triple("File", "folder", false),
                Triple("SPACE", "", false),
                Triple("Notifikasi", "bell", false),
                Triple("Menu", "grid", false)
            )

            tabs.forEach { (label, iconType, isSelected) ->
                if (label == "SPACE") {
                    addView(View(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(64), -1)
                    })
                } else {
                    val tabBox = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                        addView(ImageView(this@MainActivity).apply {
                            val color = if (isSelected) "#38BDF8" else "#94A3B8"
                            setImageDrawable(createSharpVectorIcon(iconType, color, color, 56))
                            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                        })
                        addView(TextView(this@MainActivity).apply {
                            text = label
                            textSize = 9f
                            typeface = if (isSelected) fontBold else fontRegular
                            setTextColor(if (isSelected) Color.parseColor("#38BDF8") else Color.parseColor("#94A3B8"))
                            setPadding(0, dp(2), 0, 0)
                        })
                        setOnClickListener {
                            when (label) {
                                "Home" -> closeWorkspace()
                                "File" -> openDownloadsFolder()
                                "Notifikasi" -> Toast.makeText(this@MainActivity, "3 Pembaruan Studio Aktif", Toast.LENGTH_SHORT).show()
                                "Menu" -> openInstalledAppPicker()
                            }
                        }
                    }
                    addView(tabBox)
                }
            }
        }
    }

    private fun buildRocketCenterButton(): ImageView {
        return ImageView(this).apply {
            setImageDrawable(createSharpVectorIcon("rocket", "#FFFFFF", "#BAE6FD", 84))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0284C7"), Color.parseColor("#1D4ED8"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#38BDF8"))
            }
            elevation = dp(8).toFloat()
            layoutParams = FrameLayout.LayoutParams(dp(54), dp(54), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(10)
            }
            setOnClickListener {
                launchAppOrWorkspace(aiCenterApps.first { it.name == "Google Flow" })
            }
        }
    }

    // --- WORKSPACE WEB MULTI-AKUN (CADANGAN JIKA APLIKASI BELUM TERINSTAL) ---
    private fun buildWorkspaceOverlay(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050914"))
            layoutParams = FrameLayout.LayoutParams(-1, -1)

            val bar = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#0A1229"))
                setPadding(dp(12), dp(8), dp(12), dp(8))

                val btnBack = TextView(this@MainActivity).apply {
                    text = "‹ Home"
                    textSize = 11f
                    typeface = fontBold
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#1E3A8A"))
                        cornerRadius = dp(12).toFloat()
                    }
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    setOnClickListener { closeWorkspace() }
                }

                workspaceTitle = TextView(this@MainActivity).apply {
                    text = currentService
                    textSize = 13f
                    typeface = fontBold
                    setTextColor(Color.WHITE)
                    setPadding(dp(10), 0, dp(6), 0)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                }

                workspaceProfileChip = TextView(this@MainActivity).apply {
                    text = "$currentProfile ▾"
                    textSize = 10f
                    typeface = fontBold
                    setTextColor(Color.BLACK)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#FACC15"))
                        cornerRadius = dp(12).toFloat()
                    }
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    setOnClickListener { showProfileDialog() }
                }

                val btnReload = TextView(this@MainActivity).apply {
                    text = " ↻"
                    textSize = 16f
                    typeface = fontBold
                    setTextColor(Color.WHITE)
                    setPadding(dp(8), 0, 0, 0)
                    setOnClickListener { webViews["$currentService|$currentProfile"]?.reload() }
                }

                addView(btnBack)
                addView(workspaceTitle)
                addView(workspaceProfileChip)
                addView(btnReload)
            }

            loadingBar = ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                layoutParams = LinearLayout.LayoutParams(-1, dp(3))
            }

            webContainer = FrameLayout(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            }

            addView(bar)
            addView(loadingBar)
            addView(webContainer)
        }
    }

    private fun launchAppOrWorkspace(app: AppItem) {
        val installedPkg = findInstalledPackage(app)
        if (installedPkg != null) {
            val launchIntent = packageManager.getLaunchIntentForPackage(installedPkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                return
            }
        }
        if (app.fallbackUrl.isNotBlank()) {
            openWebWorkspace(app.name, app.fallbackUrl)
        } else {
            Toast.makeText(this, "Aplikasi ${app.name} belum terpasang", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openWebWorkspace(serviceName: String, url: String) {
        currentService = serviceName
        currentUrl = url
        workspaceTitle.text = serviceName
        workspaceProfileChip.text = "$currentProfile ▾"

        val key = "$currentService|$currentProfile"
        val wv = webViews.getOrPut(key) { createConfiguredWebView(url) }

        webContainer.removeAllViews()
        if (wv.parent != null) (wv.parent as ViewGroup).removeView(wv)
        webContainer.addView(wv, FrameLayout.LayoutParams(-1, -1))
        workspaceOverlay.visibility = View.VISIBLE
    }

    private fun closeWorkspace() {
        workspaceOverlay.visibility = View.GONE
        activeSidebarMenu = "Beranda"
        updateSidebarHighlight()
    }

    private fun handleSidebarAction(label: String) {
        when (label) {
            "Beranda" -> closeWorkspace()
            "App Manager" -> openInstalledAppPicker()
            "Multi Account" -> showProfileDialog()
            "Image Studio" -> launchAppOrWorkspace(aiCenterApps.first { it.name == "Dreamina" })
            "Video Studio" -> launchAppOrWorkspace(aiCenterApps.first { it.name == "Google Flow" })
            "Audio Studio" -> openWebWorkspace("Audio Studio", "https://aistudio.google.com")
            else -> Toast.makeText(this, "Menu $label aktif", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInstalledAppPicker() {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            .sortedBy { it.loadLabel(pm).toString().lowercase() }

        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("App Manager (${apps.size} Aplikasi)")
            .setItems(names) { _, which ->
                val pkg = apps[which].activityInfo.packageName
                val intent = pm.getLaunchIntentForPackage(pkg)
                if (intent != null) startActivity(intent)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun openDownloadsFolder() {
        try {
            startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (_: Exception) {
            Toast.makeText(this, "Membuka manajer file lokal", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showProfileDialog() {
        val items = (profiles + "+ Tambah Akun Baru").toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Multi Account (Pilih Sesi)")
            .setItems(items) { _, which ->
                if (which < profiles.size) {
                    currentProfile = profiles[which]
                    workspaceProfileChip.text = "$currentProfile ▾"
                    if (workspaceOverlay.visibility == View.VISIBLE) {
                        openWebWorkspace(currentService, currentUrl)
                    } else {
                        Toast.makeText(this, "Beralih ke $currentProfile", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val input = EditText(this).apply { hint = "Nama akun (misal: Akun 4)" }
                    AlertDialog.Builder(this)
                        .setTitle("Tambah Profil Akun")
                        .setView(input)
                        .setPositiveButton("Tambah") { _, _ ->
                            val newName = input.text.toString().trim()
                            if (newName.isNotEmpty()) {
                                profiles.add(newName)
                                currentProfile = newName
                                Toast.makeText(this, "Profil $newName ditambahkan", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
            .show()
    }

    // --- GENERATOR IKON VEKTOR RESOLUSI TINGGI (PENGGANTI EMOJI & SIMBOL TEKS) ---
    private fun createSharpVectorIcon(type: String, color1: String, color2: String, sizePx: Int): Drawable {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val c1 = Color.parseColor(color1)
        val c2 = Color.parseColor(color2)
        p.shader = LinearGradient(0f, 0f, s, s, c1, c2, Shader.TileMode.CLAMP)

        when (type) {
            "clapper" -> {
                c.drawRoundRect(RectF(s * 0.12f, s * 0.32f, s * 0.88f, s * 0.86f), s * 0.14f, s * 0.14f, p)
                c.drawRoundRect(RectF(s * 0.12f, s * 0.14f, s * 0.88f, s * 0.28f), s * 0.08f, s * 0.08f, p)
                p.shader = null
                p.color = Color.WHITE
                val tri = Path().apply {
                    moveTo(s * 0.42f, s * 0.46f)
                    lineTo(s * 0.66f, s * 0.59f)
                    lineTo(s * 0.42f, s * 0.72f)
                    close()
                }
                c.drawPath(tri, p)
            }
            "home" -> {
                val roof = Path().apply {
                    moveTo(s * 0.5f, s * 0.15f)
                    lineTo(s * 0.86f, s * 0.48f)
                    lineTo(s * 0.76f, s * 0.48f)
                    lineTo(s * 0.76f, s * 0.84f)
                    lineTo(s * 0.58f, s * 0.84f)
                    lineTo(s * 0.58f, s * 0.62f)
                    lineTo(s * 0.42f, s * 0.62f)
                    lineTo(s * 0.42f, s * 0.84f)
                    lineTo(s * 0.24f, s * 0.84f)
                    lineTo(s * 0.24f, s * 0.48f)
                    lineTo(s * 0.14f, s * 0.48f)
                    close()
                }
                c.drawPath(roof, p)
            }
            "chip" -> {
                c.drawRoundRect(RectF(s * 0.24f, s * 0.24f, s * 0.76f, s * 0.76f), s * 0.14f, s * 0.14f, p)
                p.strokeWidth = s * 0.06f
                for (i in listOf(0.36f, 0.5f, 0.64f)) {
                    c.drawLine(s * i, s * 0.1f, s * i, s * 0.24f, p)
                    c.drawLine(s * i, s * 0.76f, s * i, s * 0.9f, p)
                    c.drawLine(s * 0.1f, s * i, s * 0.24f, s * i, p)
                    c.drawLine(s * 0.76f, s * i, s * 0.9f, s * i, p)
                }
                p.shader = null
                p.color = Color.parseColor("#080F24")
                p.textSize = s * 0.26f
                p.typeface = fontBold
                p.textAlign = Paint.Align.CENTER
                c.drawText("AI", s * 0.5f, s * 0.59f, p)
            }
            "play_box" -> {
                c.drawRoundRect(RectF(s * 0.12f, s * 0.2f, s * 0.88f, s * 0.8f), s * 0.18f, s * 0.18f, p)
                p.shader = null
                p.color = Color.WHITE
                val tri = Path().apply {
                    moveTo(s * 0.41f, s * 0.35f)
                    lineTo(s * 0.67f, s * 0.5f)
                    lineTo(s * 0.41f, s * 0.65f)
                    close()
                }
                c.drawPath(tri, p)
            }
            "users" -> {
                c.drawCircle(s * 0.38f, s * 0.36f, s * 0.15f, p)
                c.drawRoundRect(RectF(s * 0.14f, s * 0.56f, s * 0.62f, s * 0.82f), s * 0.14f, s * 0.14f, p)
                c.drawCircle(s * 0.66f, s * 0.4f, s * 0.12f, p)
                c.drawRoundRect(RectF(s * 0.52f, s * 0.58f, s * 0.86f, s * 0.82f), s * 0.12f, s * 0.12f, p)
            }
            "grid" -> {
                val r = s * 0.14f
                c.drawRoundRect(RectF(s * 0.18f, s * 0.18f, s * 0.46f, s * 0.46f), r, r, p)
                c.drawRoundRect(RectF(s * 0.54f, s * 0.18f, s * 0.82f, s * 0.46f), r, r, p)
                c.drawRoundRect(RectF(s * 0.18f, s * 0.54f, s * 0.46f, s * 0.82f), r, r, p)
                c.drawRoundRect(RectF(s * 0.54f, s * 0.54f, s * 0.82f, s * 0.82f), r, r, p)
            }
            "image" -> {
                c.drawRoundRect(RectF(s * 0.14f, s * 0.18f, s * 0.86f, s * 0.82f), s * 0.14f, s * 0.14f, p)
                p.shader = null
                p.color = Color.WHITE
                c.drawCircle(s * 0.34f, s * 0.38f, s * 0.08f, p)
                val mtn = Path().apply {
                    moveTo(s * 0.22f, s * 0.72f)
                    lineTo(s * 0.46f, s * 0.48f)
                    lineTo(s * 0.62f, s * 0.64f)
                    lineTo(s * 0.72f, s * 0.54f)
                    lineTo(s * 0.8f, s * 0.72f)
                    close()
                }
                c.drawPath(mtn, p)
            }
            "music" -> {
                p.strokeWidth = s * 0.09f
                p.style = Paint.Style.STROKE
                c.drawLine(s * 0.42f, s * 0.24f, s * 0.42f, s * 0.72f, p)
                c.drawLine(s * 0.72f, s * 0.18f, s * 0.72f, s * 0.66f, p)
                c.drawLine(s * 0.42f, s * 0.24f, s * 0.72f, s * 0.18f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(s * 0.33f, s * 0.72f, s * 0.12f, p)
                c.drawCircle(s * 0.63f, s * 0.66f, s * 0.12f, p)
            }
            "star", "crown" -> {
                val star = Path().apply {
                    moveTo(s * 0.5f, s * 0.14f)
                    lineTo(s * 0.61f, s * 0.38f)
                    lineTo(s * 0.86f, s * 0.41f)
                    lineTo(s * 0.68f, s * 0.58f)
                    lineTo(s * 0.72f, s * 0.84f)
                    lineTo(s * 0.5f, s * 0.71f)
                    lineTo(s * 0.28f, s * 0.84f)
                    lineTo(s * 0.32f, s * 0.58f)
                    lineTo(s * 0.14f, s * 0.41f)
                    lineTo(s * 0.39f, s * 0.38f)
                    close()
                }
                c.drawPath(star, p)
            }
            "gear" -> {
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.28f, p)
                p.strokeWidth = s * 0.1f
                for (deg in 0 until 360 step 45) {
                    val rad = Math.toRadians(deg.toDouble())
                    c.drawLine(
                        (s * 0.5 + Math.cos(rad) * s * 0.24).toFloat(),
                        (s * 0.5 + Math.sin(rad) * s * 0.24).toFloat(),
                        (s * 0.5 + Math.cos(rad) * s * 0.4).toFloat(),
                        (s * 0.5 + Math.sin(rad) * s * 0.4).toFloat(),
                        p
                    )
                }
                p.shader = null
                p.color = Color.parseColor("#080F24")
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.13f, p)
            }
            "rocket" -> {
                val body = Path().apply {
                    moveTo(s * 0.5f, s * 0.12f)
                    quadTo(s * 0.74f, s * 0.38f, s * 0.66f, s * 0.72f)
                    lineTo(s * 0.34f, s * 0.72f)
                    quadTo(s * 0.26f, s * 0.38f, s * 0.5f, s * 0.12f)
                    close()
                }
                c.drawPath(body, p)
                // Sirip kiri & kanan
                val finL = Path().apply {
                    moveTo(s * 0.34f, s * 0.56f); lineTo(s * 0.18f, s * 0.76f); lineTo(s * 0.34f, s * 0.72f); close()
                }
                val finR = Path().apply {
                    moveTo(s * 0.66f, s * 0.56f); lineTo(s * 0.82f, s * 0.76f); lineTo(s * 0.66f, s * 0.72f); close()
                }
                c.drawPath(finL, p)
                c.drawPath(finR, p)
                p.shader = null
                p.color = Color.parseColor("#0284C7")
                c.drawCircle(s * 0.5f, s * 0.44f, s * 0.09f, p)
            }
            "robot" -> {
                // Kepala & Badan Robot 3D Style
                p.shader = null
                p.color = Color.WHITE
                c.drawRoundRect(RectF(s * 0.22f, s * 0.18f, s * 0.78f, s * 0.56f), s * 0.18f, s * 0.18f, p)
                c.drawRoundRect(RectF(s * 0.28f, s * 0.6f, s * 0.72f, s * 0.9f), s * 0.15f, s * 0.15f, p)
                // Layar Wajah Biru Gelap
                p.color = Color.parseColor("#0F172A")
                c.drawRoundRect(RectF(s * 0.29f, s * 0.25f, s * 0.71f, s * 0.49f), s * 0.12f, s * 0.12f, p)
                // Mata Neon Cyan Bercahaya
                p.color = Color.parseColor("#00E5FF")
                c.drawCircle(s * 0.41f, s * 0.36f, s * 0.055f, p)
                c.drawCircle(s * 0.59f, s * 0.36f, s * 0.055f, p)
                // Inti Dada Biru
                c.drawCircle(s * 0.5f, s * 0.74f, s * 0.07f, p)
            }
            "folder" -> {
                c.drawRoundRect(RectF(s * 0.14f, s * 0.28f, s * 0.86f, s * 0.8f), s * 0.12f, s * 0.12f, p)
                c.drawRoundRect(RectF(s * 0.14f, s * 0.2f, s * 0.48f, s * 0.36f), s * 0.08f, s * 0.08f, p)
            }
            "bell" -> {
                val bell = Path().apply {
                    moveTo(s * 0.5f, s * 0.16f)
                    quadTo(s * 0.76f, s * 0.22f, s * 0.76f, s * 0.62f)
                    lineTo(s * 0.84f, s * 0.72f)
                    lineTo(s * 0.16f, s * 0.72f)
                    lineTo(s * 0.24f, s * 0.62f)
                    quadTo(s * 0.24f, s * 0.22f, s * 0.5f, s * 0.16f)
                    close()
                }
                c.drawPath(bell, p)
                c.drawCircle(s * 0.5f, s * 0.8f, s * 0.08f, p)
            }
            else -> {
                // Fallback kartu gradien bulat dengan simbol kilau AI
                c.drawRoundRect(RectF(s * 0.1f, s * 0.1f, s * 0.9f, s * 0.9f), s * 0.24f, s * 0.24f, p)
                p.shader = null
                p.color = Color.WHITE
                val spark = Path().apply {
                    moveTo(s * 0.5f, s * 0.22f)
                    quadTo(s * 0.52f, s * 0.48f, s * 0.78f, s * 0.5f)
                    quadTo(s * 0.52f, s * 0.52f, s * 0.5f, s * 0.78f)
                    quadTo(s * 0.48f, s * 0.52f, s * 0.22f, s * 0.5f)
                    quadTo(s * 0.48f, s * 0.48f, s * 0.5f, s * 0.22f)
                    close()
                }
                c.drawPath(spark, p)
            }
        }
        return BitmapDrawable(resources, bmp)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(initialUrl: String?): WebView {
        return WebView(this).apply {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                WebViewCompat.setProfile(this, currentProfile.replace(" ", "_"))
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = WebSettings.getDefaultUserAgent(this@MainActivity)
                    .replace("; wv", "")
                    .replace("Version/4.0 ", "")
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
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    return try {
                        fileChooserLauncher.launch(Intent.createChooser(intent, "Pilih File"))
                        true
                    } catch (_: Exception) {
                        filePathCallback = null
                        false
                    }
                }
                override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
                    val popup = createConfiguredWebView(null)
                    popup.webChromeClient = object : WebChromeClient() {
                        override fun onCloseWindow(window: WebView?) { webContainer.removeView(popup) }
                    }
                    webContainer.addView(popup, FrameLayout.LayoutParams(-1, -1))
                    (resultMsg?.obj as? WebView.WebViewTransport)?.webView = popup
                    resultMsg?.sendToTarget()
                    return true
                }
            }
            if (!initialUrl.isNullOrBlank()) loadUrl(initialUrl)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

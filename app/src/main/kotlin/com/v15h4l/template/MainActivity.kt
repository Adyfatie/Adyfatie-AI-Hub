package com.v15h4l.template

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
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
import android.widget.GridLayout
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

class MainActivity : AppCompatActivity() {

    data class AppItem(
        val name: String,
        val subtitle: String,
        val emojiIcon: String,
        val accentColor: String,
        val packageName: String,
        val fallbackUrl: String,
        val preferNativeApp: Boolean = true
    )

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
                data?.clipData != null -> {
                    val count = data.clipData!!.itemCount
                    Array(count) { idx -> data.clipData!!.getItemAt(idx).uri }
                }
                data?.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else null
        callback.onReceiveValue(results)
    }

    // Daftar 9 Item Grid AI Center (Sesuai Mockup)
    private val aiCenterApps = listOf(
        AppItem("Gemini", "Google AI", "✨", "#38BDF8", "com.google.android.apps.bard", "https://gemini.google.com", true),
        AppItem("ChatGPT", "OpenAI", "🟢", "#10B981", "com.openai.chatgpt", "https://chatgpt.com", true),
        AppItem("Claude", "Anthropic", "✴️", "#F97316", "com.anthropic.claude", "https://claude.ai", true),
        AppItem("Google Flow", "AI Video", "🎬", "#0EA5E9", "", "https://labs.google/fx/tools/flow", false),
        AppItem("Muse AI", "Gambar AI", "🎨", "#A855F7", "", "https://muse.ai", false),
        AppItem("Dola AI", "AI Kreatif", "🔮", "#8B5CF6", "", "https://www.cici.com", false),
        AppItem("Migo AI", "Asisten AI", "🤖", "#3B82F6", "", "https://www.meta.ai", false),
        AppItem("Dreamina", "AI Creator", "🎞️", "#06B6D4", "com.lemon.dreamina", "https://dreamina.capcut.com", true),
        AppItem("Lainnya", "AI Lainnya", "💠", "#94A3B8", "", "https://gemini.google.com/canvas", false)
    )

    // Daftar Video & Sosial Media (Sesuai Mockup)
    private val sosmedApps = listOf(
        AppItem("TikTok", "Video", "🎵", "#EC4899", "com.ss.android.ugc.trill", "https://www.tiktok.com", true),
        AppItem("Instagram", "Reels", "📸", "#F43F5E", "com.instagram.android", "https://www.instagram.com", true),
        AppItem("Facebook", "Sosmed", "📘", "#2563EB", "com.facebook.katana", "https://www.facebook.com", true),
        AppItem("YouTube", "Shorts", "▶️", "#EF4444", "com.google.android.youtube", "https://www.youtube.com", true),
        AppItem("App HP", "Semua App", "📱", "#38BDF8", "OPEN_APP_MANAGER", "", true)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val neededPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.CAMERA)
        }
        permissionLauncher.launch(neededPermissions)

        // Tombol Back HP: Tutup workspace dulu jika sedang terbuka
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (workspaceOverlay.visibility == View.VISIBLE) {
                    val wv = webViews["$currentService|$currentProfile"]
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        closeWorkspace()
                    }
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

        // 1. TOP HEADER (ADYFATIE AI SUPER APP + PREMIUM + AVATAR)
        mainShell.addView(buildTopHeader())

        // 2. BODY (LEFT NAVIGATION RAIL + MAIN DASHBOARD)
        val middleBody = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        middleBody.addView(buildLeftSidebar())
        middleBody.addView(buildMainDashboard())
        mainShell.addView(middleBody)

        // 3. BOTTOM NAVIGATION BAR + TOMBOL ROKET TENGAH
        val bottomStack = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(72))
        }
        bottomStack.addView(buildBottomBar())
        bottomStack.addView(buildRocketCenterButton())
        mainShell.addView(bottomStack)

        // 4. WORKSPACE OVERLAY (Untuk membuka tool AI berbasis web & Multi-Akun)
        workspaceOverlay = buildWorkspaceOverlay().apply {
            visibility = View.GONE
        }

        rootFrame.addView(mainShell)
        rootFrame.addView(workspaceOverlay)
        setContentView(rootFrame)
    }

    private fun buildTopHeader(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#091024"))
            setPadding(dp(14), dp(10), dp(14), dp(10))

            // Logo Clapperboard Neon
            val logoBox = TextView(this@MainActivity).apply {
                text = "🎬"
                textSize = 20f
                gravity = Gravity.CENTER
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#7C3AED"))
                ).apply { cornerRadius = dp(10).toFloat() }
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                    rightMargin = dp(10)
                }
            }

            // Judul ADYFATIE AI SUPER APP
            val titleCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            val tvBrand = TextView(this@MainActivity).apply {
                text = "ADYFATIE"
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                letterSpacing = 0.05f
                setTextColor(Color.WHITE)
            }
            val tvSub = TextView(this@MainActivity).apply {
                text = "AI SUPER APP"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#00D2FF"))
            }
            titleCol.addView(tvBrand)
            titleCol.addView(tvSub)

            // Pill PREMIUM
            val premiumPill = TextView(this@MainActivity).apply {
                text = "👑 PREMIUM"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FACC15"))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#241C08"))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.parseColor("#D4AF37"))
                }
                setPadding(dp(12), dp(6), dp(12), dp(6))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(10) }
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "Status: ADYFATIE STUDIO PRO AKTIF", Toast.LENGTH_SHORT).show()
                }
            }

            // Avatar Profil Bulat + Titik Online
            val avatarBox = TextView(this@MainActivity).apply {
                text = "👨‍💻"
                textSize = 17f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1E293B"))
                    shape = GradientDrawable.OVAL
                    setStroke(dp(2), Color.parseColor("#00E676"))
                }
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
                setOnClickListener { showProfileDialog() }
            }

            addView(logoBox)
            addView(titleCol)
            addView(premiumPill)
            addView(avatarBox)
        }
    }

    private fun buildLeftSidebar(): ScrollView {
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundColor(Color.parseColor("#091126"))
            layoutParams = LinearLayout.LayoutParams(dp(82), -1)
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(6), dp(6), dp(16))
        }

        val menus = listOf(
            "Beranda" to "🏠",
            "AI Center" to "🧠",
            "Video & Sosmed" to "▶️",
            "Multi Account" to "👥",
            "App Manager" to "🎛️",
            "Image Studio" to "🖼️",
            "Video Studio" to "🎬",
            "Audio Studio" to "🎵",
            "Tools Lengkap" to "⭐",
            "Pengaturan" to "⚙️"
        )

        menus.forEach { (label, icon) ->
            val itemBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(6)
                }
                setOnClickListener {
                    activeSidebarMenu = label
                    updateSidebarHighlight()
                    handleSidebarAction(label)
                }
            }

            val tvIcon = TextView(this).apply {
                text = icon
                textSize = 16f
                gravity = Gravity.CENTER
            }
            val tvLabel = TextView(this).apply {
                text = label
                textSize = 9.5f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, dp(2), 0, 0)
            }
            itemBox.addView(tvIcon)
            itemBox.addView(tvLabel)
            sidebarViews[label] = itemBox
            col.addView(itemBox)
        }

        // Kartu Upgrade Premium di Bawah Sidebar
        val upgradeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#181611"))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor("#D4AF37"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            addView(TextView(this@MainActivity).apply {
                text = "👑\nUpgrade\nPremium"
                textSize = 9.5f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FACC15"))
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
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.parseColor("#7DD3FC"))
                }
            } else {
                null
            }
            val textView = box.getChildAt(1) as TextView
            textView.setTextColor(if (isActive) Color.WHITE else Color.parseColor("#CBD5E1"))
            textView.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun buildMainDashboard(): ScrollView {
        dashboardScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(24))
        }

        // HERO BANNER
        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#1D4ED8"), Color.parseColor("#4338CA"), Color.parseColor("#7E22CE"))
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }

            addView(TextView(this@MainActivity).apply {
                text = "🤖 Selamat Datang di\nADYFATIE AI SUPER APP"
                textSize = 14.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = "Satu Aplikasi, Banyak Kemungkinan..."
                textSize = 10.5f
                setTextColor(Color.parseColor("#E0F2FE"))
                setPadding(0, dp(4), 0, dp(10))
            })
            addView(TextView(this@MainActivity).apply {
                text = "Mulai Sekarang  ›"
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0284C7"))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.parseColor("#7DD3FC"))
                }
                setPadding(dp(14), dp(6), dp(14), dp(6))
                layoutParams = LinearLayout.LayoutParams(-2, -2)
                setOnClickListener {
                    openWebWorkspace("Google Flow", "https://labs.google/fx/tools/flow")
                }
            })
        }
        content.addView(heroCard)

        // SECTION 1: AI CENTER (GRID 3x3)
        content.addView(buildSectionContainer("✨ AI Center", "Lihat Semua ›") {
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

        // SECTION 2: VIDEO & SOSIAL MEDIA
        content.addView(buildSectionContainer("▶️ Video & Sosial Media", "Lihat Semua ›") {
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
        content.addView(buildSectionContainer("👥 Multi Account", "Kelola ›") {
            showProfileDialog()
        }.apply {
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val descCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = "Kelola Banyak Akun Dalam Satu Aplikasi"
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Aktif saat ini: $currentProfile (Isolasi Sesi)"
                    textSize = 9.5f
                    setTextColor(Color.parseColor("#94A3B8"))
                })
            }
            val btnManage = TextView(this@MainActivity).apply {
                text = "Kelola Akun ›"
                textSize = 10.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0284C7"))
                    cornerRadius = dp(16).toFloat()
                }
                setPadding(dp(12), dp(7), dp(12), dp(7))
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
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#131E3A"), Color.parseColor("#0B1328"))
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#254A8A"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }

            val header = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, dp(8))
                addView(TextView(this@MainActivity).apply {
                    text = title
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                addView(TextView(this@MainActivity).apply {
                    text = actionText
                    textSize = 10.5f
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
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1D2E54"), Color.parseColor("#101A33"))
            ).apply {
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor("#3B69B8"))
            }

            addView(TextView(this@MainActivity).apply {
                text = app.emojiIcon
                textSize = 22f
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = app.name
                textSize = 10.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(4), 0, 0)
            })
            addView(TextView(this@MainActivity).apply {
                text = "${app.subtitle} ›"
                textSize = 8.5f
                maxLines = 1
                setTextColor(Color.parseColor("#93C5FD"))
            })

            setOnClickListener { launchAppOrWorkspace(app) }
        }
    }

    private fun createSosmedMiniCard(app: AppItem): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#142140"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#2B4C8C"))
            }
            addView(TextView(this@MainActivity).apply {
                text = app.emojiIcon
                textSize = 18f
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = app.name
                textSize = 9f
                maxLines = 1
                setTextColor(Color.WHITE)
                setPadding(0, dp(4), 0, 0)
            })
            setOnClickListener {
                if (app.packageName == "OPEN_APP_MANAGER") {
                    openInstalledAppPicker()
                } else {
                    launchAppOrWorkspace(app)
                }
            }
        }
    }

    private fun buildBottomBar(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0A1229"))
            layoutParams = FrameLayout.LayoutParams(-1, dp(56), Gravity.BOTTOM)

            val tabs = listOf(
                "Home" to "🏠",
                "File" to "📁",
                "SPACE" to "",
                "Notifikasi" to "🔔",
                "Menu" to "🎛️"
            )

            tabs.forEach { (label, icon) ->
                if (label == "SPACE") {
                    addView(View(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(68), -1)
                    })
                } else {
                    val tab = TextView(this@MainActivity).apply {
                        text = "$icon\n$label"
                        textSize = 10f
                        gravity = Gravity.CENTER
                        setTextColor(if (label == "Home") Color.parseColor("#38BDF8") else Color.parseColor("#94A3B8"))
                        layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                        setOnClickListener {
                            when (label) {
                                "Home" -> closeWorkspace()
                                "File" -> openDownloadsFolder()
                                "Notifikasi" -> Toast.makeText(this@MainActivity, "Tidak ada notifikasi baru", Toast.LENGTH_SHORT).show()
                                "Menu" -> openInstalledAppPicker()
                            }
                        }
                    }
                    addView(tab)
                }
            }
        }
    }

    private fun buildRocketCenterButton(): TextView {
        return TextView(this).apply {
            text = "🚀"
            textSize = 22f
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0284C7"), Color.parseColor("#1D4ED8"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#38BDF8"))
            }
            elevation = dp(8).toFloat()
            layoutParams = FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(12)
            }
            setOnClickListener {
                openWebWorkspace("Adyfatie Studio", "https://gemini.google.com/canvas")
            }
        }
    }

    private fun buildWorkspaceOverlay(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060B19"))
            layoutParams = FrameLayout.LayoutParams(-1, -1)

            val bar = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#0B142E"))
                setPadding(dp(12), dp(8), dp(12), dp(8))

                val btnBack = TextView(this@MainActivity).apply {
                    text = "⬅️ Home"
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#1E3A8A"))
                        cornerRadius = dp(14).toFloat()
                    }
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    setOnClickListener { closeWorkspace() }
                }

                workspaceTitle = TextView(this@MainActivity).apply {
                    text = currentService
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    setPadding(dp(10), 0, dp(6), 0)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                }

                workspaceProfileChip = TextView(this@MainActivity).apply {
                    text = "$currentProfile ▾"
                    textSize = 10.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.BLACK)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#FACC15"))
                        cornerRadius = dp(14).toFloat()
                    }
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    setOnClickListener { showProfileDialog() }
                }

                val btnReload = TextView(this@MainActivity).apply {
                    text = " 🔄"
                    textSize = 15f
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

    // --- LOGIKA PELUNCUR APLIKASI ASLI & WORKSPACE MULTI-AKUN ---

    private fun launchAppOrWorkspace(app: AppItem) {
        if (app.preferNativeApp && app.packageName.isNotBlank()) {
            val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                return
            }
        }
        // Jika APK asli belum terinstal di HP atau memang tool berbasis web (seperti Google Flow)
        if (app.fallbackUrl.isNotBlank()) {
            openWebWorkspace(app.name, app.fallbackUrl)
        } else {
            Toast.makeText(this, "Aplikasi ${app.name} belum terpasang di HP", Toast.LENGTH_SHORT).show()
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
            "Image Studio" -> openWebWorkspace("Image Studio (Dreamina)", "https://dreamina.capcut.com")
            "Video Studio" -> openWebWorkspace("Video Studio (Google Flow)", "https://labs.google/fx/tools/flow")
            "Audio Studio" -> openWebWorkspace("Audio Studio", "https://aistudio.google.com")
            else -> Toast.makeText(this, "Menu $label siap digunakan", Toast.LENGTH_SHORT).show()
        }
    }

    // Menampilkan semua aplikasi Android asli yang terinstal di HP user (App Manager)
    private fun openInstalledAppPicker() {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            .sortedBy { it.loadLabel(pm).toString().lowercase() }

        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("📱 App Manager (${apps.size} Aplikasi Terinstal)")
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
            .setTitle("👥 Multi Account (Pilih Sesi)")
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

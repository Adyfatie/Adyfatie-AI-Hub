package com.v15h4l.template

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Environment
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

class StudioOverlay(
    private val context: Context,
    private val fontBold: Typeface,
    private val fontRegular: Typeface,
    private val getTts: () -> Pair<TextToSpeech?, Boolean>,
    private val onClose: () -> Unit,
    private val onOpenAppByName: (String) -> Unit
) {

    val rootView: LinearLayout
    private val headerTitle: TextView
    private val bodyContainer: LinearLayout

    init {
        rootView = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060B19"))
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0A1229"))
            setPadding(dp(12), dp(10), dp(12), dp(10))

            val btnClose = TextView(context).apply {
                text = "‹ Beranda"
                textSize = 11f
                typeface = fontBold
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1E3A8A"))
                    cornerRadius = dp(12).toFloat()
                }
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setOnClickListener { onClose() }
            }

            headerTitle = TextView(context).apply {
                text = "ADYFATIE STUDIO"
                textSize = 14f
                typeface = fontBold
                setTextColor(Color.WHITE)
                setPadding(dp(12), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }

            addView(btnClose)
            addView(headerTitle)
        }

        val tabRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setBackgroundColor(Color.parseColor("#080F24"))
        }

        listOf("Video Studio", "Image Studio", "Audio Studio").forEach { tabName ->
            tabRow.addView(TextView(context).apply {
                text = tabName
                textSize = 10f
                typeface = fontBold
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#172554"))
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), Color.parseColor("#38BDF8"))
                }
                setPadding(dp(6), dp(7), dp(6), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
                setOnClickListener { show(tabName) }
            })
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(24))
        }
        scroll.addView(bodyContainer)

        rootView.addView(topBar)
        rootView.addView(tabRow)
        rootView.addView(scroll)
    }

    fun show(studioType: String) {
        headerTitle.text = "🎬 $studioType (Offline Engine)"
        bodyContainer.removeAllViews()

        when (studioType) {
            "Video Studio" -> renderVideoStudio()
            "Image Studio" -> renderImageStudio()
            "Audio Studio" -> renderAudioStudio()
        }
    }

    private fun renderVideoStudio() {
        bodyContainer.addView(createLabel("Sutradara Film Pendek 9:16 (Character Lock)"))

        val characters = arrayOf(
            "Mas Boy (Pria Indonesia 28th, hoodie hitam polos tanpa tali, jeans gelap)",
            "Bu Siti (Ibu ramah 52th, daster batik rapi & kerudung cokelat muda)",
            "Pak Darmo (Bapak 58th, kemeja flanel kotak-kotak, kopiah hitam)",
            "Naya (Gadis muda 23th, jaket denim & tas selempang)",
            "Joko (Pemuda 26th, kaos oblong abu-abu & topi rimba)"
        )
        val spinnerChar = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, characters)
            setBackgroundColor(Color.parseColor("#1E293B"))
        }

        val etScene = createEditText("Nomor Scene (Contoh: Scene 1 - Pembuka)")
        val etLoc = createEditText("Lokasi & Suasana (Contoh: Warung kopi pinggir jalan pagi berkabut)")
        val etAct = createEditText("Aksi & Kamera (Contoh: Medium shot, Mas Boy menoleh kaget ke pintu)")
        val etDlg = createEditText("Dialog Bahasa Indonesia (Contoh: 'Lho, kok sudah sepi begini?')")

        val tvOutput = createOutputBox("Hasil Master Prompt 9:16 akan muncul di sini...")

        val btnBuild = createButton("⚡ Rakit Master Prompt 9:16") {
            val charLock = spinnerChar.selectedItem.toString()
            val sc = etScene.text.toString().ifBlank { "Scene 1" }
            val loc = etLoc.text.toString().ifBlank { "Suasana sinematik realistis Indonesia" }
            val act = etAct.text.toString().ifBlank { "Medium close-up, ekspresi natural, kamera halus" }
            val dlg = etDlg.text.toString().ifBlank { "(Tanpa dialog)" }

            val prompt = """
                [ASPECT RATIO: 9:16 VERTICAL | 8K PHOTOREALISTIC CINEMA]
                [$sc]
                CHARACTER LOCK: $charLock, wajah dan pakaian 100% konsisten.
                SETTING & LIGHTING: $loc, pencahayaan alami sinematik.
                ACTION & CAMERA: $act.
                DIALOGUE (INDONESIAN): "$dlg"
                AUDIO & MOOD: Suara lingkungan realistis Indonesia, tanpa teks watermark.
            """.trimIndent()

            tvOutput.text = prompt
            copyToClipboard("Master Prompt", prompt)
            Toast.makeText(context, "Master Prompt disalin ke Clipboard!", Toast.LENGTH_SHORT).show()
        }

        val btnToFlow = createButton("🚀 Salin & Buka Google Flow") {
            copyToClipboard("Master Prompt", tvOutput.text.toString())
            onOpenAppByName("Google Flow")
        }

        bodyContainer.addView(spinnerChar)
        bodyContainer.addView(etScene)
        bodyContainer.addView(etLoc)
        bodyContainer.addView(etAct)
        bodyContainer.addView(etDlg)
        bodyContainer.addView(btnBuild)
        bodyContainer.addView(tvOutput)
        bodyContainer.addView(btnToFlow)
    }

    private fun renderImageStudio() {
        bodyContainer.addView(createLabel("Storyboard 4-Panel Generator (9:16)"))

        val etConcept = createEditText("Ide Cerita Utama (Contoh: Penjual bakso menemukan tas misterius)")
        val etP1 = createEditText("Panel 1 (Hook): Close-up wajah terkejut melihat tas di kursi")
        val etP2 = createEditText("Panel 2 (Aksi): Tangan membuka resleting tas perlahan")
        val etP3 = createEditText("Panel 3 (Konflik): Cahaya emas keluar dari dalam tas")
        val etP4 = createEditText("Panel 4 (Ending): Menoleh waspada ke sekitar jalanan sepi")

        val tvResult = createOutputBox("Prompt 4-Panel Storyboard siap pakai akan muncul di sini...")

        val btnGrid = createButton("🎨 Buat Prompt 4-Panel Grid") {
            val prompt4Panel = """
                Create a 2x2 4-panel cinematic storyboard grid in 9:16 vertical framing, ultra-realistic photography, consistent character face and clothing across all 4 panels. Story: ${etConcept.text}.
                - Panel 1 (Top-Left): ${etP1.text}
                - Panel 2 (Top-Right): ${etP2.text}
                - Panel 3 (Bottom-Left): ${etP3.text}
                - Panel 4 (Bottom-Right): ${etP4.text}
                No speech bubbles, no text overlays, sharp focus, natural film grain.
            """.trimIndent()
            tvResult.text = prompt4Panel
            copyToClipboard("Storyboard Prompt", prompt4Panel)
            Toast.makeText(context, "Prompt 4-Panel disalin!", Toast.LENGTH_SHORT).show()
        }

        val btnDreamina = createButton("🖼️ Salin & Buka Dreamina") {
            copyToClipboard("Storyboard Prompt", tvResult.text.toString())
            onOpenAppByName("Dreamina")
        }

        bodyContainer.addView(etConcept)
        bodyContainer.addView(etP1)
        bodyContainer.addView(etP2)
        bodyContainer.addView(etP3)
        bodyContainer.addView(etP4)
        bodyContainer.addView(btnGrid)
        bodyContainer.addView(tvResult)
        bodyContainer.addView(btnDreamina)
    }

    private fun renderAudioStudio() {
        bodyContainer.addView(createLabel("Voiceover & Dubbing Offline (Bahasa Indonesia)"))

        val etScript = createEditText("Ketik naskah suara / narasi 3 detik di sini...")
        var pitchVal = 1.0f

        val tvPitch = TextView(context).apply {
            text = "Nada Suara (Pitch): Normal (1.00) — Geser kiri untuk Pria Berat"
            textSize = 10.5f
            setTextColor(Color.parseColor("#93C5FD"))
            setPadding(0, dp(8), 0, dp(4))
        }

        val seekPitch = SeekBar(context).apply {
            max = 150
            progress = 50
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    pitchVal = 0.5f + (p / 100f)
                    tvPitch.text = "Nada Suara (Pitch): ${String.format(Locale.US, "%.2f", pitchVal)}"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val btnSpeak = createButton("🔊 Putar Suara Sekarang") {
            val txt = etScript.text.toString().trim()
            if (txt.isEmpty()) {
                Toast.makeText(context, "Tulis teks naskah dulu", Toast.LENGTH_SHORT).show()
                return@createButton
            }
            val (engine, ready) = getTts()
            if (ready && engine != null) {
                engine.setPitch(pitchVal)
                engine.setSpeechRate(1.0f)
                engine.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "adyfatie_tts")
            } else {
                Toast.makeText(context, "Mesin suara sedang disiapkan...", Toast.LENGTH_SHORT).show()
            }
        }

        val btnSave = createButton("💾 Simpan Audio ke Folder Download (.wav)") {
            val txt = etScript.text.toString().trim()
            if (txt.isEmpty()) return@createButton
            val (engine, _) = getTts()
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(dir, "Adyfatie_VO_${System.currentTimeMillis()}.wav")
            engine?.setPitch(pitchVal)
            engine?.synthesizeToFile(txt, null, file, "save_vo")
            Toast.makeText(context, "Audio disimpan: ${file.name}", Toast.LENGTH_LONG).show()
        }

        bodyContainer.addView(etScript)
        bodyContainer.addView(tvPitch)
        bodyContainer.addView(seekPitch)
        bodyContainer.addView(btnSpeak)
        bodyContainer.addView(btnSave)
    }

    private fun createLabel(text: String): TextView = TextView(context).apply {
        this.text = text
        textSize = 13f
        typeface = fontBold
        setTextColor(Color.parseColor("#38BDF8"))
        setPadding(0, 0, 0, dp(8))
    }

    private fun createEditText(hintText: String): EditText = EditText(context).apply {
        hint = hintText
        textSize = 11.5f
        typeface = fontRegular
        setTextColor(Color.WHITE)
        setHintTextColor(Color.parseColor("#64748B"))
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#111B33"))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), Color.parseColor("#254A8A"))
        }
        setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    private fun createOutputBox(initialText: String): TextView = TextView(context).apply {
        text = initialText
        textSize = 11f
        typeface = fontRegular
        setTextColor(Color.parseColor("#E2E8F0"))
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#0F172A"))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), Color.parseColor("#334155"))
        }
        setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
    }

    private fun createButton(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        textSize = 11.5f
        typeface = fontBold
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#0284C7"), Color.parseColor("#2563EB"))
        ).apply {
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.parseColor("#7DD3FC"))
        }
        setPadding(dp(14), dp(11), dp(14), dp(11))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    private fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()
}

package com.banana.booster

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.banana.booster.core.CrashGuard
import com.banana.booster.core.Prefs
import com.banana.booster.core.Root
import com.banana.booster.ui.BananaLogoView
import com.banana.booster.ui.ChevronView
import com.banana.booster.ui.ModeIconView
import com.banana.booster.ui.PhonePreviewView

class MainActivity : Activity() {

    private val bgColor = 0xFFFBF6E8.toInt()
    private val textColor = 0xFF3A2B16.toInt()
    private val subColor = 0xFF7A6A4C.toInt()
    private val cardColor = 0xFFFFFFFF.toInt()
    private val chipColor = 0xFFF3ECD6.toInt()
    private val pillColor = 0xFFFFF1BF.toInt()
    private val pillAltColor = 0xFFFFF5D6.toInt()
    private val greenColor = 0xFF3E9B4F.toInt()
    private val greenDotColor = 0xFF4FB864.toInt()
    private val orangeColor = 0xFFD9822B.toInt()
    private val borderColor = 0xFFE3D9BC.toInt()
    private val cardBorderColor = 0xFFECE4CC.toInt()

    private val swatches = listOf(
        "Pisang" to 0xFFF4C832.toInt(),
        "Daun" to 0xFF7DBE6A.toInt(),
        "Jeruk" to 0xFFF2A33A.toInt(),
        "Stroberi" to 0xFFEC7C9B.toInt(),
        "Blueberry" to 0xFF7C93F0.toInt()
    )

    private lateinit var scrollView: ScrollView
    private lateinit var rootLayout: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var showingSidebarPage = false
    private var hasRoot = false
    private var insetTop = 0
    private var insetBottom = 0

    private val ticker = object : Runnable {
        override fun run() {
            val rem = ((Prefs.getCoolingUntil(this@MainActivity) - System.currentTimeMillis()) / 1000L).toInt()
            if (rem > 0) {
                render()
            } else if (Prefs.getCoolingUntil(this@MainActivity) > 0L) {
                Prefs.setCoolingUntil(this@MainActivity, 0L)
                Root.bbctl("cool off")
                render()
            }
            handler.postDelayed(this, 1000L)
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashGuard.install(this)

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
        }
        applyContentPadding()

        scrollView = ScrollView(this).apply {
            setBackgroundColor(bgColor)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            addView(
                rootLayout,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        scrollView.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sb = insets.getInsets(WindowInsets.Type.systemBars())
                insetTop = sb.top
                insetBottom = sb.bottom
            } else {
                insetTop = insets.systemWindowInsetTop
                insetBottom = insets.systemWindowInsetBottom
            }
            applyContentPadding()
            v.onApplyWindowInsets(insets)
        }

        setContentView(scrollView)

        try {
            window.statusBarColor = bgColor
            window.navigationBarColor = bgColor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.setSystemBarsAppearance(
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                )
            } else {
                window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        } catch (_: Throwable) {
        }

        Root.checkRootAsync { ok ->
            hasRoot = ok
            handler.post {
                if (!isFinishing && !isDestroyed) render()
            }
        }
        render()
    }

    private fun applyContentPadding() {
        rootLayout.setPadding(
            dp(16),
            insetTop + dp(12),
            dp(16),
            insetBottom + dp(20)
        )
    }

    override fun onResume() {
        super.onResume()
        Root.checkRootAsync { ok ->
            hasRoot = ok
            handler.post {
                if (!isFinishing && !isDestroyed) render()
            }
        }
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        render()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }
    }

    private fun cardBg(bg: Int = cardColor, radiusDp: Int = 20, strokeColor: Int = cardBorderColor, strokeDp: Int = 1): GradientDrawable {
        return rounded(bg, radiusDp, strokeColor, strokeDp)
    }

    private fun notifyPrefsChanged() {
        sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
    }

    private fun toggleService() {
        val currentlyOn = Prefs.isServiceEnabled(this)
        if (!currentlyOn) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Beri izin tampil di atas aplikasi lain dulu", Toast.LENGTH_SHORT).show()
                try {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (_: Throwable) {
                    try {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                    } catch (_: Throwable) {
                    }
                }
                return
            }
            Prefs.setServiceEnabled(this, true)
            val svc = Intent(this, OverlayService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(svc)
                } else {
                    startService(svc)
                }
            } catch (t: Throwable) {
                Prefs.setServiceEnabled(this, false)
                Toast.makeText(
                    this,
                    "Gagal menyalakan sidebar: ${t.javaClass.simpleName}",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Prefs.setServiceEnabled(this, false)
            try {
                stopService(Intent(this, OverlayService::class.java))
            } catch (_: Throwable) {
            }
        }
        render()
    }

    private fun toggleCooling() {
        val now = System.currentTimeMillis()
        if (Prefs.getCoolingUntil(this) > now) {
            Prefs.setCoolingUntil(this, 0L)
            Root.bbctl("cool off")
            Toast.makeText(this, "Mode pendinginan dimatikan", Toast.LENGTH_SHORT).show()
        } else {
            Prefs.setCoolingUntil(this, now + 120_000L)
            Root.bbctl("cool on")
            Toast.makeText(this, "Pendinginan aktif 2 menit", Toast.LENGTH_SHORT).show()
        }
        notifyPrefsChanged()
        render()
    }

    private fun selectMode(mode: String) {
        Prefs.setMode(this, mode)
        Root.bbctl("profile $mode")
        notifyPrefsChanged()
        render()
    }

    private data class PickerEntry(
        val id: String,
        val label: String,
        val sub: String,
        val icon: Drawable?,
        val builtInIcon: String?
    )

    private fun loadInstalledLauncherApps(): List<PickerEntry> {
        return try {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .map { ri ->
                    val pkg = ri.activityInfo.packageName
                    val label = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { pkg }
                    val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
                    PickerEntry(pkg, label, pkg, icon, null)
                }
                .sortedBy { it.label.lowercase() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun openGamesDialog() {
        showAppPickerDialog(
            title = "Daftar Game",
            entries = loadInstalledLauncherApps(),
            initialSelected = Prefs.getGames(this).toList(),
            multiNote = "Game yang dipilih akan memicu mode turbo & sidebar otomatis"
        ) { chosen ->
            Prefs.setGames(this, chosen.toSet())
            notifyPrefsChanged()
            render()
        }
    }

    private fun openFloatAppsDialog() {
        showAppPickerDialog(
            title = "App Mengambang",
            entries = loadInstalledLauncherApps(),
            initialSelected = Prefs.getFloatApps(this),
            multiNote = "App yang dipilih dibuka memakai floating window bawaan ROM AOSP"
        ) { chosen ->
            Prefs.setFloatApps(this, chosen)
            notifyPrefsChanged()
            render()
        }
    }

    private fun showAppPickerDialog(
        title: String,
        entries: List<PickerEntry>,
        initialSelected: List<String>,
        multiNote: String,
        onSave: (List<String>) -> Unit
    ) {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val acc = Prefs.getAccent(this)
        val selected = initialSelected.toMutableList()
        var query = ""

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(bgColor, 24, borderColor, 1)
            setPadding(dp(16), dp(16), dp(16), dp(14))
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(4))
        }
        val titleTv = TextView(this).apply {
            text = "$title (${selected.size})"
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        }
        titleRow.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(titleRow)

        box.addView(TextView(this).apply {
            text = multiNote
            textSize = 11.5f
            setTextColor(subColor)
            setPadding(0, 0, 0, dp(10))
        })

        val searchInput = EditText(this).apply {
            hint = "Cari aplikasi..."
            textSize = 13f
            setTextColor(textColor)
            setHintTextColor(subColor)
            isSingleLine = true
            background = cardBg(cardColor, 12, cardBorderColor, 1)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        box.addView(searchInput, lpMatchWrap(bottom = 10))

        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(listCol)
        }

        fun rebuildList() {
            listCol.removeAllViews()
            titleTv.text = "$title (${selected.size})"
            val filtered = if (query.isBlank()) entries else {
                val q = query.trim().lowercase()
                entries.filter { it.label.lowercase().contains(q) || it.sub.lowercase().contains(q) }
            }
            filtered.forEach { entry ->
                val on = selected.contains(entry.id)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = cardBg(
                        bg = if (on) pillAltColor else cardColor,
                        radiusDp = 14,
                        strokeColor = if (on) acc else cardBorderColor,
                        strokeDp = if (on) 2 else 1
                    )
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    setOnClickListener {
                        if (selected.contains(entry.id)) selected.remove(entry.id)
                        else selected.add(entry.id)
                        rebuildList()
                    }
                }

                if (entry.icon != null) {
                    row.addView(ImageView(this).apply {
                        setImageDrawable(entry.icon)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(10) })
                } else {
                    val badge = FrameLayout(this).apply {
                        background = rounded(if (on) acc else chipColor, 9)
                        addView(
                            ModeIconView(this@MainActivity, entry.builtInIcon ?: "apps", textColor),
                            FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER)
                        )
                    }
                    row.addView(badge, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(10) })
                }

                val textCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(context).apply {
                        text = entry.label
                        textSize = 13f
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(textColor)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    addView(TextView(context).apply {
                        text = entry.sub
                        textSize = 10.5f
                        setTextColor(subColor)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                }
                row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                val checkBox = FrameLayout(this).apply {
                    background = rounded(if (on) acc else chipColor, 7)
                    if (on) {
                        addView(
                            ChevronView(this@MainActivity, "check", textColor),
                            FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER)
                        )
                    }
                }
                row.addView(checkBox, LinearLayout.LayoutParams(dp(22), dp(22)).apply { leftMargin = dp(8) })

                listCol.addView(row, lpMatchWrap(bottom = 6))
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString() ?: ""
                rebuildList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        rebuildList()
        val maxListH = (resources.displayMetrics.heightPixels * 0.48f).toInt()
        box.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxListH))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(12), 0, 0)
        }
        actions.addView(TextView(this).apply {
            text = "Batal"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(subColor)
            background = rounded(chipColor, 12)
            setPadding(dp(16), dp(9), dp(16), dp(9))
            setOnClickListener { dlg.dismiss() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = dp(8)
        })
        actions.addView(TextView(this).apply {
            text = "Simpan"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            background = rounded(acc, 12)
            setPadding(dp(18), dp(9), dp(18), dp(9))
            setOnClickListener {
                onSave(selected)
                dlg.dismiss()
            }
        })
        box.addView(actions)

        dlg.setContentView(box)
        val w = (resources.displayMetrics.widthPixels * 0.90f).toInt().coerceAtMost(dp(360))
        dlg.window?.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun render() {
        rootLayout.removeAllViews()
        val acc = Prefs.getAccent(this)
        val svcOn = Prefs.isServiceEnabled(this)

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        if (showingSidebarPage) {
            val backBtn = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = cardBg(cardColor, 12, cardBorderColor, 1)
                elevation = dp(1).toFloat()
                setPadding(dp(8), dp(7), dp(12), dp(7))
                setOnClickListener {
                    showingSidebarPage = false
                    render()
                }
                addView(ChevronView(context, "left", textColor), LinearLayout.LayoutParams(dp(16), dp(16)).apply {
                    rightMargin = dp(4)
                })
                addView(TextView(context).apply {
                    text = "Kembali"
                    textSize = 13f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                })
            }
            val title = TextView(this).apply {
                text = "ATUR SIDEBAR"
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                setPadding(dp(10), 0, 0, 0)
            }
            header.addView(backBtn)
            header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        } else {
            val logoBadge = FrameLayout(this).apply {
                background = rounded(pillColor, 18)
                addView(BananaLogoView(context), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            }
            val title = TextView(this).apply {
                text = "BANANA BOOSTER"
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                letterSpacing = 0.04f
                setPadding(dp(10), 0, 0, 0)
            }
            header.addView(logoBadge, LinearLayout.LayoutParams(dp(36), dp(36)))
            header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

        val statusPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(if (svcOn) cardColor else chipColor, 20, cardBorderColor, 1)
            elevation = dp(1).toFloat()
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { toggleService() }
            addView(View(context).apply {
                background = rounded(if (svcOn) greenDotColor else subColor, 4)
            }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(6) })
            addView(TextView(context).apply {
                text = if (svcOn) "ON" else "OFF"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (svcOn) textColor else subColor)
            })
        }
        header.addView(statusPill)
        rootLayout.addView(header)

        if (showingSidebarPage) {
            renderSidebarSettingsPage(acc)
            return
        }

        val lastCrash = CrashGuard.getLastCrash(this)
        if (lastCrash != null) {
            val crashBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg(0xFFFFF0EC.toInt(), 18, orangeColor, 1)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                addView(TextView(context).apply {
                    text = "Terdeteksi Force Close sebelumnya:"
                    textSize = 12.5f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                })
                addView(TextView(context).apply {
                    text = lastCrash.lines().take(5).joinToString("\n")
                    textSize = 10.5f
                    setTextColor(subColor)
                    setPadding(0, dp(4), 0, dp(8))
                })
                addView(TextView(context).apply {
                    text = "Tutup Info"
                    textSize = 11.5f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    background = rounded(acc, 10)
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    setOnClickListener {
                        CrashGuard.clearLastCrash(this@MainActivity)
                        render()
                    }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            rootLayout.addView(crashBox, lpMatchWrap(bottom = 10))
        }

        // Status row
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        statusRow.addView(
            statCard("Status Layanan", if (svcOn) "AKTIF" else "MATI", if (svcOn) textColor else subColor),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(10) }
        )
        val modeTitle = when (Prefs.getMode(this)) {
            "hemat" -> "Hemat Daya"
            "turbo" -> "Turbo"
            else -> "Seimbang"
        }
        statusRow.addView(
            statCard("Mode Aktif", modeTitle, greenColor),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        rootLayout.addView(statusRow)

        // Start/Stop button
        val startBtn = TextView(this).apply {
            text = if (svcOn) "MATIKAN SIDEBAR" else "NYALAKAN SIDEBAR"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = cardBg(if (svcOn) chipColor else acc, 18, if (svcOn) cardBorderColor else acc, 1)
            elevation = dp(2).toFloat()
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setOnClickListener { toggleService() }
        }
        rootLayout.addView(startBtn, lpMatchWrap(bottom = 10))

        // Hint / Root notice
        val hintText = TextView(this).apply {
            text = if (!hasRoot) {
                "Akses root belum aktif — aktifkan Superuser di KernelSU Manager"
            } else {
                "Pilih mode performa di bawah"
            }
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (!hasRoot) orangeColor else subColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(10))
        }
        rootLayout.addView(hintText)

        // Modes
        val curMode = Prefs.getMode(this)
        listOf(
            Triple("hemat", "Hemat Daya", "Biar baterai lebih awet"),
            Triple("seimbang", "Seimbang", "Pas buat harian & main santai"),
            Triple("turbo", "Turbo", "Performa mentok, tutup app latar")
        ).forEach { (id, title, desc) ->
            val on = curMode == id
            rootLayout.addView(
                actionCard(
                    iconId = id,
                    iconColor = if (on) textColor else subColor,
                    title = title,
                    desc = desc,
                    bg = if (on) pillAltColor else cardColor,
                    strokeColor = if (on) acc else cardBorderColor,
                    strokeDp = if (on) 2 else 1,
                    rightBadge = null,
                    chevronDir = if (on) "check" else "right",
                    chevronColor = if (on) textColor else subColor
                ) { selectMode(id) },
                lpMatchWrap(bottom = 8)
            )
        }

        // Pendinginan (toggle ON / OFF)
        val coolRem = ((Prefs.getCoolingUntil(this) - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        val coolOn = coolRem > 0
        val coolDesc = if (coolOn) {
            "Aktif · sisa ${coolRem / 60}:${(coolRem % 60).toString().padStart(2, '0')} · Ketuk buat matikan"
        } else {
            "Turunin suhu HP selama 2 menit"
        }
        rootLayout.addView(
            actionCard(
                iconId = "dingin",
                iconColor = if (coolOn) greenColor else subColor,
                title = "Pendinginan",
                desc = coolDesc,
                bg = if (coolOn) pillAltColor else cardColor,
                strokeColor = if (coolOn) greenColor else cardBorderColor,
                strokeDp = if (coolOn) 2 else 1,
                rightBadge = if (coolOn) "MATIKAN" else null,
                chevronDir = "right",
                chevronColor = subColor
            ) { toggleCooling() },
            lpMatchWrap(bottom = 8)
        )

        // Bersihkan RAM
        rootLayout.addView(
            actionCard(
                iconId = "reset",
                iconColor = subColor,
                title = "Bersihkan RAM",
                desc = "Tutup app latar biar nggak nge-lag",
                bg = cardColor,
                strokeColor = cardBorderColor,
                strokeDp = 1,
                rightBadge = null,
                chevronDir = "right",
                chevronColor = subColor
            ) {
                Root.bbctl("clearram")
                Toast.makeText(this, "RAM dibersihkan", Toast.LENGTH_SHORT).show()
            },
            lpMatchWrap(bottom = 8)
        )

        // Thermal+ (limit thermal anti frame drop)
        val thermalOn = Prefs.isAdvEnabled(this, "thermal", true)
        val thermalLimit = Prefs.getThermalLimit(this)
        val thermalCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(if (thermalOn) pillAltColor else cardColor, 18, if (thermalOn) acc else cardBorderColor, if (thermalOn) 2 else 1)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            setOnClickListener {
                val next = !thermalOn
                Prefs.setAdvEnabled(this@MainActivity, "thermal", next)
                Root.bbctl("set thermal_limit ${Prefs.getThermalLimit(this@MainActivity)}")
                Root.bbctl("set thermal ${if (next) 1 else 0}")
                notifyPrefsChanged()
                render()
            }
        }
        val thermalTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        thermalTop.addView(ModeIconView(this, "turbo", if (thermalOn) textColor else subColor), LinearLayout.LayoutParams(dp(22), dp(22)).apply {
            rightMargin = dp(10)
        })
        thermalTop.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = "Thermal+"
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            })
            addView(TextView(context).apply {
                text = if (thermalOn) "Aktif · Limit ${thermalLimit}°C cegah frame drop" else "Naikkan batas throttling suhu prosesor"
                textSize = 11.5f
                setTextColor(subColor)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        thermalTop.addView(TextView(this).apply {
            text = if (thermalOn) "AKTIF" else "MATI"
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (thermalOn) textColor else subColor)
            background = rounded(if (thermalOn) acc else chipColor, 10)
            setPadding(dp(9), dp(4), dp(9), dp(4))
        })
        thermalCard.addView(thermalTop)

        val limitBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(9), 0, 0)
        }
        limitBar.addView(TextView(this).apply {
            text = "Limit Thermal+"
            textSize = 12.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(subColor)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        fun applyThermalLimitChange(nextVal: Int) {
            val clamped = nextVal.coerceIn(55, 100)
            Prefs.setThermalLimit(this@MainActivity, clamped)
            Prefs.setAdvEnabled(this@MainActivity, "thermal", true)
            Root.bbctl("set thermal_limit $clamped")
            Root.bbctl("set thermal 1")
            notifyPrefsChanged()
            render()
        }

        limitBar.addView(TextView(this).apply {
            text = "−"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = rounded(chipColor, 10)
            setOnClickListener { applyThermalLimitChange(thermalLimit - 5) }
        }, LinearLayout.LayoutParams(dp(34), dp(30)))
        limitBar.addView(TextView(this).apply {
            text = "${thermalLimit}°C"
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT))
        limitBar.addView(TextView(this).apply {
            text = "+"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = rounded(acc, 10)
            setOnClickListener { applyThermalLimitChange(thermalLimit + 5) }
        }, LinearLayout.LayoutParams(dp(34), dp(30)))
        thermalCard.addView(limitBar)
        rootLayout.addView(thermalCard, lpMatchWrap(bottom = 12))

        // Menu entries
        rootLayout.addView(
            actionCard(
                iconId = "games",
                iconColor = subColor,
                title = "Daftar Game (${Prefs.getGames(this).size})",
                desc = "Game yang otomatis memunculkan sidebar",
                bg = cardColor,
                strokeColor = cardBorderColor,
                strokeDp = 1,
                rightBadge = null,
                chevronDir = "right",
                chevronColor = subColor
            ) { openGamesDialog() },
            lpMatchWrap(bottom = 8)
        )
        rootLayout.addView(
            actionCard(
                iconId = "apps",
                iconColor = subColor,
                title = "App Mengambang (${Prefs.getFloatApps(this).size})",
                desc = "Buka app lewat floating window bawaan ROM AOSP",
                bg = cardColor,
                strokeColor = cardBorderColor,
                strokeDp = 1,
                rightBadge = null,
                chevronDir = "right",
                chevronColor = subColor
            ) { openFloatAppsDialog() },
            lpMatchWrap(bottom = 8)
        )
        val sideSummary = "${if (Prefs.getSide(this) == "kiri") "Kiri" else "Kanan"} · ${Prefs.getAlpha(this)}% · Ukuran ${Prefs.getSize(this)}%"
        rootLayout.addView(
            actionCard(
                iconId = "side",
                iconColor = subColor,
                title = "Atur Sidebar",
                desc = sideSummary,
                bg = cardColor,
                strokeColor = cardBorderColor,
                strokeDp = 1,
                rightBadge = null,
                chevronDir = "right",
                chevronColor = subColor
            ) {
                showingSidebarPage = true
                render()
            },
            lpMatchWrap(bottom = 8)
        )
    }

    private fun renderSidebarSettingsPage(acc: Int) {
        val side = Prefs.getSide(this)
        val yPreset = Prefs.getYPreset(this)
        val ratio = Prefs.getHandleYRatio(this)
        val alpha = Prefs.getAlpha(this)
        val size = Prefs.getSize(this)
        val radius = Prefs.getRadius(this)
        val yLabel = if (ratio != null) "Kustom (${(ratio * 100).toInt()}%)" else listOf("Atas", "Tengah", "Bawah")[yPreset.coerceIn(0, 2)]

        // Phone Preview Card (matching AppMenu.tsx)
        val pvCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 20, cardBorderColor, 1)
            elevation = dp(1).toFloat()
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        pvCard.addView(
            PhonePreviewView(this, side, yPreset, ratio, alpha, size, radius, acc),
            LinearLayout.LayoutParams(dp(72), dp(152)).apply { rightMargin = dp(16) }
        )
        val pvInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = "PRATINJAU"
                textSize = 12f
                letterSpacing = 0.08f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                setPadding(0, 0, 0, dp(4))
            })
            addView(TextView(context).apply {
                text = "${if (side == "kiri") "Kiri" else "Kanan"} · $yLabel · $alpha% · Ukuran $size%"
                textSize = 12.5f
                setTextColor(subColor)
            })
        }
        pvCard.addView(pvInfo, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rootLayout.addView(pvCard, lpMatchWrap(bottom = 10))

        // Posisi
        rootLayout.addView(
            optionRow("Posisi", listOf("kiri" to "KIRI", "kanan" to "KANAN"), side, acc) {
                Prefs.setSide(this, it)
                notifyPrefsChanged()
                render()
            },
            lpMatchWrap(bottom = 8)
        )

        // Letak
        val ySelected = if (ratio != null) "" else yPreset.toString()
        rootLayout.addView(
            optionRow("Letak", listOf("0" to "ATAS", "1" to "TENGAH", "2" to "BAWAH"), ySelected, acc) {
                Prefs.setYPreset(this, it.toInt())
                notifyPrefsChanged()
                render()
            },
            lpMatchWrap(bottom = 8)
        )

        // Steppers
        rootLayout.addView(
            stepperRow("Transparan", "$alpha%", {
                Prefs.setAlpha(this, alpha - 10)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setAlpha(this, alpha + 10)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Ukuran", "$size%", {
                Prefs.setSize(this, size - 10)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setSize(this, size + 10)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Sudut", "${radius}dp", {
                Prefs.setRadius(this, radius - 4)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setRadius(this, radius + 4)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Batas Panas", "${Prefs.getThermalLimit(this)}°C", {
                val next = (Prefs.getThermalLimit(this) - 5).coerceIn(55, 100)
                Prefs.setThermalLimit(this, next)
                Root.bbctl("set thermal_limit $next")
                notifyPrefsChanged(); render()
            }, {
                val next = (Prefs.getThermalLimit(this) + 5).coerceIn(55, 100)
                Prefs.setThermalLimit(this, next)
                Root.bbctl("set thermal_limit $next")
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        // Swatches
        val swRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 18, cardBorderColor, 1)
            setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        swRow.addView(TextView(this).apply {
            text = "Warna Aksen"
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        swatches.forEach { (_, c) ->
            val selected = c == acc
            val outer = FrameLayout(this).apply {
                background = if (selected) rounded(bgColor, 15, textColor, 2) else null
                setPadding(dp(3), dp(3), dp(3), dp(3))
                setOnClickListener {
                    Prefs.setAccent(this@MainActivity, c)
                    notifyPrefsChanged()
                    render()
                }
                addView(View(context).apply {
                    background = rounded(c, 13)
                }, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            }
            swRow.addView(outer, LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(4) })
        }
        rootLayout.addView(swRow, lpMatchWrap(bottom = 8))

        // Tab visibility toggles
        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 18, cardBorderColor, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        tabsRow.addView(TextView(this).apply {
            text = "Tab"
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        listOf("booster" to "BOOST", "music" to "MUSIK", "adv" to "ADV", "apps" to "APP").forEach { (tabId, label) ->
            val on = Prefs.isTabVisible(this, tabId)
            tabsRow.addView(TextView(this).apply {
                text = label
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (on) textColor else subColor)
                background = rounded(if (on) acc else chipColor, 10)
                setPadding(dp(8), dp(6), dp(8), dp(6))
                setOnClickListener {
                    Prefs.setTabVisible(this@MainActivity, tabId, !on)
                    notifyPrefsChanged()
                    render()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(4)
            })
        }
        rootLayout.addView(tabsRow, lpMatchWrap(bottom = 8))

        // Switches
        rootLayout.addView(
            switchRow("Tutup Otomatis", Prefs.isAutoCollapse(this), acc) {
                Prefs.setAutoCollapse(this, !Prefs.isAutoCollapse(this))
                notifyPrefsChanged(); render()
            },
            lpMatchWrap(bottom = 8)
        )
        rootLayout.addView(
            switchRow("Selalu Muncul", Prefs.isAlwaysShow(this), acc) {
                Prefs.setAlwaysShow(this, !Prefs.isAlwaysShow(this))
                notifyPrefsChanged(); render()
            },
            lpMatchWrap(bottom = 10)
        )

        // Reset
        val resetBtn = TextView(this).apply {
            text = "RESET KE AWAL"
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(orangeColor)
            gravity = Gravity.CENTER
            background = rounded(0x00000000, 18, borderColor, 2)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener {
                Prefs.resetSidebarDefaults(this@MainActivity)
                notifyPrefsChanged()
                render()
            }
        }
        rootLayout.addView(resetBtn, lpMatchWrap(bottom = 8))
    }

    private fun statCard(label: String, value: String, valueColor: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(cardColor, 20, cardBorderColor, 1)
            elevation = dp(1).toFloat()
            setPadding(dp(14), dp(12), dp(14), dp(12))
            addView(TextView(context).apply {
                text = label
                textSize = 12f
                setTextColor(subColor)
            })
            addView(TextView(context).apply {
                text = value
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(valueColor)
            })
        }
    }

    private fun actionCard(
        iconId: String,
        iconColor: Int,
        title: String,
        desc: String,
        bg: Int,
        strokeColor: Int,
        strokeDp: Int,
        rightBadge: String?,
        chevronDir: String,
        chevronColor: Int,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(bg, 20, strokeColor, strokeDp)
            elevation = dp(1).toFloat()
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { onClick() }

            addView(
                ModeIconView(context, iconId, iconColor),
                LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(14) }
            )

            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 14.5f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                })
                addView(TextView(context).apply {
                    text = desc
                    textSize = 12f
                    setTextColor(subColor)
                })
            }
            addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            if (rightBadge != null) {
                addView(TextView(context).apply {
                    text = rightBadge
                    textSize = 10.5f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(0xFFFFFFFF.toInt())
                    background = rounded(greenColor, 20)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                })
            } else {
                addView(
                    ChevronView(context, chevronDir, chevronColor),
                    LinearLayout.LayoutParams(dp(20), dp(20)).apply { leftMargin = dp(6) }
                )
            }
        }
    }

    private fun optionRow(
        label: String,
        opts: List<Pair<String, String>>,
        selected: String,
        acc: Int,
        onSelect: (String) -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 18, cardBorderColor, 1)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            addView(TextView(context).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            opts.forEach { (id, txt) ->
                val on = id == selected
                addView(TextView(context).apply {
                    text = txt
                    textSize = 12f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(if (on) textColor else subColor)
                    background = rounded(if (on) acc else chipColor, 11)
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    setOnClickListener { onSelect(id) }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = dp(4)
                })
            }
        }
    }

    private fun stepperRow(label: String, value: String, onDec: () -> Unit, onInc: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 18, cardBorderColor, 1)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            addView(TextView(context).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val btnBg = 0xFFEFE7CE.toInt()
            addView(TextView(context).apply {
                text = "−"
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(btnBg, 10)
                setOnClickListener { onDec() }
            }, LinearLayout.LayoutParams(dp(32), dp(32)))

            addView(TextView(context).apply {
                text = value
                textSize = 13.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(50), ViewGroup.LayoutParams.WRAP_CONTENT))

            addView(TextView(context).apply {
                text = "+"
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(btnBg, 10)
                setOnClickListener { onInc() }
            }, LinearLayout.LayoutParams(dp(32), dp(32)))
        }
    }

    private fun switchRow(label: String, checked: Boolean, acc: Int, onToggle: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(cardColor, 18, cardBorderColor, 1)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            setOnClickListener { onToggle() }
            addView(TextView(context).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val track = FrameLayout(context).apply {
                background = rounded(if (checked) acc else borderColor, 12)
                setPadding(dp(3), dp(3), dp(3), dp(3))
                val thumb = View(context).apply {
                    background = rounded(0xFFFFFFFF.toInt(), 9)
                    elevation = dp(1).toFloat()
                }
                addView(thumb, FrameLayout.LayoutParams(dp(18), dp(18), if (checked) Gravity.END else Gravity.START))
            }
            addView(track, LinearLayout.LayoutParams(dp(40), dp(24)))
        }
    }

    private fun lpMatchWrap(bottom: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }
    }
}

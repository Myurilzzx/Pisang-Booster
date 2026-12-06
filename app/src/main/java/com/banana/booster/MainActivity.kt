package com.banana.booster

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.banana.booster.core.Prefs
import com.banana.booster.core.Root

class MainActivity : Activity() {

    private val bgColor = 0xFFFBF6E8.toInt()
    private val textColor = 0xFF3A2B16.toInt()
    private val subColor = 0xFF7A6A4C.toInt()
    private val cardColor = 0xFFFFFFFF.toInt()
    private val chipColor = 0xFFF3ECD6.toInt()
    private val pillAltColor = 0xFFFFF0B8.toInt()
    private val greenColor = 0xFF3E9B4F.toInt()
    private val orangeColor = 0xFFD9822B.toInt()
    private val borderColor = 0xFFE3D9BC.toInt()

    private val swatches = listOf(
        "Pisang" to 0xFFF4C832.toInt(),
        "Daun" to 0xFF7DBE6A.toInt(),
        "Jeruk" to 0xFFF2A33A.toInt(),
        "Stroberi" to 0xFFEC7C9B.toInt(),
        "Blueberry" to 0xFF7C93F0.toInt()
    )

    private lateinit var rootLayout: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var showingSidebarPage = false
    private var hasRoot = false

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            setPadding(dp(16), dp(14), dp(16), dp(20))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bgColor)
            isVerticalScrollBarEnabled = false
            addView(
                rootLayout,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        setContentView(scroll)

        Root.checkRootAsync { ok ->
            hasRoot = ok
            handler.post { render() }
        }
        render()
    }

    override fun onResume() {
        super.onResume()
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

    private fun notifyPrefsChanged() {
        sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
    }

    private fun toggleService() {
        val currentlyOn = Prefs.isServiceEnabled(this)
        if (!currentlyOn) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Beri izin tampil di atas aplikasi lain dulu", Toast.LENGTH_SHORT).show()
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
                return
            }
            Prefs.setServiceEnabled(this, true)
            val svc = Intent(this, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc)
            } else {
                startService(svc)
            }
        } else {
            Prefs.setServiceEnabled(this, false)
            stopService(Intent(this, OverlayService::class.java))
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

    private fun openGamesDialog() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != packageName }
            .sortedBy { it.second.lowercase() }

        val selected = Prefs.getGames(this).toMutableSet()
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        apps.forEach { (pkg, label) ->
            val cb = CheckBox(this).apply {
                text = label
                isChecked = selected.contains(pkg)
                setTextColor(textColor)
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(pkg) else selected.remove(pkg)
                }
            }
            list.addView(cb)
        }
        val scroll = ScrollView(this).apply { addView(list) }
        AlertDialog.Builder(this)
            .setTitle("Daftar Game (${selected.size})")
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                Prefs.setGames(this, selected)
                notifyPrefsChanged()
                render()
            }
            .show()
    }

    private fun openFloatAppsDialog() {
        val builtIn = listOf(
            "mini:notes" to "Catatan (Melayang)",
            "mini:calc" to "Kalkulator (Melayang)"
        )
        val pm = packageManager
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != packageName }
            .map { it.packageName to pm.getApplicationLabel(it).toString() }
            .sortedBy { it.second.lowercase() }
            .take(30)

        val pool = builtIn + installed
        val selected = Prefs.getFloatApps(this).toMutableList()
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        pool.forEach { (id, label) ->
            val cb = CheckBox(this).apply {
                text = label
                isChecked = selected.contains(id)
                setTextColor(textColor)
                setOnCheckedChangeListener { _, checked ->
                    if (checked && !selected.contains(id)) selected.add(id)
                    else if (!checked) selected.remove(id)
                }
            }
            list.addView(cb)
        }
        val scroll = ScrollView(this).apply { addView(list) }
        AlertDialog.Builder(this)
            .setTitle("App Mengambang")
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                Prefs.setFloatApps(this, selected)
                notifyPrefsChanged()
                render()
            }
            .show()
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
            val backBtn = TextView(this).apply {
                text = "← Kembali"
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                background = rounded(cardColor, 12)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener {
                    showingSidebarPage = false
                    render()
                }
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
            val title = TextView(this).apply {
                text = "BANANA BOOSTER"
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }
            header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

        val statusPill = TextView(this).apply {
            text = if (svcOn) "● ON" else "● OFF"
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (svcOn) greenColor else subColor)
            background = rounded(if (svcOn) cardColor else chipColor, 20)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            setOnClickListener { toggleService() }
        }
        header.addView(statusPill)
        rootLayout.addView(header)

        if (showingSidebarPage) {
            renderSidebarSettingsPage(acc)
            return
        }

        // Status row
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        statusRow.addView(
            statCard("Status Layanan", if (svcOn) "AKTIF" else "MATI", if (svcOn) textColor else subColor),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) }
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

        if (!hasRoot) {
            val rootHint = TextView(this).apply {
                text = "Akses root belum aktif — aktifkan Superuser di KernelSU Manager"
                textSize = 11.5f
                setTextColor(orangeColor)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(8))
            }
            rootLayout.addView(rootHint)
        }

        // Start/Stop button
        val startBtn = TextView(this).apply {
            text = if (svcOn) "MATIKAN SIDEBAR" else "NYALAKAN SIDEBAR"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = rounded(if (svcOn) chipColor else acc, 18)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setOnClickListener { toggleService() }
        }
        rootLayout.addView(startBtn, lpMatchWrap(bottom = 12))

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
                    title = title,
                    desc = desc,
                    bg = if (on) pillAltColor else cardColor,
                    strokeColor = if (on) acc else 0,
                    badgeText = if (on) "✓" else "›",
                    badgeBg = 0,
                    badgeFg = if (on) textColor else subColor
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
                title = "Pendinginan",
                desc = coolDesc,
                bg = if (coolOn) pillAltColor else cardColor,
                strokeColor = if (coolOn) greenColor else 0,
                badgeText = if (coolOn) "MATIKAN" else "›",
                badgeBg = if (coolOn) greenColor else 0,
                badgeFg = if (coolOn) 0xFFFFFFFF.toInt() else subColor
            ) { toggleCooling() },
            lpMatchWrap(bottom = 8)
        )

        // Bersihkan RAM
        rootLayout.addView(
            actionCard(
                title = "Bersihkan RAM",
                desc = "Tutup app latar biar nggak nge-lag",
                bg = cardColor,
                strokeColor = 0,
                badgeText = "›",
                badgeBg = 0,
                badgeFg = subColor
            ) {
                Root.bbctl("clearram")
                Toast.makeText(this, "RAM dibersihkan", Toast.LENGTH_SHORT).show()
            },
            lpMatchWrap(bottom = 12)
        )

        // Menu entries
        rootLayout.addView(
            actionCard("Daftar Game (${Prefs.getGames(this).size})", "Game yang otomatis memunculkan sidebar", cardColor, 0, "›", 0, subColor) {
                openGamesDialog()
            },
            lpMatchWrap(bottom = 8)
        )
        rootLayout.addView(
            actionCard("App Mengambang (${Prefs.getFloatApps(this).size})", "Pilih app untuk dibuka lewat tab Aplikasi", cardColor, 0, "›", 0, subColor) {
                openFloatAppsDialog()
            },
            lpMatchWrap(bottom = 8)
        )
        val sideSummary = "${if (Prefs.getSide(this) == "kiri") "Kiri" else "Kanan"} · ${Prefs.getAlpha(this)}% · Ukuran ${Prefs.getSize(this)}%"
        rootLayout.addView(
            actionCard("Atur Sidebar", sideSummary, cardColor, 0, "›", 0, subColor) {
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

        // Preview card
        val pvText = TextView(this).apply {
            val yLabel = if (ratio != null) "Kustom (${(ratio * 100).toInt()}%)" else listOf("Atas", "Tengah", "Bawah")[yPreset.coerceIn(0, 2)]
            text = "PRATINJAU\n${if (side == "kiri") "Kiri" else "Kanan"} · $yLabel · ${Prefs.getAlpha(this@MainActivity)}% · Ukuran ${Prefs.getSize(this@MainActivity)}%"
            textSize = 12.5f
            setTextColor(subColor)
            background = rounded(cardColor, 18)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        rootLayout.addView(pvText, lpMatchWrap(bottom = 10))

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
            stepperRow("Transparan", "${Prefs.getAlpha(this)}%", {
                Prefs.setAlpha(this, Prefs.getAlpha(this) - 10)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setAlpha(this, Prefs.getAlpha(this) + 10)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Ukuran", "${Prefs.getSize(this)}%", {
                Prefs.setSize(this, Prefs.getSize(this) - 10)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setSize(this, Prefs.getSize(this) + 10)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Sudut", "${Prefs.getRadius(this)}dp", {
                Prefs.setRadius(this, Prefs.getRadius(this) - 4)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setRadius(this, Prefs.getRadius(this) + 4)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        rootLayout.addView(
            stepperRow("Batas Panas", "${Prefs.getThermalLimit(this)}°C", {
                Prefs.setThermalLimit(this, Prefs.getThermalLimit(this) - 5)
                notifyPrefsChanged(); render()
            }, {
                Prefs.setThermalLimit(this, Prefs.getThermalLimit(this) + 5)
                notifyPrefsChanged(); render()
            }),
            lpMatchWrap(bottom = 8)
        )

        // Swatches
        val swRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(cardColor, 18)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        swRow.addView(TextView(this).apply {
            text = "Warna Aksen"
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        swatches.forEach { (_, c) ->
            val v = View(this).apply {
                background = rounded(c, 16, if (c == acc) textColor else 0, if (c == acc) 2 else 0)
                setOnClickListener {
                    Prefs.setAccent(this@MainActivity, c)
                    notifyPrefsChanged()
                    render()
                }
            }
            swRow.addView(v, LinearLayout.LayoutParams(dp(26), dp(26)).apply { leftMargin = dp(6) })
        }
        rootLayout.addView(swRow, lpMatchWrap(bottom = 8))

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
            background = rounded(0x00000000, 18, borderColor, 1)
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
            background = rounded(cardColor, 18)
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
        title: String,
        desc: String,
        bg: Int,
        strokeColor: Int,
        badgeText: String,
        badgeBg: Int,
        badgeFg: Int,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(bg, 18, strokeColor, if (strokeColor != 0) 2 else 0)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { onClick() }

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

            addView(TextView(context).apply {
                text = badgeText
                textSize = if (badgeBg != 0) 10.5f else 18f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(badgeFg)
                if (badgeBg != 0) {
                    background = rounded(badgeBg, 20)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                } else {
                    setPadding(dp(6), 0, 0, 0)
                }
            })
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
            background = rounded(cardColor, 18)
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
            background = rounded(cardColor, 18)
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
            }, LinearLayout.LayoutParams(dp(30), dp(30)))

            addView(TextView(context).apply {
                text = value
                textSize = 13.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT))

            addView(TextView(context).apply {
                text = "+"
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(btnBg, 10)
                setOnClickListener { onInc() }
            }, LinearLayout.LayoutParams(dp(30), dp(30)))
        }
    }

    private fun switchRow(label: String, checked: Boolean, acc: Int, onToggle: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(cardColor, 18)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { onToggle() }
            addView(TextView(context).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = if (checked) "ON" else "OFF"
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (checked) textColor else subColor)
                background = rounded(if (checked) acc else chipColor, 14)
                setPadding(dp(10), dp(4), dp(10), dp(4))
            })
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

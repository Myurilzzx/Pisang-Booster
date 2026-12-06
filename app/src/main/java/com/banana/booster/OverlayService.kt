package com.banana.booster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.banana.booster.core.Prefs
import com.banana.booster.core.Root
import kotlin.math.abs
import kotlin.math.min

class OverlayService : Service() {

    private val bgColor = 0xFFFBF6E8.toInt()
    private val textColor = 0xFF3A2B16.toInt()
    private val subColor = 0xFF7A6A4C.toInt()
    private val cardColor = 0xFFFFFFFF.toInt()
    private val chipColor = 0xFFF3ECD6.toInt()
    private val greenColor = 0xFF3E9B4F.toInt()
    private val orangeColor = 0xFFD9822B.toInt()
    private val redColor = 0xFFD9534F.toInt()
    private val trackOffColor = 0xFFEFE7CE.toInt()

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var handleView: LinearLayout? = null
    private var handleLp: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null
    private var panelLp: WindowManager.LayoutParams? = null
    private var pillView: TextView? = null
    private var pillLp: WindowManager.LayoutParams? = null

    private var notesWin: LinearLayout? = null
    private var calcWin: LinearLayout? = null

    private var panelOpen = false
    private var activeTab = "booster"

    private var statFps = 60
    private var statCpu = 32
    private var statGpu = 45
    private var statTemp = 48
    private var statPing = 18

    private var prefsRegistered = false
    private val prefsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshOverlayLayout()
        }
    }

    private val statsTicker = object : Runnable {
        override fun run() {
            pollStatsAndRefresh()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startAsForeground()

        val filter = IntentFilter(Prefs.ACTION_PREFS_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(prefsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(prefsReceiver, filter)
        }
        prefsRegistered = true

        createEdgeHandle()
        createPill()
        handler.post(statsTicker)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        refreshOverlayLayout()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(statsTicker)
        if (prefsRegistered) {
            try {
                unregisterReceiver(prefsReceiver)
            } catch (_: Throwable) {
            }
            prefsRegistered = false
        }
        removeViewSafe(handleView)
        removeViewSafe(panelView)
        removeViewSafe(pillView)
        removeViewSafe(notesWin)
        removeViewSafe(calcWin)
    }

    private fun startAsForeground() {
        val channelId = "banana_booster_overlay"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "Banana Booster Sidebar", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(ch)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif = Notification.Builder(this, channelId)
            .setContentTitle("Banana Booster aktif")
            .setContentText("Ketuk untuk buka setelan")
            .setSmallIcon(R.drawable.ic_launcher_banana)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notif)
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusPx: Float, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
    }

    private fun computePanelScale(): Float {
        val dm = resources.displayMetrics
        val requested = Prefs.getSize(this) / 100f
        val fitW = (dm.widthPixels - dp(24)) / dp(240f).toFloat()
        val fitH = (dm.heightPixels - dp(24)) / dp(178f).toFloat()
        val maxFit = min(fitW, fitH).coerceAtLeast(0.55f)
        return min(requested, maxFit)
    }

    private fun resolveTopY(elementHeight: Int): Int {
        val dm = resources.displayMetrics
        val pad = dp(8)
        val maxTop = (dm.heightPixels - elementHeight - pad).coerceAtLeast(pad)
        val ratio = Prefs.getHandleYRatio(this)
        return if (ratio != null) {
            (pad + ratio * (maxTop - pad)).toInt().coerceIn(pad, maxTop)
        } else {
            when (Prefs.getYPreset(this)) {
                0 -> pad
                1 -> ((dm.heightPixels - elementHeight) / 2).coerceIn(pad, maxTop)
                else -> maxTop
            }
        }
    }

    private fun createEdgeHandle() {
        val isLeft = Prefs.getSide(this) == "kiri"
        val alphaPct = ((Prefs.getAlpha(this) / 100f) * 0.68f).coerceIn(0.32f, 0.78f)
        val bgAlpha = (alphaPct * 255).toInt()
        val handleBg = (bgAlpha shl 24) or 0x00FFFFFF

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(handleBg)
                val r = dp(9).toFloat()
                cornerRadii = if (isLeft) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            }
        }

        val icon = TextView(this).apply {
            text = "🍌"
            textSize = 13f
            gravity = Gravity.CENTER
        }
        box.addView(icon)

        val hPx = dp(40)
        val wPx = dp(22)
        val lp = WindowManager.LayoutParams(
            wPx,
            hPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.TOP
            x = 0
            y = resolveTopY(hPx)
        }

        var downY = 0f
        var origY = 0
        var moved = false
        box.setOnTouchListener { _, ev ->
            val dm = resources.displayMetrics
            val pad = dp(8)
            val maxTop = (dm.heightPixels - hPx - pad).coerceAtLeast(pad)
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = ev.rawY
                    origY = lp.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = ev.rawY - downY
                    if (abs(dy) > dp(4)) moved = true
                    if (moved) {
                        lp.y = (origY + dy).toInt().coerceIn(pad, maxTop)
                        try { wm.updateViewLayout(box, lp) } catch (_: Throwable) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        val ratio = if (maxTop > pad) (lp.y - pad).toFloat() / (maxTop - pad) else 0f
                        Prefs.setHandleYRatio(this@OverlayService, ratio)
                    } else {
                        togglePanel()
                    }
                    true
                }
                else -> false
            }
        }

        handleView = box
        handleLp = lp
        wm.addView(box, lp)
    }

    private fun createPill() {
        val tv = TextView(this).apply {
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFFBF6E8.toInt())
            background = rounded(0xB83A2B16.toInt(), dp(14).toFloat())
            setPadding(dp(8), dp(3), dp(8), dp(3))
            visibility = if (Prefs.isAdvEnabled(this@OverlayService, "pill", true)) View.VISIBLE else View.GONE
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(28)
            y = dp(12)
        }
        pillView = tv
        pillLp = lp
        wm.addView(tv, lp)
        updatePillText()
    }

    private fun updatePillText() {
        val tv = pillView ?: return
        val show = Prefs.isAdvEnabled(this, "pill", true) && !panelOpen
        tv.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            tv.text = "${statFps} FPS · ${statTemp}°C"
        }
    }

    private fun togglePanel() {
        if (panelOpen) closePanel() else openPanel()
    }

    private fun openPanel() {
        if (panelOpen) return
        panelOpen = true
        handleView?.visibility = View.GONE
        updatePillText()

        val scale = computePanelScale()
        val w = dp(240f * scale)
        val h = dp(178f * scale)
        val isLeft = Prefs.getSide(this) == "kiri"

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            alpha = 0f
            translationX = dp(if (isLeft) -16 else 16).toFloat()
        }

        val lp = WindowManager.LayoutParams(
            w + dp(18),
            h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.TOP
            x = dp(4)
            y = resolveTopY(h)
        }

        panelView = container
        panelLp = lp
        renderPanelContents(container, scale)
        wm.addView(container, lp)

        container.animate()
            .alpha(Prefs.getAlpha(this) / 100f)
            .translationX(0f)
            .setDuration(190L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun closePanel() {
        if (!panelOpen) return
        panelOpen = false
        val container = panelView
        val isLeft = Prefs.getSide(this) == "kiri"
        if (container != null) {
            container.animate()
                .alpha(0f)
                .translationX(dp(if (isLeft) -16 else 16).toFloat())
                .setDuration(150L)
                .withEndAction {
                    removeViewSafe(container)
                    if (panelView === container) panelView = null
                    handleView?.visibility = View.VISIBLE
                    updatePillText()
                }
                .start()
        } else {
            handleView?.visibility = View.VISIBLE
            updatePillText()
        }
    }

    private fun renderPanelContents(container: LinearLayout, s: Float) {
        container.removeAllViews()
        val isLeft = Prefs.getSide(this) == "kiri"
        val acc = Prefs.getAccent(this)
        val radius = dp(Prefs.getRadius(this) * 0.85f * s).toFloat()

        val panelCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(bgColor, radius)
            setPadding(dp(6 * s), dp(6 * s), dp(6 * s), dp(6 * s))
        }

        // Left vertical tab rail
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val tabs = listOf(
            "booster" to "🍌",
            "music" to "🎵",
            "adv" to "⚙",
            "apps" to "⊞",
            "side" to "◫"
        ).filter { (id, _) -> id == "side" || Prefs.isTabVisible(this, id) }

        tabs.forEach { (id, glyph) ->
            val on = id == activeTab
            val btn = TextView(this).apply {
                text = glyph
                textSize = 11f * s
                gravity = Gravity.CENTER
                setTextColor(if (on) textColor else subColor)
                background = rounded(if (on) acc else 0x00000000, dp(9 * s).toFloat())
                setOnClickListener {
                    activeTab = id
                    renderPanelContents(container, s)
                }
            }
            rail.addView(btn, LinearLayout.LayoutParams(dp(28 * s), dp(29 * s)).apply {
                bottomMargin = dp(4 * s)
            })
        }

        // Main column
        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5 * s), 0, 0, 0)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleMap = mapOf(
            "booster" to "BANANA BOOSTER",
            "music" to "MUSIK",
            "adv" to "TAMBAHAN",
            "apps" to "APLIKASI",
            "side" to "ATUR SIDEBAR"
        )
        headerRow.addView(TextView(this).apply {
            text = titleMap[activeTab] ?: "BANANA BOOSTER"
            textSize = 9.5f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(TextView(this).apply {
            text = "● ON"
            textSize = 8f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(greenColor)
        })
        mainCol.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18 * s)))

        val bodyWrap = FrameLayout(this)
        when (activeTab) {
            "booster" -> buildBoosterTab(bodyWrap, s, acc, container)
            "music" -> buildMusicTab(bodyWrap, s, acc)
            "adv" -> buildAdvTab(bodyWrap, s, acc, container)
            "apps" -> buildAppsTab(bodyWrap, s, acc)
            "side" -> buildSideTab(bodyWrap, s, acc, container)
        }
        mainCol.addView(bodyWrap, LinearLayout.LayoutParams(dp(193 * s), dp(144 * s)))

        panelCard.addView(rail, LinearLayout.LayoutParams(dp(30 * s), ViewGroup.LayoutParams.MATCH_PARENT))
        panelCard.addView(mainCol, LinearLayout.LayoutParams(dp(198 * s), ViewGroup.LayoutParams.MATCH_PARENT))

        val collapseBtn = TextView(this).apply {
            text = if (isLeft) "‹" else "›"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(cardColor)
                val r = dp(9).toFloat()
                cornerRadii = if (isLeft) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            }
            setOnClickListener { closePanel() }
        }

        val handleParams = LinearLayout.LayoutParams(dp(18), dp(40)).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        val cardParams = LinearLayout.LayoutParams(dp(240f * s), dp(178f * s))

        if (isLeft) {
            container.addView(panelCard, cardParams)
            container.addView(collapseBtn, handleParams)
        } else {
            container.addView(collapseBtn, handleParams)
            container.addView(panelCard, cardParams)
        }
    }

    private fun buildBoosterTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        // FPS card
        val fpsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, dp(11 * s).toFloat())
            setPadding(dp(7 * s), dp(6 * s), dp(7 * s), dp(6 * s))
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "FPS · LIVE"
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(subColor)
            })
            addView(TextView(context).apply {
                text = statFps.toString()
                textSize = 26f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            })
            addView(TextView(context).apply {
                text = "AVG ${statFps - 1} · MIN ${statFps - 5}"
                textSize = 7.5f * s
                setTextColor(subColor)
                maxLines = 1
            })
        }
        top.addView(fpsCard, LinearLayout.LayoutParams(dp(82 * s), dp(102 * s)).apply { rightMargin = dp(5 * s) })

        // Right column: CPU/GPU + PING/SUHU
        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val cpuCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, dp(11 * s).toFloat())
            setPadding(dp(7 * s), dp(5 * s), dp(7 * s), dp(5 * s))
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "CPU $statCpu%"
                textSize = 9.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            })
            addView(View(context).apply {
                background = rounded(acc, dp(2 * s).toFloat())
            }, LinearLayout.LayoutParams((dp(90 * s) * statCpu / 100f).toInt().coerceAtLeast(dp(6)), dp(4 * s)).apply {
                topMargin = dp(2 * s)
                bottomMargin = dp(5 * s)
            })
            addView(TextView(context).apply {
                text = "GPU $statGpu%"
                textSize = 9.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            })
            addView(View(context).apply {
                background = rounded(greenColor, dp(2 * s).toFloat())
            }, LinearLayout.LayoutParams((dp(90 * s) * statGpu / 100f).toInt().coerceAtLeast(dp(6)), dp(4 * s)).apply {
                topMargin = dp(2 * s)
            })
        }
        rightCol.addView(cpuCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(59 * s)).apply {
            bottomMargin = dp(4 * s)
        })

        val coolActive = Prefs.getCoolingUntil(this) > System.currentTimeMillis()
        val netRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(cardColor, dp(11 * s).toFloat())
            setPadding(dp(6 * s), dp(4 * s), dp(6 * s), dp(4 * s))
            gravity = Gravity.CENTER_VERTICAL
        }
        netRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = "PING"
                textSize = 7.5f * s
                setTextColor(subColor)
            })
            addView(TextView(context).apply {
                text = "${statPing}ms"
                textSize = 11.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(greenColor)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        netRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(if (coolActive) 0x223E9B4F else 0x00000000, dp(6 * s).toFloat())
            setPadding(dp(4 * s), dp(1 * s), dp(4 * s), dp(1 * s))
            setOnClickListener {
                val now = System.currentTimeMillis()
                if (Prefs.getCoolingUntil(this@OverlayService) > now) {
                    Prefs.setCoolingUntil(this@OverlayService, 0L)
                    Root.bbctl("cool off")
                } else {
                    Prefs.setCoolingUntil(this@OverlayService, now + 120_000L)
                    Root.bbctl("cool on")
                }
                sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                renderPanelContents(panelRoot, s)
            }
            addView(TextView(context).apply {
                text = if (coolActive) "ADEM ❄" else "SUHU"
                textSize = 7.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (coolActive) greenColor else subColor)
            })
            addView(TextView(context).apply {
                text = "${statTemp}°C"
                textSize = 11.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (coolActive) greenColor else orangeColor)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        rightCol.addView(netRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(39 * s)))
        top.addView(rightCol, LinearLayout.LayoutParams(0, dp(102 * s), 1f))
        root.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(104 * s)))

        // Bottom mode chips + BOOST
        val bot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4 * s), 0, 0)
        }
        val curMode = Prefs.getMode(this)
        listOf(
            Triple("hemat", "HEMAT", 0.88f),
            Triple("seimbang", "SEIMBANG", 1.24f),
            Triple("turbo", "TURBO", 0.88f)
        ).forEach { (id, label, wt) ->
            val on = curMode == id
            bot.addView(TextView(this).apply {
                text = label
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(if (on) textColor else subColor)
                background = rounded(if (on) acc else chipColor, dp(9 * s).toFloat())
                setOnClickListener {
                    Prefs.setMode(this@OverlayService, id)
                    Root.bbctl("profile $id")
                    renderPanelContents(panelRoot, s)
                }
            }, LinearLayout.LayoutParams(0, dp(34 * s), wt).apply { rightMargin = dp(3 * s) })
        }

        bot.addView(TextView(this).apply {
            text = "BOOST"
            textSize = 9.5f * s
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = rounded(acc, dp(9 * s).toFloat())
            setOnClickListener {
                Root.bbctl("profile ${Prefs.getMode(this@OverlayService)}")
                Root.bbctl("clearram")
                if (Prefs.isAutoCollapse(this@OverlayService)) closePanel()
            }
        }, LinearLayout.LayoutParams(dp(50 * s), dp(34 * s)))

        root.addView(bot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38 * s)))
        parent.addView(root)
    }

    private fun buildMusicTab(parent: FrameLayout, s: Float, acc: Int) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, dp(11 * s).toFloat())
            setPadding(dp(9 * s), dp(8 * s), dp(9 * s), dp(8 * s))
            gravity = Gravity.CENTER_VERTICAL
        }

        val controller = findActiveMediaController()
        val meta = controller?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Tidak ada pemutar aktif"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Putar musik di app favoritmu"
        val isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING

        card.addView(TextView(this).apply {
            text = title
            textSize = 11.5f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        card.addView(TextView(this).apply {
            text = artist
            textSize = 9.5f * s
            setTextColor(subColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8 * s)
        })

        val dur = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 } ?: 100L
        val pos = controller?.playbackState?.position ?: 0L
        val seek = SeekBar(this).apply {
            max = dur.toInt()
            progress = pos.toInt().coerceIn(0, dur.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {}
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    sb?.let { controller?.transportControls?.seekTo(it.progress.toLong()) }
                }
            })
        }
        card.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8 * s)
        })

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(TextView(this).apply {
            text = "⏮"
            textSize = 16f * s
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setOnClickListener { controller?.transportControls?.skipToPrevious() }
        }, LinearLayout.LayoutParams(dp(34 * s), dp(30 * s)))

        controls.addView(TextView(this).apply {
            text = if (isPlaying) "⏸" else "▶"
            textSize = 15f * s
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = rounded(acc, dp(16 * s).toFloat())
            setOnClickListener {
                if (isPlaying) controller?.transportControls?.pause()
                else controller?.transportControls?.play()
            }
        }, LinearLayout.LayoutParams(dp(34 * s), dp(34 * s)).apply {
            leftMargin = dp(10 * s)
            rightMargin = dp(10 * s)
        })

        controls.addView(TextView(this).apply {
            text = "⏭"
            textSize = 16f * s
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setOnClickListener { controller?.transportControls?.skipToNext() }
        }, LinearLayout.LayoutParams(dp(34 * s), dp(30 * s)))

        card.addView(controls)
        parent.addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun findActiveMediaController(): MediaController? {
        return try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(this, MediaListenerService::class.java)
            msm.getActiveSessions(comp).firstOrNull()
        } catch (_: SecurityException) {
            null
        }
    }

    private fun buildAdvTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rows = listOf(
            Triple("thermal", "Thermal+", "Longgarkan limit panas (butuh root)"),
            Triple("pill", "Pill FPS & Suhu", "Info kecil FPS & suhu di atas layar"),
            Triple("dnd", "Jangan Ganggu", "Senyapkan notif pas lagi main"),
            Triple("net", "Prioritas Jaringan", "Fokusin koneksi Wi-Fi buat game"),
            Triple("ram", "Auto Bersihkan RAM", "Bersihin memori otomatis pas masuk game"),
            Triple("gesture", "Kunci Gestur", "Biar nggak kepencet keluar pas lagi seru")
        )
        rows.forEach { (key, title, desc) ->
            val on = Prefs.isAdvEnabled(this, key, key == "thermal" || key == "pill")
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(cardColor, dp(10 * s).toFloat())
                setPadding(dp(8 * s), dp(5 * s), dp(8 * s), dp(5 * s))
                setOnClickListener {
                    val next = !on
                    Prefs.setAdvEnabled(this@OverlayService, key, next)
                    Root.bbctl("set $key ${if (next) 1 else 0}")
                    updatePillText()
                    renderPanelContents(panelRoot, s)
                }
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 10f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                })
                addView(TextView(context).apply {
                    text = desc
                    textSize = 8f * s
                    setTextColor(subColor)
                    maxLines = 2
                })
            }
            card.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(TextView(this).apply {
                text = if (on) "ON" else "OFF"
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (on) textColor else subColor)
                background = rounded(if (on) acc else trackOffColor, dp(10 * s).toFloat())
                setPadding(dp(7 * s), dp(3 * s), dp(7 * s), dp(3 * s))
            })
            col.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44 * s)).apply {
                bottomMargin = dp(4 * s)
            })
        }
        scroll.addView(col)
        parent.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun buildAppsTab(parent: FrameLayout, s: Float, acc: Int) {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val grid = GridLayout(this).apply { columnCount = 3 }
        val pm = packageManager
        val apps = Prefs.getFloatApps(this)

        apps.forEach { id ->
            val label = when (id) {
                "mini:notes" -> "Catatan"
                "mini:calc" -> "Kalkulator"
                else -> try {
                    pm.getApplicationLabel(pm.getApplicationInfo(id, 0)).toString()
                } catch (_: Throwable) {
                    id
                }
            }
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(cardColor, dp(10 * s).toFloat())
                setPadding(dp(4 * s), dp(6 * s), dp(4 * s), dp(6 * s))
                setOnClickListener {
                    when (id) {
                        "mini:notes" -> toggleNotesWindow()
                        "mini:calc" -> toggleCalcWindow()
                        else -> Root.bbctl("float $id")
                    }
                    if (Prefs.isAutoCollapse(this@OverlayService)) closePanel()
                }
                addView(TextView(context).apply {
                    text = label.take(2)
                    textSize = 10f * s
                    setTypeface(typeface, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    setTextColor(textColor)
                    background = rounded(acc, dp(8 * s).toFloat())
                }, LinearLayout.LayoutParams(dp(26 * s), dp(26 * s)).apply { bottomMargin = dp(3 * s) })
                addView(TextView(context).apply {
                    text = label
                    textSize = 8.5f * s
                    setTextColor(subColor)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                })
            }
            val gp = GridLayout.LayoutParams().apply {
                width = dp(60 * s)
                height = dp(60 * s)
                setMargins(0, 0, dp(4 * s), dp(4 * s))
            }
            grid.addView(tile, gp)
        }
        scroll.addView(grid)
        parent.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun buildSideTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun rowBtn(label: String, valText: String, onClick: () -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(cardColor, dp(10 * s).toFloat())
                setPadding(dp(8 * s), dp(6 * s), dp(8 * s), dp(6 * s))
                setOnClickListener {
                    onClick()
                    refreshOverlayLayout()
                    renderPanelContents(panelRoot, s)
                }
                addView(TextView(context).apply {
                    text = label
                    textSize = 9.5f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(TextView(context).apply {
                    text = valText
                    textSize = 8.5f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    background = rounded(acc, dp(7 * s).toFloat())
                    setPadding(dp(6 * s), dp(3 * s), dp(6 * s), dp(3 * s))
                })
            }
            col.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(33 * s)).apply {
                bottomMargin = dp(4 * s)
            })
        }

        rowBtn("Posisi", if (Prefs.getSide(this) == "kiri") "KIRI" else "KANAN") {
            Prefs.setSide(this, if (Prefs.getSide(this) == "kiri") "kanan" else "kiri")
        }
        rowBtn("Transparan", "${Prefs.getAlpha(this)}%") {
            val next = if (Prefs.getAlpha(this) >= 100) 40 else Prefs.getAlpha(this) + 10
            Prefs.setAlpha(this, next)
        }
        rowBtn("Ukuran", "${Prefs.getSize(this)}%") {
            val next = if (Prefs.getSize(this) >= 100) 70 else Prefs.getSize(this) + 10
            Prefs.setSize(this, next)
        }
        rowBtn("Tutup Otomatis", if (Prefs.isAutoCollapse(this)) "ON" else "OFF") {
            Prefs.setAutoCollapse(this, !Prefs.isAutoCollapse(this))
        }
        rowBtn("Selalu Muncul", if (Prefs.isAlwaysShow(this)) "ON" else "OFF") {
            Prefs.setAlwaysShow(this, !Prefs.isAlwaysShow(this))
        }

        scroll.addView(col)
        parent.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun toggleNotesWindow() {
        val existing = notesWin
        if (existing != null) {
            removeViewSafe(existing)
            notesWin = null
            return
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(bgColor, dp(14).toFloat(), strokeColor = 0xFFE3D9BC.toInt(), strokePx = dp(1))
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "Catatan Cepat"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = "✕"
                textSize = 14f
                setTextColor(redColor)
                setPadding(dp(6), dp(2), dp(6), dp(2))
                setOnClickListener { toggleNotesWindow() }
            })
        }
        val editor = EditText(this).apply {
            setText(Prefs.getNotes(this@OverlayService))
            hint = "Tulis catatan..."
            textSize = 12f
            setTextColor(textColor)
            setBackgroundColor(cardColor)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minLines = 3
        }
        val save = TextView(this).apply {
            text = "Simpan"
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = rounded(Prefs.getAccent(this@OverlayService), dp(8).toFloat())
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener {
                Prefs.setNotes(this@OverlayService, editor.text.toString())
            }
        }
        box.addView(hdr)
        box.addView(editor, LinearLayout.LayoutParams(dp(200), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        })
        box.addView(save)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        notesWin = box
        wm.addView(box, lp)
    }

    private fun toggleCalcWindow() {
        val existing = calcWin
        if (existing != null) {
            removeViewSafe(existing)
            calcWin = null
            return
        }
        var expr = ""
        val display = TextView(this).apply {
            text = "0"
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.END
            setTextColor(textColor)
            background = rounded(cardColor, dp(8).toFloat())
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(bgColor, dp(14).toFloat(), strokeColor = 0xFFE3D9BC.toInt(), strokePx = dp(1))
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "Kalkulator"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = "✕"
                textSize = 14f
                setTextColor(redColor)
                setPadding(dp(6), dp(2), dp(6), dp(2))
                setOnClickListener { toggleCalcWindow() }
            })
        }
        box.addView(hdr)
        box.addView(display, LinearLayout.LayoutParams(dp(180), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        })

        val grid = GridLayout(this).apply { columnCount = 4 }
        val keys = listOf(
            "7", "8", "9", "/",
            "4", "5", "6", "*",
            "1", "2", "3", "-",
            "C", "0", "=", "+"
        )
        keys.forEach { k ->
            val btn = TextView(this).apply {
                text = k
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                setTextColor(textColor)
                background = rounded(if (k == "=") Prefs.getAccent(this@OverlayService) else chipColor, dp(7).toFloat())
                setOnClickListener {
                    when (k) {
                        "C" -> {
                            expr = ""
                            display.text = "0"
                        }
                        "=" -> {
                            if (expr.isNotBlank()) {
                                val res = evalSimple(expr)
                                expr = res
                                display.text = res
                            }
                        }
                        else -> {
                            expr += k
                            display.text = expr
                        }
                    }
                }
            }
            grid.addView(btn, GridLayout.LayoutParams().apply {
                width = dp(42)
                height = dp(34)
                setMargins(dp(1), dp(1), dp(1), dp(1))
            })
        }
        box.addView(grid)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        calcWin = box
        wm.addView(box, lp)
    }

    private fun evalSimple(s: String): String {
        return try {
            val clean = s.replace(" ", "")
            var total = 0.0
            var currentNum = ""
            var lastOp = '+'
            for (i in clean.indices) {
                val c = clean[i]
                if (c.isDigit() || c == '.') {
                    currentNum += c
                }
                if ((!c.isDigit() && c != '.') || i == clean.lastIndex) {
                    val v = currentNum.toDoubleOrNull() ?: 0.0
                    when (lastOp) {
                        '+' -> total += v
                        '-' -> total -= v
                        '*' -> total *= v
                        '/' -> if (v != 0.0) total /= v
                    }
                    lastOp = c
                    currentNum = ""
                }
            }
            if (total % 1.0 == 0.0) total.toLong().toString() else String.format(java.util.Locale.US, "%.2f", total)
        } catch (_: Throwable) {
            "Error"
        }
    }

    private fun pollStatsAndRefresh() {
        Root.bbctl("stats") { out ->
            val parts = out.trim().split(' ')
            parts.forEach { kv ->
                val eq = kv.indexOf('=')
                if (eq > 0) {
                    val k = kv.substring(0, eq)
                    val v = kv.substring(eq + 1)
                    when (k) {
                        "cpu" -> v.toIntOrNull()?.let { statCpu = it }
                        "gpu" -> v.toIntOrNull()?.let { statGpu = it }
                        "temp" -> v.toIntOrNull()?.let { statTemp = it }
                    }
                }
            }
            handler.post {
                updatePillText()
                val pv = panelView
                if (panelOpen && pv != null && activeTab == "booster") {
                    renderPanelContents(pv, computePanelScale())
                }
            }
        }
    }

    private fun refreshOverlayLayout() {
        removeViewSafe(handleView)
        handleView = null
        createEdgeHandle()
        val pv = panelView
        if (panelOpen && pv != null) {
            val s = computePanelScale()
            val lp = panelLp
            if (lp != null) {
                val isLeft = Prefs.getSide(this) == "kiri"
                val w = dp(240f * s)
                val h = dp(178f * s)
                lp.width = w + dp(18)
                lp.height = h
                lp.gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.TOP
                lp.y = resolveTopY(h)
                try { wm.updateViewLayout(pv, lp) } catch (_: Throwable) {}
            }
            pv.alpha = Prefs.getAlpha(this) / 100f
            renderPanelContents(pv, s)
            handleView?.visibility = View.GONE
        }
        updatePillText()
    }

    private fun removeViewSafe(v: View?) {
        if (v != null) {
            try { wm.removeView(v) } catch (_: Throwable) {}
        }
    }
}

package com.banana.booster

import android.app.ActivityOptions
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
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.hardware.display.DisplayManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Choreographer
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.banana.booster.core.CrashGuard
import com.banana.booster.core.Prefs
import com.banana.booster.core.Root
import com.banana.booster.ui.BananaLogoView
import com.banana.booster.ui.ChevronView
import com.banana.booster.ui.MediaActionIconView
import com.banana.booster.ui.ModeIconView
import com.banana.booster.ui.SparklineView
import com.banana.booster.ui.TabIconView
import com.banana.booster.ui.VinylDiscView
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

class OverlayService : Service() {

    private val bgColor = 0xFFFBF6E8.toInt()
    private val textColor = 0xFF3A2B16.toInt()
    private val subColor = 0xFF7A6A4C.toInt()
    private val cardColor = 0xFFFFFFFF.toInt()
    private val chipColor = 0xFFF3ECD6.toInt()
    private val pillBgColor = 0xFFFFF1BF.toInt()
    private val greenColor = 0xFF3E9B4F.toInt()
    private val greenDotColor = 0xFF4FB864.toInt()
    private val orangeColor = 0xFFD9822B.toInt()
    private val redColor = 0xFFD9534F.toInt()
    private val trackOffColor = 0xFFEFE7CE.toInt()
    private val borderColor = 0xFFE3D9BC.toInt()
    private val cardBorderColor = 0xFFECE4CC.toInt()

    private val swatches = listOf(
        0xFFF4C832.toInt(),
        0xFF7DBE6A.toInt(),
        0xFFF2A33A.toInt(),
        0xFFEC7C9B.toInt(),
        0xFF7C93F0.toInt()
    )

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val netExec = Executors.newSingleThreadExecutor()

    private var handleView: FrameLayout? = null
    private var handleFullPill: LinearLayout? = null
    private var handleSlimBar: View? = null
    private var handleLp: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null
    private var panelLp: WindowManager.LayoutParams? = null
    private var pillView: TextView? = null
    private var pillLp: WindowManager.LayoutParams? = null

    private var panelOpen = false
    private var handleMinimized = false
    private var activeTab = "booster"
    private var editAppsMode = false
    private var addingAppsMode = false

    private val handleMinimizeRunnable = Runnable {
        if (!panelOpen) {
            setHandleMinimized(true, animate = true)
        }
    }

    private var hasRootCached = false
    private var inGame = false
    private var lastFgPkg = ""
    private var tickCount = 0
    private var thermalSafetyThrottled = false

    private var musicSeekBar: SeekBar? = null
    private var musicPosTv: TextView? = null
    private var musicTrackKey = ""
    private var musicPlayingState = false
    private var musicSeeking = false

    private var statFps = 60
    private var statCpu = 32
    private var statGpu = 40
    private var statTemp = 42
    private var statPing = 24
    private val fpsHistory = ArrayList<Int>().apply {
        repeat(20) { add(60) }
    }

    private var measuredDisplayFps = 60
    private var frameCounter = 0
    private var lastFrameWindowNs = 0L

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lastFrameWindowNs == 0L) {
                lastFrameWindowNs = frameTimeNanos
            } else {
                frameCounter++
                val elapsed = frameTimeNanos - lastFrameWindowNs
                if (elapsed >= 1_000_000_000L) {
                    val fps = ((frameCounter * 1_000_000_000.0) / elapsed).roundToInt().coerceIn(20, 144)
                    measuredDisplayFps = fps
                    frameCounter = 0
                    lastFrameWindowNs = frameTimeNanos
                }
            }
            if (panelOpen) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    private var prefsRegistered = false
    private val prefsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshOverlayLayout()
        }
    }

    private val statsTicker = object : Runnable {
        override fun run() {
            tickCount++
            pollStatsAndRefresh()
            if (tickCount % 3 == 1) pollPingAsync()
            if (tickCount % 2 == 0) pollForegroundApp()
            handler.postDelayed(this, 1000L)
        }
    }

    private var serviceReady = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        CrashGuard.install(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (!startAsForeground()) {
            Prefs.setServiceEnabled(this, false)
            stopSelf()
            return
        }
        serviceReady = true

        val filter = IntentFilter(Prefs.ACTION_PREFS_CHANGED)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(prefsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(prefsReceiver, filter)
            }
            prefsRegistered = true
        } catch (_: Throwable) {
        }

        Root.checkRootAsync { ok ->
            hasRootCached = ok
            if (ok && Prefs.isAdvEnabled(this, "thermal", true)) {
                Root.bbctl("set thermal_limit ${Prefs.getThermalLimit(this)}")
                Root.bbctl("set thermal 1")
            }
        }

        handler.post(statsTicker)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!serviceReady) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent == null && !Prefs.isServiceEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            Prefs.setServiceEnabled(this, false)
            Toast.makeText(this, "Izin tampil di atas aplikasi belum aktif", Toast.LENGTH_SHORT).show()
            stopSelf()
            return START_NOT_STICKY
        }
        refreshOverlayLayout()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceReady = false
        handler.removeCallbacksAndMessages(null)
        try { Choreographer.getInstance().removeFrameCallback(frameCallback) } catch (_: Throwable) {}
        try { netExec.shutdownNow() } catch (_: Throwable) {}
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
    }

    private fun startAsForeground(): Boolean {
        return try {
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
                .setSmallIcon(R.drawable.ic_stat_banana)
                .setContentIntent(pi)
                .setOngoing(true)
                .build()

            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(1, notif)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).roundToInt()
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun rounded(color: Int, radiusPx: Float, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
    }

    private fun cardBg(s: Float, radiusDp: Float = 11f, color: Int = cardColor, stroke: Int = cardBorderColor): GradientDrawable {
        return rounded(color, dp(radiusDp * s).toFloat(), stroke, dp(1f).coerceAtLeast(1))
    }

    private val baseW = 276f
    private val baseH = 204f

    private fun computePanelScale(): Float {
        val dm = resources.displayMetrics
        val requested = Prefs.getSize(this) / 100f
        val fitW = (dm.widthPixels - dp(28)) / dp(baseW).toFloat()
        val fitH = (dm.heightPixels - dp(24)) / dp(baseH).toFloat()
        val maxFit = min(fitW, fitH).coerceAtLeast(0.65f)
        return min(requested, maxFit)
    }

    private fun resolveTopY(elementHeight: Int): Int {
        val dm = resources.displayMetrics
        val pad = dp(12)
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

    private fun shouldShowHandle(): Boolean {
        return !panelOpen && (Prefs.isAlwaysShow(this) || inGame)
    }

    private fun updateHandleVisibility() {
        handleView?.visibility = if (shouldShowHandle()) View.VISIBLE else View.GONE
    }

    private fun setHandleMinimized(minimized: Boolean, animate: Boolean) {
        handleMinimized = minimized
        val full = handleFullPill ?: return
        val slim = handleSlimBar ?: return
        val isLeft = Prefs.getSide(this) == "kiri"
        val offscreenX = dp(if (isLeft) -26 else 26).toFloat()

        full.animate().cancel()
        slim.animate().cancel()

        val targetFullX = if (minimized) offscreenX else 0f
        val targetFullAlpha = if (minimized) 0f else 1f
        val targetSlimAlpha = if (minimized) 0.9f else 0f

        if (animate) {
            full.animate()
                .translationX(targetFullX)
                .alpha(targetFullAlpha)
                .setDuration(240L)
                .setInterpolator(DecelerateInterpolator())
                .start()
            slim.animate()
                .alpha(targetSlimAlpha)
                .setDuration(240L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            full.translationX = targetFullX
            full.alpha = targetFullAlpha
            slim.alpha = targetSlimAlpha
        }
    }

    private fun scheduleHandleMinimize(delayMs: Long = 3200L) {
        handler.removeCallbacks(handleMinimizeRunnable)
        if (!panelOpen && shouldShowHandle()) {
            handler.postDelayed(handleMinimizeRunnable, delayMs)
        }
    }

    private fun createEdgeHandle() {
        val isLeft = Prefs.getSide(this) == "kiri"
        val alphaPct = ((Prefs.getAlpha(this) / 100f) * 0.85f).coerceIn(0.45f, 0.92f)
        val bgAlpha = (alphaPct * 255).toInt()
        val handleBg = (bgAlpha shl 24) or (bgColor and 0x00FFFFFF)
        val hPx = dp(48)
        val wPx = dp(24)

        val root = FrameLayout(this).apply {
            clipChildren = true
            clipToPadding = true
        }

        val fullPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            elevation = dp(4).toFloat()
            background = GradientDrawable().apply {
                setColor(handleBg)
                setStroke(dp(1).coerceAtLeast(1), borderColor)
                val r = dp(11).toFloat()
                cornerRadii = if (isLeft) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            }
            addView(BananaLogoView(context), LinearLayout.LayoutParams(dp(15), dp(15)))
        }

        val slimAlpha = (((Prefs.getAlpha(this) / 100f) * 0.58f).coerceIn(0.32f, 0.68f) * 255).toInt()
        val slimBg = (slimAlpha shl 24) or (bgColor and 0x00FFFFFF)
        val slimStroke = ((0x88 shl 24) or (Prefs.getAccent(this) and 0x00FFFFFF))
        val slimBar = View(this).apply {
            alpha = 0f
            elevation = dp(2).toFloat()
            background = GradientDrawable().apply {
                setColor(slimBg)
                setStroke(dp(1).coerceAtLeast(1), slimStroke)
                val r = dp(4).toFloat()
                cornerRadii = if (isLeft) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            }
        }

        root.addView(slimBar, FrameLayout.LayoutParams(dp(5), dp(44)).apply {
            gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
        })
        root.addView(fullPill, FrameLayout.LayoutParams(wPx, hPx))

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

        var downX = 0f
        var downY = 0f
        var origY = 0
        var movedY = false
        var swipedOpen = false
        root.setOnTouchListener { _, ev ->
            val dm = resources.displayMetrics
            val pad = dp(12)
            val maxTop = (dm.heightPixels - hPx - pad).coerceAtLeast(pad)
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    origY = lp.y
                    movedY = false
                    swipedOpen = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (swipedOpen) return@setOnTouchListener true
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    val inward = if (isLeft) dx > dp(10) else dx < -dp(10)
                    if (!movedY && inward && abs(dx) > abs(dy)) {
                        swipedOpen = true
                        handler.removeCallbacks(handleMinimizeRunnable)
                        togglePanel()
                        return@setOnTouchListener true
                    }
                    if (abs(dy) > dp(4)) {
                        if (!movedY) {
                            movedY = true
                            handler.removeCallbacks(handleMinimizeRunnable)
                            setHandleMinimized(false, animate = true)
                        }
                        lp.y = (origY + dy).toInt().coerceIn(pad, maxTop)
                        try { wm.updateViewLayout(root, lp) } catch (_: Throwable) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (swipedOpen) {
                        return@setOnTouchListener true
                    }
                    if (movedY) {
                        val ratio = if (maxTop > pad) (lp.y - pad).toFloat() / (maxTop - pad) else 0f
                        Prefs.setHandleYRatio(this@OverlayService, ratio)
                        scheduleHandleMinimize(3200L)
                    } else if (ev.actionMasked == MotionEvent.ACTION_UP) {
                        handler.removeCallbacks(handleMinimizeRunnable)
                        togglePanel()
                    }
                    true
                }
                else -> false
            }
        }

        if (!Settings.canDrawOverlays(this)) return
        handleView = root
        handleFullPill = fullPill
        handleSlimBar = slimBar
        handleLp = lp
        try {
            wm.addView(root, lp)
        } catch (t: Throwable) {
            handleView = null
            handleFullPill = null
            handleSlimBar = null
            handleLp = null
            Prefs.setServiceEnabled(this, false)
            Toast.makeText(this, "Gagal pasang overlay: aktifkan izin jendela mengambang", Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }
        updateHandleVisibility()
        setHandleMinimized(false, animate = false)
        scheduleHandleMinimize(3200L)
    }

    private fun createPill() {
        if (!Settings.canDrawOverlays(this)) return
        val tv = TextView(this).apply {
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFFBF6E8.toInt())
            background = rounded(0xCC3A2B16.toInt(), dp(14).toFloat(), Prefs.getAccent(this@OverlayService), dp(1))
            setPadding(dp(9), dp(4), dp(9), dp(4))
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(32)
            y = dp(14)
        }
        pillView = tv
        pillLp = lp
        try {
            wm.addView(tv, lp)
        } catch (_: Throwable) {
            pillView = null
            pillLp = null
            return
        }
        updatePillText()
    }

    private fun updatePillText() {
        val tv = pillView ?: return
        val enabled = Prefs.isAdvEnabled(this, "pill", true)
        val show = enabled && !panelOpen && (Prefs.isAlwaysShow(this) || inGame)
        tv.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            tv.background = rounded(0xCC3A2B16.toInt(), dp(14).toFloat(), Prefs.getAccent(this), dp(1))
            tv.text = "${statFps} FPS · ${statTemp}°C"
        }
    }

    private fun togglePanel() {
        if (panelOpen) closePanel() else openPanel()
    }

    private fun ensureActiveTabVisible() {
        if (activeTab != "side" && !Prefs.isTabVisible(this, activeTab)) {
            val first = listOf("booster", "music", "adv", "apps", "side").firstOrNull {
                it == "side" || Prefs.isTabVisible(this, it)
            } ?: "side"
            activeTab = first
        }
    }

    private fun openPanel() {
        if (panelOpen || !Settings.canDrawOverlays(this)) return
        panelOpen = true
        handler.removeCallbacks(handleMinimizeRunnable)
        editAppsMode = false
        addingAppsMode = false
        ensureActiveTabVisible()
        updateHandleVisibility()
        updatePillText()

        lastFrameWindowNs = 0L
        frameCounter = 0
        try {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            Choreographer.getInstance().postFrameCallback(frameCallback)
        } catch (_: Throwable) {
        }

        val scale = computePanelScale()
        val w = dp(baseW * scale)
        val h = dp(baseH * scale)
        val isLeft = Prefs.getSide(this) == "kiri"

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            alpha = 0f
            translationX = dp(if (isLeft) -16 else 16).toFloat()
        }

        val lp = WindowManager.LayoutParams(
            w + dp(20),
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
        try {
            wm.addView(container, lp)
        } catch (_: Throwable) {
            panelOpen = false
            panelView = null
            panelLp = null
            try { Choreographer.getInstance().removeFrameCallback(frameCallback) } catch (_: Throwable) {}
            updateHandleVisibility()
            updatePillText()
            Toast.makeText(this, "Tidak bisa menampilkan sidebar (cek izin overlay ROM)", Toast.LENGTH_SHORT).show()
            return
        }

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
        addingAppsMode = false
        editAppsMode = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)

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
                    updateHandleVisibility()
                    updatePillText()
                    setHandleMinimized(false, animate = false)
                    scheduleHandleMinimize(3200L)
                }
                .start()
        } else {
            updateHandleVisibility()
            updatePillText()
            setHandleMinimized(false, animate = false)
            scheduleHandleMinimize(3200L)
        }
    }

    private fun renderPanelContents(container: LinearLayout, s: Float) {
        container.removeAllViews()
        ensureActiveTabVisible()
        val isLeft = Prefs.getSide(this) == "kiri"
        val acc = Prefs.getAccent(this)
        val radius = dp((Prefs.getRadius(this).coerceAtLeast(8)) * 0.85f * s).toFloat()

        val panelCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            elevation = dp(6).toFloat()
            background = rounded(bgColor, radius, borderColor, dp(1).coerceAtLeast(1))
            setPadding(dp(7 * s), dp(7 * s), dp(7 * s), dp(7 * s))
        }

        // Left vertical tab rail with crisp Canvas icons
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val tabs = listOf("booster", "music", "adv", "apps", "side")
            .filter { it == "side" || Prefs.isTabVisible(this, it) }

        tabs.forEachIndexed { idx, id ->
            val on = id == activeTab
            val btn = FrameLayout(this).apply {
                background = rounded(if (on) acc else 0x00000000, dp(10 * s).toFloat())
                setOnClickListener {
                    activeTab = id
                    editAppsMode = false
                    addingAppsMode = false
                    renderPanelContents(container, s)
                }
                addView(
                    TabIconView(context, id, if (on) textColor else subColor),
                    FrameLayout.LayoutParams(dp(16 * s), dp(16 * s), Gravity.CENTER)
                )
            }
            rail.addView(btn, LinearLayout.LayoutParams(dp(32 * s), dp(34 * s)).apply {
                if (idx < tabs.lastIndex) bottomMargin = dp(4 * s)
            })
        }

        // Main column
        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6 * s), 0, 0, 0)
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
        val headerLogo = FrameLayout(this).apply {
            background = rounded(pillBgColor, dp(9 * s).toFloat())
            addView(BananaLogoView(context), FrameLayout.LayoutParams(dp(11 * s), dp(11 * s), Gravity.CENTER))
        }
        headerRow.addView(headerLogo, LinearLayout.LayoutParams(dp(18 * s), dp(18 * s)).apply { rightMargin = dp(5 * s) })

        headerRow.addView(TextView(this).apply {
            text = titleMap[activeTab] ?: "BANANA BOOSTER"
            textSize = 10.5f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            letterSpacing = 0.03f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val onRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(View(context).apply {
                background = rounded(greenDotColor, dp(3 * s).toFloat())
            }, LinearLayout.LayoutParams(dp(6 * s), dp(6 * s)).apply { rightMargin = dp(3 * s) })
            addView(TextView(context).apply {
                text = "ON"
                textSize = 9f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            })
        }
        headerRow.addView(onRow)
        mainCol.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(20 * s)).apply {
            bottomMargin = dp(4 * s)
        })

        val bodyW = dp(222 * s)
        val bodyH = dp(166 * s)
        val bodyWrap = FrameLayout(this)
        when (activeTab) {
            "booster" -> buildBoosterTab(bodyWrap, s, acc, container)
            "music" -> buildMusicTab(bodyWrap, s, acc, container)
            "adv" -> buildAdvTab(bodyWrap, s, acc, container)
            "apps" -> buildAppsTab(bodyWrap, s, acc, container)
            "side" -> buildSideTab(bodyWrap, s, acc, container)
        }
        mainCol.addView(bodyWrap, LinearLayout.LayoutParams(bodyW, bodyH))

        panelCard.addView(rail, LinearLayout.LayoutParams(dp(34 * s), ViewGroup.LayoutParams.MATCH_PARENT))
        panelCard.addView(mainCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))

        val collapseBtn = FrameLayout(this).apply {
            elevation = dp(4).toFloat()
            background = GradientDrawable().apply {
                setColor(cardColor)
                setStroke(dp(1).coerceAtLeast(1), borderColor)
                val r = dp(10).toFloat()
                cornerRadii = if (isLeft) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            }
            setOnClickListener { closePanel() }
            addView(
                ChevronView(context, if (isLeft) "left" else "right", textColor),
                FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER)
            )
        }

        val handleParams = LinearLayout.LayoutParams(dp(20), dp(48)).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        val cardParams = LinearLayout.LayoutParams(dp(baseW * s), dp(baseH * s))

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

        val avgFps = if (fpsHistory.isNotEmpty()) (fpsHistory.sum() / fpsHistory.size) else statFps
        val minFps = fpsHistory.minOrNull() ?: statFps

        // FPS card with live sparkline
        val fpsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(s, 12f)
            setPadding(dp(8 * s), dp(7 * s), dp(8 * s), dp(7 * s))

            addView(TextView(context).apply {
                text = "FPS · LIVE"
                textSize = 8.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(subColor)
            })
            addView(TextView(context).apply {
                text = statFps.toString()
                textSize = 30f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                includeFontPadding = false
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 0, 1f).apply {
                gravity = Gravity.CENTER_VERTICAL
            })
            addView(TextView(context).apply {
                text = "AVG $avgFps · MIN $minFps"
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(subColor)
                maxLines = 1
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(4 * s)
            })
            addView(
                SparklineView(context, fpsHistory.toList(), acc),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18 * s))
            )
        }
        top.addView(fpsCard, LinearLayout.LayoutParams(dp(92 * s), dp(122 * s)).apply { rightMargin = dp(6 * s) })

        // Right column: CPU/GPU + PING/SUHU
        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun makeBarRow(label: String, pct: Int, fillColor: Int): LinearLayout {
            val clamped = pct.coerceIn(0, 100)
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val hdr = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(TextView(context).apply {
                        text = label
                        textSize = 9f * s
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(subColor)
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(TextView(context).apply {
                        text = "$clamped%"
                        textSize = 11f * s
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(textColor)
                    })
                }
                addView(hdr, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(3 * s)
                })

                val track = FrameLayout(context).apply {
                    background = rounded(trackOffColor, dp(3 * s).toFloat())
                    val fillW = dp(104 * s) * clamped / 100
                    addView(View(context).apply {
                        background = rounded(fillColor, dp(3 * s).toFloat())
                    }, FrameLayout.LayoutParams(fillW.coerceAtLeast(dp(4 * s)), ViewGroup.LayoutParams.MATCH_PARENT))
                }
                addView(track, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5 * s)))
            }
        }

        val cpuCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(s, 12f)
            setPadding(dp(8 * s), dp(7 * s), dp(8 * s), dp(7 * s))
            gravity = Gravity.CENTER_VERTICAL
            addView(
                makeBarRow("CPU", statCpu, acc),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(7 * s)
                }
            )
            addView(makeBarRow("GPU", statGpu, greenDotColor))
        }
        rightCol.addView(cpuCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72 * s)).apply {
            bottomMargin = dp(6 * s)
        })

        val coolActive = Prefs.getCoolingUntil(this) > System.currentTimeMillis()
        val pingCol = when {
            statPing < 0 -> subColor
            statPing <= 45 -> greenColor
            statPing <= 90 -> orangeColor
            else -> redColor
        }
        val tempCol = if (coolActive) greenColor else if (statTemp < Prefs.getThermalLimit(this)) orangeColor else redColor

        val netRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = cardBg(s, 12f)
            setPadding(dp(7 * s), dp(4 * s), dp(7 * s), dp(4 * s))
            gravity = Gravity.CENTER_VERTICAL
        }
        netRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = "PING"
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(subColor)
            })
            addView(TextView(context).apply {
                text = if (statPing >= 0) "${statPing}ms" else "--"
                textSize = 13f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(pingCol)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        netRow.addView(View(this).apply {
            setBackgroundColor(chipColor)
        }, LinearLayout.LayoutParams(dp(1f).coerceAtLeast(1), dp(24 * s)).apply {
            leftMargin = dp(4 * s)
            rightMargin = dp(5 * s)
        })

        netRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(if (coolActive) 0x243E9B4F else 0x00000000, dp(7 * s).toFloat())
            setPadding(dp(4 * s), dp(2 * s), dp(4 * s), dp(2 * s))
            setOnClickListener {
                val now = System.currentTimeMillis()
                if (Prefs.getCoolingUntil(this@OverlayService) > now) {
                    Prefs.setCoolingUntil(this@OverlayService, 0L)
                    Root.bbctl("cool off")
                    Toast.makeText(this@OverlayService, "Pendinginan dimatikan", Toast.LENGTH_SHORT).show()
                } else {
                    Prefs.setCoolingUntil(this@OverlayService, now + 120_000L)
                    Root.bbctl("cool on")
                    Toast.makeText(this@OverlayService, "Pendinginan aktif 2 menit", Toast.LENGTH_SHORT).show()
                }
                sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                renderPanelContents(panelRoot, s)
            }
            addView(TextView(context).apply {
                text = if (coolActive) "ADEM ❄" else "SUHU"
                textSize = 8f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (coolActive) greenColor else subColor)
                maxLines = 1
            })
            addView(TextView(context).apply {
                text = "${statTemp}°C"
                textSize = 13f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(tempCol)
                maxLines = 1
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        rightCol.addView(netRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44 * s)))
        top.addView(rightCol, LinearLayout.LayoutParams(0, dp(122 * s), 1f))
        root.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(122 * s)))

        // Bottom mode chips + BOOST
        val bot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6 * s), 0, 0)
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
                textSize = 8.5f * s
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(if (on) textColor else subColor)
                background = rounded(if (on) acc else chipColor, dp(10 * s).toFloat())
                setOnClickListener {
                    Prefs.setMode(this@OverlayService, id)
                    Root.bbctl("profile $id")
                    sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                    renderPanelContents(panelRoot, s)
                }
            }, LinearLayout.LayoutParams(0, dp(38 * s), wt).apply { rightMargin = dp(4 * s) })
        }

        bot.addView(TextView(this).apply {
            text = "BOOST"
            textSize = 10.5f * s
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = rounded(acc, dp(10 * s).toFloat())
            setOnClickListener {
                Root.bbctl("profile ${Prefs.getMode(this@OverlayService)}")
                Root.bbctl("clearram")
                Toast.makeText(this@OverlayService, "Boost & bersihkan RAM!", Toast.LENGTH_SHORT).show()
                if (Prefs.isAutoCollapse(this@OverlayService)) closePanel()
            }
        }, LinearLayout.LayoutParams(dp(56 * s), dp(38 * s)))

        root.addView(bot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44 * s)))
        parent.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun buildMusicTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(s, 12f)
            setPadding(dp(10 * s), dp(9 * s), dp(10 * s), dp(9 * s))
        }

        val controller = findActiveMediaController()
        val meta = controller?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Tidak ada pemutar aktif"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Putar lagu di app favoritmu"
        val isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
        val dur = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 } ?: 100_000L)
            .coerceIn(1000L, Int.MAX_VALUE.toLong())
        val pos = controller?.playbackState?.position?.coerceIn(0L, dur) ?: 0L
        musicTrackKey = "$title|$artist|$dur"
        musicPlayingState = isPlaying

        // Top: Vinyl Disc + Title/Artist + Animated EQ bars
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(
            VinylDiscView(this, acc, isPlaying),
            LinearLayout.LayoutParams(dp(54 * s), dp(54 * s)).apply { rightMargin = dp(10 * s) }
        )

        val infoCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        infoCol.addView(TextView(this).apply {
            text = title
            textSize = 12f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        infoCol.addView(TextView(this).apply {
            text = artist
            textSize = 10f * s
            setTextColor(subColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(5 * s)
        })

        // 7-bar EQ visualizer
        val eqRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        val baseHeights = if (isPlaying) listOf(6, 13, 9, 15, 7, 12, 8) else listOf(3, 4, 3, 4, 3, 4, 3)
        baseHeights.forEachIndexed { idx, h ->
            val mod = if (isPlaying) ((h + (tickCount * (idx + 2)) % 9).coerceIn(4, 15)) else h
            eqRow.addView(View(this).apply {
                background = rounded(acc, dp(2 * s).toFloat())
                alpha = 0.88f
            }, LinearLayout.LayoutParams(0, dp(mod * s), 1f).apply {
                if (idx < baseHeights.lastIndex) rightMargin = dp(2 * s)
            })
        }
        infoCol.addView(eqRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(16 * s)))
        topRow.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8 * s)
        })

        // Custom accent SeekBar + time labels
        val trackBg = rounded(trackOffColor, dp(3 * s).toFloat())
        val progressFill = ClipDrawable(rounded(acc, dp(3 * s).toFloat()), Gravity.START, ClipDrawable.HORIZONTAL)
        val layerDrawable = LayerDrawable(arrayOf(trackBg, progressFill)).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
        val thumbDot = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(acc)
            setStroke(dp(1.5f), textColor)
            setSize(dp(12 * s), dp(12 * s))
        }

        val posTv = TextView(this).apply {
            text = formatTime(pos)
            textSize = 9.5f * s
            setTextColor(subColor)
        }
        musicPosTv = posTv

        val seek = SeekBar(this).apply {
            max = dur.toInt()
            progress = pos.toInt()
            progressDrawable = layerDrawable
            thumb = thumbDot
            setPadding(dp(4 * s), dp(2 * s), dp(4 * s), dp(2 * s))
            splitTrack = false
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) posTv.text = formatTime(p.toLong())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    musicSeeking = true
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    musicSeeking = false
                    sb?.let { controller?.transportControls?.seekTo(it.progress.toLong()) }
                }
            })
        }
        musicSeekBar = seek
        card.addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(20 * s)))

        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(posTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = if (meta != null) formatTime(dur) else "0:00"
                textSize = 9.5f * s
                setTextColor(subColor)
            })
        }
        card.addView(timeRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8 * s)
        })

        // Controls row with crisp vector MediaActionIconView
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val prevBtn = FrameLayout(this).apply {
            setOnClickListener {
                controller?.transportControls?.skipToPrevious()
                handler.postDelayed({ if (panelOpen && activeTab == "music") renderPanelContents(panelRoot, s) }, 250L)
            }
            addView(MediaActionIconView(context, "prev", textColor), FrameLayout.LayoutParams(dp(18 * s), dp(18 * s), Gravity.CENTER))
        }
        val playBtn = FrameLayout(this).apply {
            background = rounded(acc, dp(18 * s).toFloat())
            setOnClickListener {
                if (controller == null) {
                    Toast.makeText(this@OverlayService, "Belum ada pemutar musik aktif", Toast.LENGTH_SHORT).show()
                } else {
                    if (isPlaying) controller.transportControls.pause()
                    else controller.transportControls.play()
                    handler.postDelayed({ if (panelOpen && activeTab == "music") renderPanelContents(panelRoot, s) }, 220L)
                }
            }
            addView(
                MediaActionIconView(context, if (isPlaying) "pause" else "play", textColor),
                FrameLayout.LayoutParams(dp(18 * s), dp(18 * s), Gravity.CENTER)
            )
        }
        val nextBtn = FrameLayout(this).apply {
            setOnClickListener {
                controller?.transportControls?.skipToNext()
                handler.postDelayed({ if (panelOpen && activeTab == "music") renderPanelContents(panelRoot, s) }, 250L)
            }
            addView(MediaActionIconView(context, "next", textColor), FrameLayout.LayoutParams(dp(18 * s), dp(18 * s), Gravity.CENTER))
        }

        controls.addView(prevBtn, LinearLayout.LayoutParams(dp(34 * s), dp(32 * s)))
        controls.addView(playBtn, LinearLayout.LayoutParams(dp(36 * s), dp(36 * s)).apply {
            leftMargin = dp(14 * s)
            rightMargin = dp(14 * s)
        })
        controls.addView(nextBtn, LinearLayout.LayoutParams(dp(34 * s), dp(32 * s)))

        card.addView(controls)
        parent.addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun findActiveMediaController(): MediaController? {
        return try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
            val comp = ComponentName(this, MediaListenerService::class.java)
            val sessions = msm.getActiveSessions(comp)
            sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildPillSwitch(s: Float, on: Boolean, acc: Int): FrameLayout {
        return FrameLayout(this).apply {
            background = rounded(if (on) acc else borderColor, dp(10 * s).toFloat())
            setPadding(dp(3 * s), dp(3 * s), dp(3 * s), dp(3 * s))
            val thumb = View(context).apply {
                background = rounded(0xFFFFFFFF.toInt(), dp(7 * s).toFloat())
                elevation = dp(1).toFloat()
            }
            addView(thumb, FrameLayout.LayoutParams(dp(13 * s), dp(13 * s), if (on) Gravity.END else Gravity.START))
        }
    }

    private fun buildAdvTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val thermalLimit = Prefs.getThermalLimit(this)
        val rows = listOf(
            Triple("thermal", "Thermal+", "Limit ${thermalLimit}°C · Cegah frame drop"),
            Triple("pill", "Pill FPS & Suhu", "Info kecil FPS & suhu di atas layar"),
            Triple("dnd", "Jangan Ganggu", "Senyapkan notif pas lagi main"),
            Triple("net", "Prioritas Jaringan", "Fokusin koneksi Wi-Fi buat game"),
            Triple("ram", "Auto Bersihkan RAM", "Bersihin memori otomatis pas masuk game"),
            Triple("gesture", "Kunci Gestur", "Blokir geser tepi layar biar nggak kepencet keluar")
        )
        rows.forEach { (key, title, desc) ->
            val on = Prefs.isAdvEnabled(this, key, key == "thermal" || key == "pill")
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg(s, 11f)
                setPadding(dp(9 * s), dp(5 * s), dp(9 * s), dp(5 * s))
                setOnClickListener {
                    val next = !on
                    val needsRoot = key in setOf("thermal", "dnd", "net", "gesture")
                    if (needsRoot && !hasRootCached) {
                        Root.checkRootAsync { ok ->
                            hasRootCached = ok
                            if (!ok) {
                                handler.post {
                                    Toast.makeText(
                                        this@OverlayService,
                                        "Aktifkan Superuser di KernelSU Manager agar fitur ini bekerja",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    }
                    Prefs.setAdvEnabled(this@OverlayService, key, next)
                    if (key == "thermal") {
                        thermalSafetyThrottled = false
                        Root.bbctl("set thermal_limit ${Prefs.getThermalLimit(this@OverlayService)}")
                    }
                    Root.bbctl("set $key ${if (next) 1 else 0}")
                    if (key == "gesture" && next) {
                        Toast.makeText(this@OverlayService, "Kunci Gestur aktif: geser tepi dikunci", Toast.LENGTH_SHORT).show()
                    }
                    updatePillText()
                    sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                    renderPanelContents(panelRoot, s)
                }
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 10.5f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                })
                if (key == "pill" && on) {
                    val previewPill = TextView(context).apply {
                        text = "$statFps FPS  ${statTemp}°C"
                        textSize = 8.5f * s
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(acc)
                        background = rounded(textColor, dp(8 * s).toFloat())
                        setPadding(dp(6 * s), dp(1 * s), dp(6 * s), dp(1 * s))
                    }
                    addView(previewPill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = dp(2 * s)
                    })
                } else {
                    addView(TextView(context).apply {
                        text = if (key == "thermal" && !on) "Naikkan limit throttling suhu" else desc
                        textSize = 8.5f * s
                        setTextColor(subColor)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                    })
                }
            }
            topRow.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(6 * s)
            })
            topRow.addView(buildPillSwitch(s, on, acc), LinearLayout.LayoutParams(dp(32 * s), dp(19 * s)))
            card.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(37 * s)))

            if (key == "thermal") {
                val limitRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(3 * s), 0, 0)
                }
                limitRow.addView(TextView(this).apply {
                    text = "Limit Thermal+"
                    textSize = 8.8f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(subColor)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                fun updateThermalLimit(delta: Int) {
                    val nextLimit = (Prefs.getThermalLimit(this@OverlayService) + delta).coerceIn(55, 100)
                    Prefs.setThermalLimit(this@OverlayService, nextLimit)
                    Prefs.setAdvEnabled(this@OverlayService, "thermal", true)
                    thermalSafetyThrottled = false
                    Root.bbctl("set thermal_limit $nextLimit")
                    Root.bbctl("set thermal 1")
                    sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                    renderPanelContents(panelRoot, s)
                }

                limitRow.addView(TextView(this).apply {
                    text = "−"
                    textSize = 11f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    gravity = Gravity.CENTER
                    background = rounded(trackOffColor, dp(6 * s).toFloat())
                    setOnClickListener { updateThermalLimit(-5) }
                }, LinearLayout.LayoutParams(dp(22 * s), dp(20 * s)))

                limitRow.addView(TextView(this).apply {
                    text = "${thermalLimit}°C"
                    textSize = 9.5f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(if (on) textColor else subColor)
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(dp(38 * s), ViewGroup.LayoutParams.WRAP_CONTENT))

                limitRow.addView(TextView(this).apply {
                    text = "+"
                    textSize = 11f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    gravity = Gravity.CENTER
                    background = rounded(acc, dp(6 * s).toFloat())
                    setOnClickListener { updateThermalLimit(5) }
                }, LinearLayout.LayoutParams(dp(22 * s), dp(20 * s)))

                card.addView(limitRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(25 * s)))
            }

            col.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (key == "thermal") 74 * s else 48 * s)).apply {
                bottomMargin = dp(5 * s)
            })
        }
        scroll.addView(col)
        parent.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun resolveAppMeta(id: String): Triple<String, Drawable?, String?> {
        return try {
            val ai = packageManager.getApplicationInfo(id, 0)
            val lbl = packageManager.getApplicationLabel(ai).toString()
            val ico = packageManager.getApplicationIcon(ai)
            Triple(lbl, ico, null)
        } catch (_: Throwable) {
            Triple(id.substringAfterLast('.'), null, "apps")
        }
    }

    private fun buildAppsTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        if (addingAppsMode) {
            // Quick inline picker inside sidebar
            val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val current = Prefs.getFloatApps(this).toMutableList()
            val pm = packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val pool = try {
                pm.queryIntentActivities(launcher, 0)
                    .mapNotNull { it.activityInfo?.packageName }
                    .distinct()
                    .filter { it != packageName }
                    .sortedBy { resolveAppMeta(it).first.lowercase() }
            } catch (_: Throwable) {
                emptyList()
            }

            pool.forEach { id ->
                val (label, icon, builtIn) = resolveAppMeta(id)
                val on = current.contains(id)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = cardBg(s, 10f, if (on) 0xFFFFF5D6.toInt() else cardColor, if (on) acc else cardBorderColor)
                    setPadding(dp(7 * s), dp(5 * s), dp(7 * s), dp(5 * s))
                    setOnClickListener {
                        if (on) current.remove(id) else current.add(id)
                        Prefs.setFloatApps(this@OverlayService, current)
                        sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                        renderPanelContents(panelRoot, s)
                    }
                }
                if (icon != null) {
                    row.addView(ImageView(this).apply {
                        setImageDrawable(icon)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }, LinearLayout.LayoutParams(dp(20 * s), dp(20 * s)).apply { rightMargin = dp(7 * s) })
                } else {
                    row.addView(ModeIconView(this, builtIn ?: "apps", textColor), LinearLayout.LayoutParams(dp(18 * s), dp(18 * s)).apply {
                        rightMargin = dp(8 * s)
                    })
                }
                row.addView(TextView(this).apply {
                    text = label
                    textSize = 9.5f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(TextView(this).apply {
                    text = if (on) "✓" else "+"
                    textSize = 11f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    gravity = Gravity.CENTER
                    background = rounded(if (on) acc else chipColor, dp(6 * s).toFloat())
                }, LinearLayout.LayoutParams(dp(20 * s), dp(20 * s)))
                listCol.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32 * s)).apply {
                    bottomMargin = dp(4 * s)
                })
            }
            scroll.addView(listCol)
            wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

            val doneBtn = TextView(this).apply {
                text = "Selesai"
                textSize = 9.5f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(acc, dp(8 * s).toFloat())
                setOnClickListener {
                    addingAppsMode = false
                    renderPanelContents(panelRoot, s)
                }
            }
            wrap.addView(doneBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(26 * s)).apply {
                topMargin = dp(5 * s)
            })
            parent.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            return
        }

        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val grid = GridLayout(this).apply { columnCount = 3 }
        val apps = Prefs.getFloatApps(this)

        apps.forEach { id ->
            val (label, icon, builtIn) = resolveAppMeta(id)

            val tileBox = FrameLayout(this).apply {
                background = cardBg(s, 11f, cardColor, cardBorderColor)
                setOnClickListener {
                    if (editAppsMode) {
                        val next = Prefs.getFloatApps(this@OverlayService).filter { it != id }
                        Prefs.setFloatApps(this@OverlayService, next)
                        sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
                        renderPanelContents(panelRoot, s)
                    } else {
                        launchAospFloatingApp(id)
                        closePanel()
                    }
                }
            }

            val tileInner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4 * s), dp(6 * s), dp(4 * s), dp(5 * s))
            }

            if (icon != null) {
                tileInner.addView(ImageView(this).apply {
                    setImageDrawable(icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(28 * s), dp(28 * s)).apply { bottomMargin = dp(4 * s) })
            } else {
                val badge = FrameLayout(this).apply {
                    background = rounded(chipColor, dp(9 * s).toFloat())
                    addView(
                        ModeIconView(context, builtIn ?: "apps", textColor),
                        FrameLayout.LayoutParams(dp(16 * s), dp(16 * s), Gravity.CENTER)
                    )
                }
                tileInner.addView(badge, LinearLayout.LayoutParams(dp(28 * s), dp(28 * s)).apply { bottomMargin = dp(4 * s) })
            }

            tileInner.addView(TextView(this).apply {
                text = label
                textSize = 9f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(subColor)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
            })
            tileBox.addView(tileInner, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

            if (editAppsMode) {
                tileBox.addView(TextView(this).apply {
                    text = "×"
                    textSize = 10f * s
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(0xFFFFFFFF.toInt())
                    gravity = Gravity.CENTER
                    background = rounded(redColor, dp(7 * s).toFloat())
                }, FrameLayout.LayoutParams(dp(14 * s), dp(14 * s), Gravity.TOP or Gravity.END).apply {
                    topMargin = dp(3 * s)
                    rightMargin = dp(3 * s)
                })
            }

            val gp = GridLayout.LayoutParams().apply {
                width = dp(68 * s)
                height = dp(64 * s)
                setMargins(0, 0, dp(4 * s), dp(5 * s))
            }
            grid.addView(tileBox, gp)
        }
        scroll.addView(grid)
        wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom bar: + Tambah | Edit (matching SidebarOverlay.tsx)
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(5 * s), 0, 0)
        }
        bar.addView(TextView(this).apply {
            text = "+ Tambah"
            textSize = 9f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = cardBg(s, 9f)
            setOnClickListener {
                addingAppsMode = true
                editAppsMode = false
                renderPanelContents(panelRoot, s)
            }
        }, LinearLayout.LayoutParams(0, dp(26 * s), 1f).apply { rightMargin = dp(5 * s) })

        bar.addView(TextView(this).apply {
            text = if (editAppsMode) "Selesai" else "Edit"
            textSize = 9f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (editAppsMode) textColor else subColor)
            gravity = Gravity.CENTER
            background = rounded(if (editAppsMode) acc else chipColor, dp(9 * s).toFloat())
            setOnClickListener {
                editAppsMode = !editAppsMode
                renderPanelContents(panelRoot, s)
            }
        }, LinearLayout.LayoutParams(dp(64 * s), dp(26 * s)))

        wrap.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(31 * s)))
        parent.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun buildSideTab(parent: FrameLayout, s: Float, acc: Int, panelRoot: LinearLayout) {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun applySideChange() {
            sendBroadcast(Intent(Prefs.ACTION_PREFS_CHANGED).setPackage(packageName))
            refreshOverlayLayout()
            renderPanelContents(panelRoot, s)
        }

        fun baseRow(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(s, 11f)
            setPadding(dp(9 * s), 0, dp(9 * s), 0)
        }

        fun optChip(label: String, on: Boolean, onClick: () -> Unit): TextView = TextView(this).apply {
            text = label
            textSize = 8.2f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (on) textColor else subColor)
            gravity = Gravity.CENTER
            background = rounded(if (on) acc else chipColor, dp(7 * s).toFloat())
            setPadding(dp(6 * s), dp(4 * s), dp(6 * s), dp(4 * s))
            setOnClickListener {
                onClick()
                applySideChange()
            }
        }

        fun addOptRow(label: String, opts: List<Triple<String, Boolean, () -> Unit>>) {
            val row = baseRow()
            row.addView(TextView(this).apply {
                text = label
                textSize = 10f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            opts.forEachIndexed { idx, (txt, on, fn) ->
                row.addView(optChip(txt, on, fn), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(23 * s)).apply {
                    if (idx > 0) leftMargin = dp(3 * s)
                })
            }
            col.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(35 * s)).apply {
                bottomMargin = dp(5 * s)
            })
        }

        fun addStepperRow(label: String, valStr: String, onDec: () -> Unit, onInc: () -> Unit) {
            val row = baseRow()
            row.addView(TextView(this).apply {
                text = label
                textSize = 10f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            row.addView(TextView(this).apply {
                text = "−"
                textSize = 12f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(trackOffColor, dp(7 * s).toFloat())
                setOnClickListener { onDec(); applySideChange() }
            }, LinearLayout.LayoutParams(dp(22 * s), dp(22 * s)))

            row.addView(TextView(this).apply {
                text = valStr
                textSize = 10f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(40 * s), ViewGroup.LayoutParams.WRAP_CONTENT))

            row.addView(TextView(this).apply {
                text = "+"
                textSize = 12f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = rounded(trackOffColor, dp(7 * s).toFloat())
                setOnClickListener { onInc(); applySideChange() }
            }, LinearLayout.LayoutParams(dp(22 * s), dp(22 * s)))

            col.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(35 * s)).apply {
                bottomMargin = dp(5 * s)
            })
        }

        fun addSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
            val row = baseRow().apply {
                setOnClickListener { onToggle(); applySideChange() }
            }
            row.addView(TextView(this).apply {
                text = label
                textSize = 10f * s
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(buildPillSwitch(s, checked, acc), LinearLayout.LayoutParams(dp(32 * s), dp(19 * s)))
            col.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(35 * s)).apply {
                bottomMargin = dp(5 * s)
            })
        }

        val side = Prefs.getSide(this)
        addOptRow("Posisi", listOf(
            Triple("KIRI", side == "kiri") { Prefs.setSide(this, "kiri") },
            Triple("KANAN", side == "kanan") { Prefs.setSide(this, "kanan") }
        ))

        val yPreset = Prefs.getYPreset(this)
        val hasCustomY = Prefs.getHandleYRatio(this) != null
        addOptRow("Letak", listOf(
            Triple("ATAS", !hasCustomY && yPreset == 0) { Prefs.setYPreset(this, 0) },
            Triple("TENGAH", !hasCustomY && yPreset == 1) { Prefs.setYPreset(this, 1) },
            Triple("BAWAH", !hasCustomY && yPreset == 2) { Prefs.setYPreset(this, 2) }
        ))

        val alpha = Prefs.getAlpha(this)
        addStepperRow("Transparan", "$alpha%", { Prefs.setAlpha(this, alpha - 10) }, { Prefs.setAlpha(this, alpha + 10) })

        val size = Prefs.getSize(this)
        addStepperRow("Ukuran", "$size%", { Prefs.setSize(this, size - 10) }, { Prefs.setSize(this, size + 10) })

        val rad = Prefs.getRadius(this)
        addStepperRow("Sudut", "${rad}dp", { Prefs.setRadius(this, rad - 4) }, { Prefs.setRadius(this, rad + 4) })

        val th = Prefs.getThermalLimit(this)
        addStepperRow("Batas Panas", "${th}°C", {
            val v = (th - 5).coerceIn(55, 100)
            Prefs.setThermalLimit(this, v)
            Root.bbctl("set thermal_limit $v")
        }, {
            val v = (th + 5).coerceIn(55, 100)
            Prefs.setThermalLimit(this, v)
            Root.bbctl("set thermal_limit $v")
        })

        // Aksen color swatches
        val swRow = baseRow()
        swRow.addView(TextView(this).apply {
            text = "Aksen"
            textSize = 10f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        swatches.forEach { c ->
            val on = c == acc
            val wrap = FrameLayout(this).apply {
                background = if (on) rounded(bgColor, dp(9 * s).toFloat(), textColor, dp(1.5f).coerceAtLeast(1)) else null
                setPadding(dp(2 * s), dp(2 * s), dp(2 * s), dp(2 * s))
                setOnClickListener {
                    Prefs.setAccent(this@OverlayService, c)
                    applySideChange()
                }
                addView(View(context).apply {
                    background = rounded(c, dp(7 * s).toFloat())
                }, FrameLayout.LayoutParams(dp(14 * s), dp(14 * s), Gravity.CENTER))
            }
            swRow.addView(wrap, LinearLayout.LayoutParams(dp(18 * s), dp(18 * s)).apply { leftMargin = dp(4 * s) })
        }
        col.addView(swRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(35 * s)).apply {
            bottomMargin = dp(5 * s)
        })

        // Tab toggles
        addOptRow("Tab", listOf(
            Triple("BOOST", Prefs.isTabVisible(this, "booster")) { Prefs.setTabVisible(this, "booster", !Prefs.isTabVisible(this, "booster")) },
            Triple("MUSIK", Prefs.isTabVisible(this, "music")) { Prefs.setTabVisible(this, "music", !Prefs.isTabVisible(this, "music")) },
            Triple("ADV", Prefs.isTabVisible(this, "adv")) { Prefs.setTabVisible(this, "adv", !Prefs.isTabVisible(this, "adv")) },
            Triple("APP", Prefs.isTabVisible(this, "apps")) { Prefs.setTabVisible(this, "apps", !Prefs.isTabVisible(this, "apps")) }
        ))

        addSwitchRow("Tutup Otomatis", Prefs.isAutoCollapse(this)) {
            Prefs.setAutoCollapse(this, !Prefs.isAutoCollapse(this))
        }
        addSwitchRow("Selalu Muncul", Prefs.isAlwaysShow(this)) {
            Prefs.setAlwaysShow(this, !Prefs.isAlwaysShow(this))
        }

        // Reset button
        col.addView(TextView(this).apply {
            text = "RESET KE AWAL"
            textSize = 10f * s
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(orangeColor)
            gravity = Gravity.CENTER
            background = rounded(0x00000000, dp(11 * s).toFloat(), borderColor, dp(1.5f).coerceAtLeast(1))
            setOnClickListener {
                Prefs.resetSidebarDefaults(this@OverlayService)
                applySideChange()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34 * s)).apply {
            bottomMargin = dp(2 * s)
        })

        scroll.addView(col)
        parent.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun computeAospFreeformBounds(): Rect {
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val isLandscape = w > h
        val winW = if (isLandscape) {
            (w * 0.44f).roundToInt().coerceIn(dp(280), (w - dp(48)).coerceAtLeast(dp(280)))
        } else {
            (w * 0.84f).roundToInt().coerceIn(dp(240), (w - dp(32)).coerceAtLeast(dp(240)))
        }
        val winH = if (isLandscape) {
            (h * 0.78f).roundToInt().coerceIn(dp(220), (h - dp(36)).coerceAtLeast(dp(220)))
        } else {
            (h * 0.54f).roundToInt().coerceIn(dp(260), (h - dp(80)).coerceAtLeast(dp(260)))
        }
        val left = ((w - winW) / 2).coerceAtLeast(0)
        val top = ((h - winH) / 2).coerceAtLeast(0)
        return Rect(left, top, left + winW, top + winH)
    }

    private fun launchAospFloatingApp(pkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        val rawComp = launchIntent?.component?.flattenToShortString() ?: "-"
        val safeComp = "'" + rawComp.replace("'", "'\\''") + "'"
        val safePkg = "'" + pkg.replace("'", "'\\''") + "'"
        val bounds = computeAospFreeformBounds()

        Root.bbctl("float $safePkg $safeComp ${bounds.left} ${bounds.top} ${bounds.right} ${bounds.bottom}") { out ->
            if (!out.contains("OK")) {
                handler.post {
                    launchAospFreeformDirect(pkg, launchIntent, bounds)
                }
            }
        }
    }

    private fun launchAospFreeformDirect(pkg: String, baseIntent: Intent?, bounds: Rect) {
        val intent = (baseIntent?.let { Intent(it) } ?: packageManager.getLaunchIntentForPackage(pkg)) ?: run {
            Toast.makeText(this, "App tidak ditemukan: $pkg", Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        try {
            val opts = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                opts.setLaunchBounds(bounds)
            }
            try {
                val m = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                m.invoke(opts, 5) // WindowConfiguration.WINDOWING_MODE_FREEFORM
            } catch (_: Throwable) {
            }
            startActivity(intent, opts.toBundle())
        } catch (_: Throwable) {
            try {
                startActivity(intent)
            } catch (_: Throwable) {
                Toast.makeText(this, "Gagal membuka floating window", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pollPingAsync() {
        if (netExec.isShutdown) return
        try {
            netExec.execute {
                val measured = try {
                    val t0 = System.nanoTime()
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress("1.1.1.1", 53), 900)
                    }
                    ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceIn(2, 999)
                } catch (_: Throwable) {
                    -1
                }
                handler.post { statPing = measured }
            }
        } catch (_: Throwable) {
        }
    }

    private fun pollForegroundApp() {
        Root.bbctl("fg") { out ->
            val pkg = out.trim()
            if (pkg.isEmpty() || pkg == lastFgPkg) return@bbctl
            lastFgPkg = pkg
            val games = Prefs.getGames(this)
            val nowInGame = games.contains(pkg)
            if (nowInGame != inGame) {
                inGame = nowInGame
                if (inGame) {
                    Root.bbctl("game start ${Prefs.getMode(this)}")
                    if (Prefs.isAdvEnabled(this, "thermal", true) && !thermalSafetyThrottled) {
                        Root.bbctl("set thermal_limit ${Prefs.getThermalLimit(this)}")
                        Root.bbctl("set thermal 1")
                    }
                    if (Prefs.isAdvEnabled(this, "ram", false)) {
                        Root.bbctl("clearram")
                    }
                } else {
                    Root.bbctl("game stop")
                }
                handler.post {
                    updateHandleVisibility()
                    updatePillText()
                    if (inGame && !panelOpen) {
                        setHandleMinimized(false, animate = false)
                        scheduleHandleMinimize(3200L)
                    }
                }
            }
        }
    }

    private fun getRefreshRateFallback(): Int {
        return try {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val d = dm.getDisplay(Display.DEFAULT_DISPLAY)
            (d?.refreshRate ?: 60f).roundToInt().coerceIn(30, 144)
        } catch (_: Throwable) {
            60
        }
    }

    private fun pollStatsAndRefresh() {
        Root.bbctl("stats") { out ->
            var parsedCpu: Int? = null
            var parsedGpu: Int? = null
            var parsedTemp: Int? = null
            var probedFps = 0
            val parts = out.trim().split(' ')
            parts.forEach { kv ->
                val eq = kv.indexOf('=')
                if (eq > 0) {
                    val k = kv.substring(0, eq)
                    val v = kv.substring(eq + 1)
                    when (k) {
                        "cpu" -> parsedCpu = v.toIntOrNull()
                        "gpu" -> parsedGpu = v.toIntOrNull()
                        "temp" -> parsedTemp = v.toIntOrNull()
                        "fps" -> v.toIntOrNull()?.let { probedFps = it }
                    }
                }
            }

            handler.post {
                if (!serviceReady) return@post
                parsedCpu?.let { statCpu = it }
                parsedGpu?.let { statGpu = it }
                parsedTemp?.let { statTemp = it }
                val nextFps = when {
                    probedFps in 10..240 -> probedFps
                    panelOpen && measuredDisplayFps in 20..144 -> measuredDisplayFps
                    else -> getRefreshRateFallback()
                }
                statFps = nextFps
                fpsHistory.add(nextFps)
                while (fpsHistory.size > 20) fpsHistory.removeAt(0)

                val thermalOn = Prefs.isAdvEnabled(this@OverlayService, "thermal", true)
                val thermalLimit = Prefs.getThermalLimit(this@OverlayService)
                if (thermalOn) {
                    if (!thermalSafetyThrottled && statTemp >= thermalLimit) {
                        thermalSafetyThrottled = true
                        Root.bbctl("set thermal_pause 1")
                        Toast.makeText(
                            this@OverlayService,
                            "Suhu ${statTemp}°C menyentuh limit Thermal+ (${thermalLimit}°C)",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (thermalSafetyThrottled && statTemp <= thermalLimit - 5) {
                        thermalSafetyThrottled = false
                        Root.bbctl("set thermal_limit $thermalLimit")
                        Root.bbctl("set thermal_resume 1")
                    }
                } else {
                    thermalSafetyThrottled = false
                }

                updatePillText()
                val pv = panelView
                if (panelOpen && pv != null) {
                    if (activeTab == "booster") {
                        renderPanelContents(pv, computePanelScale())
                    } else if (activeTab == "music") {
                        val c = findActiveMediaController()
                        val m = c?.metadata
                        val t = m?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Tidak ada pemutar aktif"
                        val a = m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Putar lagu di app favoritmu"
                        val d = (m?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 } ?: 100_000L)
                            .coerceIn(1000L, Int.MAX_VALUE.toLong())
                        val p = c?.playbackState?.position?.coerceIn(0L, d) ?: 0L
                        val pl = c?.playbackState?.state == PlaybackState.STATE_PLAYING
                        val key = "$t|$a|$d"
                        if (key != musicTrackKey || pl != musicPlayingState) {
                            renderPanelContents(pv, computePanelScale())
                        } else if (!musicSeeking) {
                            musicSeekBar?.progress = p.toInt()
                            musicPosTv?.text = formatTime(p)
                        }
                    }
                }
            }
        }
    }

    private fun refreshOverlayLayout() {
        if (!Settings.canDrawOverlays(this)) return
        handler.removeCallbacks(handleMinimizeRunnable)
        removeViewSafe(handleView)
        handleView = null
        handleFullPill = null
        handleSlimBar = null
        createEdgeHandle()
        if (pillView == null) {
            createPill()
        }
        val pv = panelView
        if (panelOpen && pv != null) {
            val s = computePanelScale()
            val lp = panelLp
            if (lp != null) {
                val isLeft = Prefs.getSide(this) == "kiri"
                val w = dp(baseW * s)
                val h = dp(baseH * s)
                lp.width = w + dp(20)
                lp.height = h
                lp.gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.TOP
                lp.y = resolveTopY(h)
                try { wm.updateViewLayout(pv, lp) } catch (_: Throwable) {}
            }
            pv.alpha = Prefs.getAlpha(this) / 100f
            renderPanelContents(pv, s)
            updateHandleVisibility()
        }
        updatePillText()
    }

    private fun removeViewSafe(v: View?) {
        if (v != null) {
            try { wm.removeView(v) } catch (_: Throwable) {}
        }
    }
}

package com.example.floatingtask

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Handler
import android.net.Uri
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import kotlin.math.hypot

class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private var isSettingsMode = false

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshWebView()
        }
    }

    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_DATE_CHANGED) {
                AppLogger.log(this@FloatingWindowService, "ACTION_DATE_CHANGED received")
                val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
                webView?.evaluateJavascript("if (typeof checkDailyReset === 'function') checkDailyReset(); refreshData();", null)
            }
        }
    }

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
                val expandOnUnlock = prefs.getBoolean("expandOnUnlock", false)
                AppLogger.log(this@FloatingWindowService, "User present received. expandOnUnlock=$expandOnUnlock")
                val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
                webView?.evaluateJavascript("if (typeof checkDailyReset === 'function') checkDailyReset(); refreshData();", null)
                if (expandOnUnlock && !isExpanded) {
                    updateWindowSize(expanded = true)
                    webView?.evaluateJavascript("toggleFloatingExpand(true, true);", null)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        CrashHandler.init(this)
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        MelodyPlayer.setMaxMelodyDuration(prefs.getInt("maxMelodyDuration", 600))
        MelodyPlayer.setMelodyCountPlayStyle(prefs.getString("melodyCountPlayStyle", "repeat_single") ?: "repeat_single")
        AppLogger.log(this, "FloatingWindowService onCreate")
        startForegroundService()
        val filter = IntentFilter("com.example.floatingtask.DATA_CHANGED")
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            dataChangeReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val dateFilter = IntentFilter(Intent.ACTION_DATE_CHANGED)
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            dateChangeReceiver,
            dateFilter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED,
        )
        val userPresentFilter = IntentFilter(Intent.ACTION_USER_PRESENT)
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            userPresentReceiver,
            userPresentFilter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED,
        )
    }

    private fun startForegroundService() {
        val channelId = "floating_window_service"
        val channel = NotificationChannel(
            channelId,
            getString(R.string.floating_window_service_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.floating_window_service_name))
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AppLogger.log(this, "FloatingWindowService onStartCommand: action=${intent?.action}, flags=$flags")

        if (intent == null) {
            // システムによるサービス再起動時 (START_STICKY)
            AppLogger.log(this, "FloatingWindowService restarted by System (intent is null)")
            showFloatingWindow()
            return START_STICKY
        }

        if (intent.getBooleanExtra("TRIGGER_RESET", false) == true) {
            val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
            webView?.evaluateJavascript("checkDailyReset();", null)
        }

        if (intent.hasExtra("IS_SETTINGS_MODE")) {
            isSettingsMode = intent.getBooleanExtra("IS_SETTINGS_MODE", false)
        }

        when (intent.action) {
            "ACTION_HIDE" -> {
                isSettingsMode = false
                isExpanded = false
                hideFloatingWindow()
            }
            "ACTION_SHOW" -> {
                showFloatingWindow()
            }
            "ACTION_REFRESH" -> refreshWebView()
            "ACTION_UPDATE_SETTINGS" -> applySettings()
            "ACTION_EXPAND" -> {
                if (floatingView == null) {
                    isExpanded = true
                    showFloatingWindow()
                } else {
                    updateWindowSize(expanded = true)
                    val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
                    webView?.evaluateJavascript("toggleFloatingExpand(true, true);", null)
                }
            }
            "ACTION_COLLAPSE" -> {
                if (floatingView == null) {
                    isExpanded = false
                    showFloatingWindow()
                } else {
                    updateWindowSize(expanded = false)
                    val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
                    webView?.evaluateJavascript("toggleFloatingExpand(false, true);", null)
                }
            }
        }
        return START_STICKY
    }

    private fun applySettings() {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val isAppInForeground = prefs.getBoolean("isAppInForeground", false)
        if (isAppInForeground && !isSettingsMode) {
            hideFloatingWindow()
            return
        }

        floatingView?.let { view ->
            updateWindowSize(isExpanded)
            val scale = if (isExpanded) {
                prefs.getFloat("floatExpandedScale", 1.0f)
            } else {
                prefs.getFloat("floatCollapsedScale", 1.0f)
            }
            val isCustomized = prefs.getBoolean("isFloatingSizeCustomized", false)
            val displayMetrics = resources.displayMetrics
            val density = displayMetrics.density
            val screenWidth = displayMetrics.widthPixels
            val defaultW = (screenWidth * 0.9).toInt()
            val defaultH = (180 * density).toInt()
            val floatWidth = if (isCustomized) prefs.getInt("floatWidth", defaultW) else defaultW
            val floatHeight = if (isCustomized) prefs.getInt("floatHeight", defaultH) else defaultH
            val displayTaskCount = prefs.getInt("displayTaskCount", 1)
            val scrollTaskCount = prefs.getInt("scrollTaskCount", 1)
            val showCheckedToggle = prefs.getBoolean("showCheckedToggle", false)
            val showHistoryButton = prefs.getBoolean("showHistoryButton", false)
            val showCloseButtonExpanded = prefs.getBoolean("showCloseButtonExpanded", false)
            val keepServiceOnClose = prefs.getBoolean("keepServiceOnClose", false)
            val menuActionDelay = prefs.getInt("menuActionDelay", 0)
            val checkedHideDelay = prefs.getInt("checkedHideDelay", 2)
            val navType = prefs.getString("navType", "button") ?: "button"
            val scrollButtonType = prefs.getString("scrollButtonType", "both") ?: "both"
            val allowDrag = prefs.getBoolean("allowDrag", true)
            val allowDragCollapsed = prefs.getBoolean("allowDragCollapsed", true)
            val collapsedTimerFormat = prefs.getString("collapsedTimerFormat", "default") ?: "default"
            
            val webView: WebView = view.findViewById(R.id.floatingWebView)
            webView.evaluateJavascript("applyFloatingSettings($scale, $isExpanded, $displayTaskCount, $scrollTaskCount, $showCheckedToggle, '$scrollButtonType', $allowDrag, $allowDragCollapsed, $showHistoryButton, '$navType', $floatWidth, $floatHeight, $showCloseButtonExpanded, $keepServiceOnClose, $menuActionDelay, $checkedHideDelay, '$collapsedTimerFormat');", null)
        }
    }

    private fun refreshWebView() {
        val webView: WebView? = floatingView?.findViewById(R.id.floatingWebView)
        webView?.evaluateJavascript("refreshData();", null)
    }

    private fun hideFloatingWindow() {
        AppLogger.log(this, "hideFloatingWindow called")
        floatingView?.visibility = View.GONE
        getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("isFloatingVisible", false).apply()
    }

    private fun removeFloatingWindow() {
        if (floatingView != null) {
            AppLogger.log(this, "removeFloatingWindow called")
            windowManager.removeView(floatingView)
            floatingView = null
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("isFloatingVisible", false).apply()
        }
    }

    private fun applySettingsToParams(params: WindowManager.LayoutParams) {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val isCustomized = prefs.getBoolean("isFloatingSizeCustomized", false)
        val displayMetrics = resources.displayMetrics
        val density = displayMetrics.density
        val screenWidth = displayMetrics.widthPixels
        val defaultW = (screenWidth * 0.9).toInt()
        val defaultH = (180 * density).toInt()

        val scale = if (isExpanded) {
            prefs.getFloat("floatExpandedScale", 1.0f)
        } else {
            prefs.getFloat("floatCollapsedScale", 1.0f)
        }

        if (isExpanded) {
            val width = if (isCustomized) prefs.getInt("floatWidth", defaultW) else defaultW
            val height = if (isCustomized) prefs.getInt("floatHeight", defaultH) else defaultH
            params.width = (width * scale).toInt()
            params.height = (height * scale).toInt()
        } else {
            params.width = (64 * density * scale).toInt()
            params.height = (52 * density * scale).toInt()
        }

        // 画面境界内に収める
        val displayMetricsBounds = resources.displayMetrics
        val screenWidthBounds = displayMetricsBounds.widthPixels
        val screenHeightBounds = displayMetricsBounds.heightPixels

        val xKey = if (isExpanded) "floatExpandedX" else "floatCollapsedX"
        val yKey = if (isExpanded) "floatExpandedY" else "floatCollapsedY"
        val fallbackXKey = "floatX"
        val fallbackYKey = "floatY"

        val x = prefs.getInt(xKey, prefs.getInt(fallbackXKey, 100))
        val y = prefs.getInt(yKey, prefs.getInt(fallbackYKey, 100))

        params.gravity = Gravity.TOP or Gravity.START
        params.x = x.coerceIn(0, (screenWidthBounds - params.width).coerceAtLeast(0))
        params.y = y.coerceIn(0, (screenHeightBounds - params.height).coerceAtLeast(0))
    }

    private var isExpanded = false

    private fun updateWindowSize(expanded: Boolean) {
        AppLogger.log(this, "updateWindowSize: expanded=$expanded")
        isExpanded = expanded
        val view = floatingView ?: return
        val params = view.layoutParams as WindowManager.LayoutParams
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val isCustomized = prefs.getBoolean("isFloatingSizeCustomized", false)
        val displayMetrics = resources.displayMetrics
        val density = displayMetrics.density
        val screenWidth = displayMetrics.widthPixels
        val defaultW = (screenWidth * 0.9).toInt()
        val defaultH = (180 * density).toInt()

        val scale = if (expanded) {
            prefs.getFloat("floatExpandedScale", 1.0f)
        } else {
            prefs.getFloat("floatCollapsedScale", 1.0f)
        }

        if (expanded) {
            val width = if (isCustomized) prefs.getInt("floatWidth", defaultW) else defaultW
            val height = if (isCustomized) prefs.getInt("floatHeight", defaultH) else defaultH
            params.width = (width * scale).toInt()
            params.height = (height * scale).toInt()
        } else {
            // 畳まれている時のサイズ (目安: 64dp x 52dp)
            params.width = (64 * density * scale).toInt()
            params.height = (52 * density * scale).toInt()
        }

        // 固定位置の設定
        val alwaysMove = if (expanded) {
            prefs.getBoolean("alwaysMoveExpanded", false)
        } else {
            prefs.getBoolean("alwaysMoveCollapsed", false)
        }

        if (alwaysMove) {
            val xKey = if (expanded) "floatExpandedX" else "floatCollapsedX"
            val yKey = if (expanded) "floatExpandedY" else "floatCollapsedY"
            val fallbackXKey = "floatX"
            val fallbackYKey = "floatY"
            params.x = prefs.getInt(xKey, prefs.getInt(fallbackXKey, 100))
            params.y = prefs.getInt(yKey, prefs.getInt(fallbackYKey, 100))
        }

        // 閉じるボタンの表示切り替え
        val navType = prefs.getString("navType", "button") ?: "button"
        val showClose = if (expanded && navType == "button") {
            prefs.getBoolean("showCloseButtonExpanded", false)
        } else {
            false
        }
        val closeButton: Button = view.findViewById(R.id.closeButton)
        closeButton.visibility = if (showClose) View.VISIBLE else View.GONE

        // ドラッグハンドルの設定
        val dragHandle: View = view.findViewById(R.id.dragHandle)
        val dragHandleParams = dragHandle.layoutParams as FrameLayout.LayoutParams
        if (expanded) {
            // 展開時は上部のヘッダーの左側（カウンタとボタン以外のエリア）をドラッグ可能にする
            val floatWidth = prefs.getInt("floatWidth", (300 * density).toInt())
            val displayTaskCount = prefs.getInt("displayTaskCount", 1)
            val showCheckedToggle = prefs.getBoolean("showCheckedToggle", false)
            val showHistoryButton = prefs.getBoolean("showHistoryButton", false)
            val showCloseButtonExpanded = prefs.getBoolean("showCloseButtonExpanded", false)
            val keepServiceOnClose = prefs.getBoolean("keepServiceOnClose", false)
            val menuActionDelay = prefs.getInt("menuActionDelay", 0)
            val checkedHideDelay = prefs.getInt("checkedHideDelay", 2)
            val navType = prefs.getString("navType", "button") ?: "button"
            
            // WebView側 (index.html) の計算と一致させる
            val scrollButtonType = prefs.getString("scrollButtonType", "both") ?: "both"
            
            val buttonsReservedWidthDp = if (navType == "menu") {
                32 // Menu select width approx
            } else {
                var width = 42 + 8 // Home + Padding
                if (showCheckedToggle) width += 42
                if (showHistoryButton) width += 42
                when (scrollButtonType) {
                    "both" -> width += 84
                    "down", "up" -> width += 42
                }
                val counterWidth = if (displayTaskCount > 1) 50 else 35
                width + counterWidth
            }
            
            // 閉じるボタンがある場合
            val extraReserved = if (showClose) 44 else 4
            
            // ピクセル単位の幅から、ボタンエリア（dp * density）を引いて、スケールをかける
            val reservedPx = (buttonsReservedWidthDp + extraReserved) * density
            dragHandleParams.width = ((floatWidth - reservedPx) * scale).toInt().coerceAtLeast(0)
            dragHandleParams.height = (32 * density * scale).toInt()
            dragHandleParams.gravity = Gravity.TOP or Gravity.START
        } else {
            // 縮小時は全体をドラッグ可能にする
            dragHandleParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            dragHandleParams.height = ViewGroup.LayoutParams.MATCH_PARENT
            dragHandleParams.gravity = Gravity.NO_GRAVITY
        }
        dragHandle.layoutParams = dragHandleParams
        dragHandle.visibility = View.VISIBLE

        // 画面境界内に収める
        val displayMetricsBounds = resources.displayMetrics
        val screenWidthBounds = displayMetricsBounds.widthPixels
        val screenHeightBounds = displayMetricsBounds.heightPixels

        params.x = params.x.coerceIn(0, (screenWidthBounds - params.width).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (screenHeightBounds - params.height).coerceAtLeast(0))

        windowManager.updateViewLayout(view, params)
    }

    @SuppressLint("SetJavaScriptEnabled", "InflateParams")
    private fun showFloatingWindow() {
        AppLogger.log(this, "showFloatingWindow called")
        
        // インターバル通知があれば3秒後に消去（通知音やポップアップを確実にユーザーに届けるため）
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        Handler(Looper.getMainLooper()).postDelayed({
            notificationManager.cancel(1001)
        }, 3000)

        if (!Settings.canDrawOverlays(this)) {
            AppLogger.log(this, "showFloatingWindow: No overlay permission")
            return
        }

        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val isAppInForeground = prefs.getBoolean("isAppInForeground", false)
        if (isAppInForeground && !isSettingsMode) {
            hideFloatingWindow()
            return
        }

        if (floatingView != null) {
            floatingView?.visibility = View.VISIBLE
            // 表示切替時に最新のサイズ設定を適用し、内部状態(JS)も同期させる
            updateWindowSize(isExpanded)
            val webView: WebView = floatingView!!.findViewById(R.id.floatingWebView)
            webView.evaluateJavascript("toggleFloatingExpand($isExpanded, true);", null)
            
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("isFloatingVisible", true).apply()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        // floating_layout.xml をインフレート
        floatingView = inflater.inflate(R.layout.floating_layout, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 100
        params.y = 100

        applySettingsToParams(params)

        // 閉じるボタンの表示切り替え（初期状態・常に非表示）
        val closeButton: Button = floatingView!!.findViewById(R.id.closeButton)
        closeButton.visibility = View.GONE

        // WebViewの設定
        val webView: WebView = floatingView!!.findViewById(R.id.floatingWebView)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                applySettings()
            }
        }
        webView.webChromeClient = WebChromeClient()
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.setBackgroundColor(0) // 透明に設定

        webView.addJavascriptInterface(FloatingWebAppInterface(), "Android")

        webView.loadUrl("file:///android_asset/floating.html?mode=floating&expanded=$isExpanded")

        // 閉じるボタンの設定

        // 閉じるボタンの設定
        closeButton.setOnClickListener {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            val intervalMinutes = prefs.getInt("recheckInterval", 0)
            AppLogger.log(this, "FloatingWindowService: closeButton clicked. intervalMinutes=$intervalMinutes")
            
            if (intervalMinutes > 0) {
                AlarmScheduler.scheduleIntervalAlarm(this, intervalMinutes)
            }

            val keepServiceOnClose = prefs.getBoolean("keepServiceOnClose", false)
            removeFloatingWindow()
            if (!keepServiceOnClose) {
                stopSelf()
            }
        }

        // ドラッグ移動の設定
        val dragHandle: View = floatingView!!.findViewById(R.id.dragHandle)
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var isActuallyDragging = false
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        val touchListener = View.OnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isActuallyDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    
                    val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
                    val allowDrag = if (isExpanded) prefs.getBoolean("allowDrag", true) else prefs.getBoolean("allowDragCollapsed", true)

                    if (!isActuallyDragging && (hypot(dx.toDouble(), dy.toDouble()) > touchSlop)) {
                        if (allowDrag) {
                            isActuallyDragging = true
                            webView.evaluateJavascript("setIsDragging(true);", null)
                        } else {
                            // ドラッグ禁止時は、微小移動でもドラッグ中とみなさないことでタップ操作を維持する
                        }
                    }

                    if (isActuallyDragging && allowDrag) {
                        val newX = initialX + dx.toInt()
                        val newY = initialY + dy.toInt()

                        // 画面境界内に収める
                        val displayMetrics = resources.displayMetrics
                        val screenWidth = displayMetrics.widthPixels
                        val screenHeight = displayMetrics.heightPixels

                        params.x = newX.coerceIn(0, (screenWidth - params.width).coerceAtLeast(0))
                        params.y = newY.coerceIn(0, (screenHeight - params.height).coerceAtLeast(0))

                        windowManager.updateViewLayout(floatingView, params)
                        
                        // 位置を保存
                        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
                        val xKey = if (isExpanded) "floatExpandedX" else "floatCollapsedX"
                        val yKey = if (isExpanded) "floatExpandedY" else "floatCollapsedY"
                        prefs.edit().apply {
                            putInt(xKey, params.x)
                            putInt(yKey, params.y)
                            // 互換性のための古いキーも更新しておく
                            putInt("floatX", params.x)
                            putInt("floatY", params.y)
                            apply()
                        }

                        // MainActivityへ位置更新を通知
                        val intent = Intent("com.example.floatingtask.POSITION_CHANGED")
                        intent.setPackage(packageName)
                        intent.putExtra("x", params.x)
                        intent.putExtra("y", params.y)
                        intent.putExtra("isExpanded", isExpanded)
                        sendBroadcast(intent)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if ((event.action == MotionEvent.ACTION_UP) && !isActuallyDragging) {
                        // タップ判定: 展開/縮小を切り替え
                        v.performClick()
                        val nextExpanded = !isExpanded
                        updateWindowSize(expanded = nextExpanded)
                        webView.evaluateJavascript("toggleFloatingExpand($nextExpanded);", null)
                    }

                    // ドラッグ終了を通知（タップ判定との競合を避けるため少し遅延させる）
                    val handler = Handler(Looper.getMainLooper())
                    handler.postDelayed(
                        {
                            webView.evaluateJavascript("setIsDragging(false);", null)
                        },
                        150,
                    )
                    true
                }
                else -> false
            }
        }

        dragHandle.setOnTouchListener(touchListener)

        windowManager.addView(floatingView, params)
        getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("isFloatingVisible", true).apply()

        // 初期状態の表示を反映
        updateWindowSize(expanded = isExpanded)
    }

    override fun onDestroy() {
        AppLogger.log(this, "FloatingWindowService onDestroy")
        super.onDestroy()
        try {
            unregisterReceiver(dataChangeReceiver)
        } catch (e: Exception) {}
        try {
            unregisterReceiver(dateChangeReceiver)
        } catch (e: Exception) {}
        try {
            unregisterReceiver(userPresentReceiver)
        } catch (e: Exception) {}
        floatingView?.let {
            windowManager.removeView(it)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppLogger.log(this, "FloatingWindowService onTrimMemory: level=$level")
        AppLogger.logMemoryStatus(this, "onTrimMemory level=$level", "FloatingWindow")
    }

    override fun onLowMemory() {
        super.onLowMemory()
        AppLogger.log(this, "FloatingWindowService onLowMemory")
        AppLogger.logMemoryStatus(this, "onLowMemory", "FloatingWindow")
    }

    /**
     * WebViewから呼び出されるインターフェースクラス。
     * 匿名オブジェクトだとProGuard/R8やリフレクションの影響でメソッドが見つからない場合があるため、
     * 明示的なクラスとして定義します。
     */
    private inner class FloatingWebAppInterface {
        @JavascriptInterface
        fun showDurationPicker(h: String, m: String, s: String) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.post {
                val inflater = LayoutInflater.from(this@FloatingWindowService)
                val view = inflater.inflate(R.layout.dialog_duration_picker, null)
                val editH = view.findViewById<EditText>(R.id.editHours)
                val editM = view.findViewById<EditText>(R.id.editMinutes)
                val editS = view.findViewById<EditText>(R.id.editSeconds)

                editH.setText(if (h == "0") "" else h)
                editM.setText(if (m == "0") "" else m)
                editS.setText(if (s == "0") "" else s)

                val dialog = androidx.appcompat.app.AlertDialog.Builder(this@FloatingWindowService)
                    .setTitle(R.string.timer_duration_title)
                    .setView(view)
                    .setPositiveButton(R.string.btn_done) { dialog, which ->
                        val resH = editH.text.toString().ifEmpty { "0" }
                        val resM = editM.text.toString().ifEmpty { "0" }
                        val resS = editS.text.toString().ifEmpty { "0" }
                        
                        val fView = floatingView ?: return@setPositiveButton
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onDurationSelected('$resH', '$resM', '$resS');", null)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .setOnDismissListener {
                        val fView = floatingView ?: return@setOnDismissListener
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onDurationPickerDismissed();", null)
                    }
                    .create()
                
                // サービスから表示するためにオーバーレイタイプを指定
                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun showPeriodPicker(y: String, m: String, w: String, d: String) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.post {
                val inflater = LayoutInflater.from(this@FloatingWindowService)
                val view = inflater.inflate(R.layout.dialog_period_picker, null)
                val editY = view.findViewById<EditText>(R.id.editYears)
                val editM = view.findViewById<EditText>(R.id.editMonths)
                val editW = view.findViewById<EditText>(R.id.editWeeks)
                val editD = view.findViewById<EditText>(R.id.editDays)

                editY.setText(if (y == "0") "" else y)
                editM.setText(if (m == "0") "" else m)
                editW.setText(if (w == "0") "" else w)
                editD.setText(if (d == "0") "" else d)

                val dialog = androidx.appcompat.app.AlertDialog.Builder(this@FloatingWindowService)
                    .setTitle(R.string.timer_period_title)
                    .setView(view)
                    .setPositiveButton(R.string.btn_done) { dialog, which ->
                        val resY = editY.text.toString().ifEmpty { "0" }
                        val resM = editM.text.toString().ifEmpty { "0" }
                        val resW = editW.text.toString().ifEmpty { "0" }
                        val resD = editD.text.toString().ifEmpty { "0" }
                        
                        val fView = floatingView ?: return@setPositiveButton
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onPeriodSelected('$resY', '$resM', '$resW', '$resD');", null)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .setOnDismissListener {
                        val fView = floatingView ?: return@setOnDismissListener
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onPeriodPickerDismissed();", null)
                    }
                    .create()
                
                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun showManualResetPicker(y: String, m: String, w: String, d: String, h: String, min: String, s: String) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.post {
                val inflater = LayoutInflater.from(this@FloatingWindowService)
                val view = inflater.inflate(R.layout.dialog_manual_reset_picker, null)
                val editY = view.findViewById<EditText>(R.id.editYears)
                val editM = view.findViewById<EditText>(R.id.editMonths)
                val editW = view.findViewById<EditText>(R.id.editWeeks)
                val editD = view.findViewById<EditText>(R.id.editDays)
                val editH = view.findViewById<EditText>(R.id.editHours)
                val editMin = view.findViewById<EditText>(R.id.editMinutes)
                val editS = view.findViewById<EditText>(R.id.editSeconds)

                editY.setText(if (y == "0") "" else y)
                editM.setText(if (m == "0") "" else m)
                editW.setText(if (w == "0") "" else w)
                editD.setText(if (d == "0") "" else d)
                editH.setText(if (h == "0") "" else h)
                editMin.setText(if (min == "0") "" else min)
                editS.setText(if (s == "0") "" else s)

                val dialog = androidx.appcompat.app.AlertDialog.Builder(this@FloatingWindowService)
                    .setTitle(R.string.timer_manual_reset_title)
                    .setView(view)
                    .setPositiveButton(R.string.btn_done) { dialog, which ->
                        val resY = editY.text.toString().ifEmpty { "0" }
                        val resM = editM.text.toString().ifEmpty { "0" }
                        val resW = editW.text.toString().ifEmpty { "0" }
                        val resD = editD.text.toString().ifEmpty { "0" }
                        val resH = editH.text.toString().ifEmpty { "0" }
                        val resMin = editMin.text.toString().ifEmpty { "0" }
                        val resS = editS.text.toString().ifEmpty { "0" }

                        val fView = floatingView ?: return@setPositiveButton
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onManualResetSelected('$resY', '$resM', '$resW', '$resD', '$resH', '$resMin', '$resS');", null)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .setOnDismissListener {
                        val fView = floatingView ?: return@setOnDismissListener
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onManualResetPickerDismissed();", null)
                    }
                    .create()

                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun showMelodySettingsDialog(melody: String, melodyMode: String, melodyCount: String, audioAttribute: String) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.post {
                val inflater = LayoutInflater.from(this@FloatingWindowService)
                val view = inflater.inflate(R.layout.dialog_melody_settings, null)
                val spinnerMelody = view.findViewById<android.widget.Spinner>(R.id.spinnerMelody)
                val spinnerMelodyMode = view.findViewById<android.widget.Spinner>(R.id.spinnerMelodyMode)
                val editMelodyCount = view.findViewById<EditText>(R.id.editMelodyCount)
                val spinnerAudioAttribute = view.findViewById<android.widget.Spinner>(R.id.spinnerAudioAttribute)

                val melodyValues = arrayOf("default", "alarm", "chime", "none")
                val melodyLabels = arrayOf("デフォルト", "アラーム音", "チャイム", "なし")
                val melodyAdapter = android.widget.ArrayAdapter(this@FloatingWindowService, android.R.layout.simple_spinner_item, melodyLabels)
                melodyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerMelody.adapter = melodyAdapter
                val mIdx = melodyValues.indexOf(melody)
                if (mIdx >= 0) spinnerMelody.setSelection(mIdx)

                val modeValues = arrayOf("count", "time")
                val modeLabels = arrayOf("回数", "時間")
                val modeAdapter = android.widget.ArrayAdapter(this@FloatingWindowService, android.R.layout.simple_spinner_item, modeLabels)
                modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerMelodyMode.adapter = modeAdapter
                val mdIdx = modeValues.indexOf(melodyMode)
                if (mdIdx >= 0) spinnerMelodyMode.setSelection(mdIdx)

                editMelodyCount.setText(if (melodyCount.isEmpty()) "1" else melodyCount)

                val attrValues = arrayOf("default", "alarm", "notification", "media")
                val attrLabels = arrayOf("デフォルト (設定に従う)", "アラーム", "通知", "メディア")
                val attrAdapter = android.widget.ArrayAdapter(this@FloatingWindowService, android.R.layout.simple_spinner_item, attrLabels)
                attrAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerAudioAttribute.adapter = attrAdapter
                val aIdx = attrValues.indexOf(audioAttribute)
                if (aIdx >= 0) spinnerAudioAttribute.setSelection(aIdx)

                val btnTestMelody = view.findViewById<android.widget.Button>(R.id.btnTestMelody)
                btnTestMelody.setOnClickListener {
                    val selMelody = melodyValues[spinnerMelody.selectedItemPosition]
                    val selMode = modeValues[spinnerMelodyMode.selectedItemPosition]
                    val count = editMelodyCount.text.toString().ifEmpty { "1" }
                    val selAttr = attrValues[spinnerAudioAttribute.selectedItemPosition]

                    val fView = floatingView ?: return@setOnClickListener
                    val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                    webView.evaluateJavascript("onTestMelodyClicked('$selMelody', '$selMode', '$count', '$selAttr');", null)
                }

                val dialog = androidx.appcompat.app.AlertDialog.Builder(this@FloatingWindowService)
                    .setTitle("メロディを設定")
                    .setView(view)
                    .setPositiveButton(R.string.btn_done) { _, _ ->
                        val selMelody = melodyValues[spinnerMelody.selectedItemPosition]
                        val selMode = modeValues[spinnerMelodyMode.selectedItemPosition]
                        val count = editMelodyCount.text.toString().ifEmpty { "1" }
                        val selAttr = attrValues[spinnerAudioAttribute.selectedItemPosition]

                        val fView = floatingView ?: return@setPositiveButton
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onMelodySettingsSelected('$selMelody', '$selMode', '$count', '$selAttr');", null)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .setOnDismissListener {
                        val fView = floatingView ?: return@setOnDismissListener
                        val webView: android.webkit.WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("onMelodySettingsPickerDismissed();", null)
                    }
                    .create()

                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun showConfirmDialog(title: String, message: String, callbackId: String) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                // サービスから表示するためにテーマ付きのコンテキストを使用
                val themedContext = android.view.ContextThemeWrapper(this@FloatingWindowService, androidx.appcompat.R.style.Theme_AppCompat_DayNight_Dialog)
                val dialog = androidx.appcompat.app.AlertDialog.Builder(themedContext)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        val fView = floatingView ?: return@setPositiveButton
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeConfirmResult('$callbackId', true);", null)
                    }
                    .setNegativeButton(android.R.string.cancel) { _, _ ->
                        val fView = floatingView ?: return@setNegativeButton
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeConfirmResult('$callbackId', false);", null)
                    }
                    .setOnCancelListener {
                        val fView = floatingView ?: return@setOnCancelListener
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeConfirmResult('$callbackId', false);", null)
                    }
                    .create()

                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun showThreeChoiceDialog(title: String, message: String, positiveText: String, neutralText: String, negativeText: String, callbackId: String) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val themedContext = android.view.ContextThemeWrapper(this@FloatingWindowService, androidx.appcompat.R.style.Theme_AppCompat_DayNight_Dialog)
                val builder = androidx.appcompat.app.AlertDialog.Builder(themedContext)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton(positiveText) { _, _ ->
                        val fView = floatingView ?: return@setPositiveButton
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeThreeChoiceResult('$callbackId', 'positive');", null)
                    }
                    .setNegativeButton(negativeText) { _, _ ->
                        val fView = floatingView ?: return@setNegativeButton
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeThreeChoiceResult('$callbackId', 'negative');", null)
                    }
                
                if (neutralText.isNotEmpty()) {
                    builder.setNeutralButton(neutralText) { _, _ ->
                        val fView = floatingView ?: return@setNeutralButton
                        val webView: WebView = fView.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("window.onNativeThreeChoiceResult('$callbackId', 'neutral');", null)
                    }
                }

                val dialog = builder.setOnCancelListener {
                    val fView = floatingView ?: return@setOnCancelListener
                    val webView: WebView = fView.findViewById(R.id.floatingWebView)
                    webView.evaluateJavascript("window.onNativeThreeChoiceResult('$callbackId', 'cancel');", null)
                }.create()

                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun updateFloatingColors(bgColor: String, textColor: String) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val view = floatingView ?: return@post
                try {
                    val color = android.graphics.Color.parseColor(bgColor)
                    val tColor = android.graphics.Color.parseColor(textColor)
                    
                    val background = view.background
                    if (background is android.graphics.drawable.GradientDrawable) {
                        background.setColor(color)
                    }
                    
                    // 閉じるボタンの文字色も同期（現在は非表示設定ですが、念のため）
                    val closeButton: android.widget.Button = view.findViewById(R.id.closeButton)
                    closeButton.setTextColor(tColor)
                } catch (e: Exception) {
                    AppLogger.log(this@FloatingWindowService, "Error updating colors: ${e.message}")
                }
            }
        }

        @JavascriptInterface
        fun openMainActivity() {
            AppLogger.log(this@FloatingWindowService, "JS: openMainActivity called")
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                try {
                    // ホームへ戻る際は、次回表示のために縮小状態にリセットする
                    isExpanded = false
                    updateWindowSize(false)
                    floatingView?.let { v ->
                        val webView: WebView = v.findViewById(R.id.floatingWebView)
                        webView.evaluateJavascript("toggleFloatingExpand(false, true);", null)
                    }

                    // ランチャーから起動した際と同じ挙動にするため、getLaunchIntentForPackage を使用
                    val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        // 既存のタスクを最前面に持ってくる
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        // シングルインスタンス的に動作させる
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    if (intent != null) {
                        startActivity(intent)
                    } else {
                        // 万が一取得できない場合は従来の明示的Intentを使用
                        val explicitIntent = Intent(this@FloatingWindowService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(explicitIntent)
                    }
                } catch (e: Exception) {
                    AppLogger.log(this@FloatingWindowService, "Error opening MainActivity: ${e.message}")
                }
            }
        }

        @JavascriptInterface
        fun isMelodyPlaying(): Boolean = try { MelodyPlayer.isPlaying() } catch (e: Exception) { false }

        @JavascriptInterface
        fun isMelodyLooping(): Boolean = try { MelodyPlayer.isLooping() } catch (e: Exception) { false }

        @JavascriptInterface
        fun canSnoozeMelody(): Boolean = try { MelodyPlayer.canSnooze() } catch (e: Exception) { false }

        @JavascriptInterface
        fun snoozeMelody() {
            val taskId = MelodyPlayer.currentTaskId
            val taskText = MelodyPlayer.currentTaskText
            val melody = MelodyPlayer.currentMelody
            val melodyMode = MelodyPlayer.currentMelodyMode
            val melodyCount = MelodyPlayer.targetPlayCount
            val melodyDurationSec = MelodyPlayer.currentMelodyDurationSec

            MelodyPlayer.stop()

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.cancelAll()

            if (taskId != -1L) {
                val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
                val snoozeMinutes = prefs.getInt("snoozeDuration", 5)

                AlarmScheduler.scheduleTimerAlarm(this@FloatingWindowService, taskId, taskText, snoozeMinutes * 60 * 1000L, melody, melodyMode, "alarm", melodyCount, melodyDurationSec)
                val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
                AlarmReceiver.showSnoozeStatusNotification(this@FloatingWindowService, taskId, taskText, triggerAt)
                PendingHistoryManager.addPendingHistory(this@FloatingWindowService, taskId, taskText, "スヌーズ(${snoozeMinutes}分)", "snooze")
            }
        }

        @JavascriptInterface
        fun checkNotificationPermissionGranted(): Boolean =
            WebPermissionHandler(this@FloatingWindowService).checkNotificationPermissionGranted()

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String) {
            setTimerAlarm(taskId, taskText, durationMs, melody, melodyMode, "alarm")
        }

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String, audioAttribute: String) {
            AppLogger.log(this@FloatingWindowService, "FloatingWebAppInterface: setTimerAlarm for task $taskId ($taskText) duration=$durationMs, melody=$melody, mode=$melodyMode, audioAttr=$audioAttribute")
            AlarmScheduler.scheduleTimerAlarm(this@FloatingWindowService, taskId, taskText, durationMs, melody, melodyMode, audioAttribute)
        }

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String, audioAttribute: String, melodyCount: Int, melodyDurationSec: Int) {
            AppLogger.log(this@FloatingWindowService, "FloatingWebAppInterface: setTimerAlarm for task $taskId ($taskText) duration=$durationMs, melody=$melody, mode=$melodyMode, count=$melodyCount, durSec=$melodyDurationSec, audioAttr=$audioAttribute")
            AlarmScheduler.scheduleTimerAlarm(this@FloatingWindowService, taskId, taskText, durationMs, melody, melodyMode, audioAttribute, melodyCount, melodyDurationSec)
        }

        @JavascriptInterface
        fun updateTaskCompletionState(taskId: Long, isCompleted: Boolean) {
            val prefs = getSharedPreferences("task_completion_prefs", MODE_PRIVATE)
            prefs.edit().putBoolean(taskId.toString(), isCompleted).apply()
        }

        @JavascriptInterface
        fun getPendingHistoryItems(): String =
            PendingHistoryManager.getPendingHistoryItems(this@FloatingWindowService)

        @JavascriptInterface
        fun openHistory() {
            AppLogger.log(this@FloatingWindowService, "JS: openHistory called")
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                try {
                    val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    if (intent != null) {
                        startActivity(intent)
                        
                        // MainActivityに履歴タブへの切り替えを依頼するブロードキャストなどを送るか、
                        // MainActivity側でonResume時にタブを切り替える仕組みが必要。
                        // ここでは MainActivity の WebAppInterface.openHistory と同様に WebView に介入したいが、
                        // サービスのプロセスから Activity の WebView を触ることはできないので、
                        // ブロードキャストを送信する。
                        val tabIntent = Intent("com.example.floatingtask.SWITCH_TAB")
                        tabIntent.setPackage(packageName)
                        tabIntent.putExtra("tab", "history")
                        sendBroadcast(tabIntent)
                    }
                } catch (e: Exception) {
                    AppLogger.log(this@FloatingWindowService, "Error opening History: ${e.message}")
                }
            }
        }

        @JavascriptInterface
        fun updatePendingTaskCount(count: Int) {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            prefs.edit().putInt("pendingTaskCount", count).apply()
            
            val showWhenEmpty = prefs.getBoolean("showWhenEmpty", false)
            
            if (count == 0 && !showWhenEmpty) {
                val handler = Handler(Looper.getMainLooper())
                handler.post { hideFloatingWindow() }
            } else {
                val handler = Handler(Looper.getMainLooper())
                handler.post {
                    val view = floatingView
                    if (view != null && view.visibility != View.VISIBLE) {
                        val isAppInForeground = prefs.getBoolean("isAppInForeground", false)
                        if (!isAppInForeground || isSettingsMode) {
                            view.visibility = View.VISIBLE
                            prefs.edit().putBoolean("isFloatingVisible", true).apply()
                        }
                    }
                }
            }
        }

        @JavascriptInterface
        fun onDataChanged() {
            // MainActivityに通知
            val intent = Intent("com.example.floatingtask.DATA_CHANGED")
            intent.setPackage(packageName)
            sendBroadcast(intent)
        }

        @JavascriptInterface
        fun toggleExpand(expanded: Boolean) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                isExpanded = expanded
                updateWindowSize(expanded)
            }
        }

        @JavascriptInterface
        fun restoreHeight() {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                updateWindowSize(isExpanded)
            }
        }

        @JavascriptInterface
        fun closeService() {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                // 閉じる際も、次回表示のために縮小状態にリセットする
                isExpanded = false
                
                val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
                val intervalMinutes = prefs.getInt("recheckInterval", 0)
                AppLogger.log(this@FloatingWindowService, "FloatingWindowService: JS closeService called. intervalMinutes=$intervalMinutes")
                
                if (intervalMinutes > 0) {
                    AlarmScheduler.scheduleIntervalAlarm(this@FloatingWindowService, intervalMinutes)
                }

                val keepServiceOnClose = prefs.getBoolean("keepServiceOnClose", false)
                removeFloatingWindow()
                if (!keepServiceOnClose) {
                    stopSelf()
                }
            }
        }

        @JavascriptInterface
        fun requestHeight(heightDp: Int) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val view = floatingView ?: return@post
                val params = view.layoutParams as WindowManager.LayoutParams
                val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
                val scale = if (isExpanded) {
                    prefs.getFloat("floatExpandedScale", 1.0f)
                } else {
                    prefs.getFloat("floatCollapsedScale", 1.0f)
                }
                val density = resources.displayMetrics.density

                params.height = (heightDp * density * scale).toInt()
                windowManager.updateViewLayout(view, params)
            }
        }

        @JavascriptInterface
        fun setFocusable(focusable: Boolean) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val view = floatingView ?: return@post
                val params = view.layoutParams as WindowManager.LayoutParams
                val webView: WebView = view.findViewById(R.id.floatingWebView)
                
                if (focusable) {
                    // FLAG_NOT_FOCUSABLE を除外して入力を可能にし、FLAG_NOT_TOUCH_MODAL を付与して画面外の操作を維持する
                    params.flags = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    webView.requestFocus()
                } else {
                    // FLAG_NOT_FOCUSABLE を追加して背後の操作を優先し、FLAG_NOT_TOUCH_MODAL を維持する
                    params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                }
                windowManager.updateViewLayout(view, params)
            }
        }

        @JavascriptInterface
        fun showKeyboard() {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val view = floatingView ?: return@post
                val webView: WebView = view.findViewById(R.id.floatingWebView)
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.showSoftInput(webView, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }

        private fun isSystemDateRolledBack(): Boolean {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val lastBonusDate = prefs.getString("lastBonusDate", "") ?: ""
            val lastAdDate = prefs.getString("lastAdDate", "") ?: ""
            val lastAppDate = prefs.getString("lastAppDate", "") ?: ""

            val dates = listOf(lastBonusDate, lastAdDate, lastAppDate).filter { it.isNotEmpty() }
            for (d in dates) {
                if (today < d) {
                    AppLogger.log(applicationContext, "System date rollback detected in floating window: today ($today) is before recorded date ($d)")
                    val view = floatingView
                    if (view != null) {
                        val webView: WebView = view.findViewById(R.id.floatingWebView)
                        webView.post {
                            webView.evaluateJavascript("showModal(getTranslation('msg_date_rollback_error'), { hideCancel: true, icon: 'warning' });", null)
                        }
                    }
                    return true
                }
            }
            if (lastAppDate.isEmpty() || today > lastAppDate) {
                prefs.edit().putString("lastAppDate", today).apply()
            }
            return false
        }

        @JavascriptInterface
        fun getCoins(): Int {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            return prefs.getInt("coins", 0)
        }

        @JavascriptInterface
        fun getCoinCost(featureKey: String): Int {
            return CoinConfig.getCost(this@FloatingWindowService, featureKey)
        }

        @JavascriptInterface
        fun getCoinConfigs(): String {
            return CoinConfig.getAllConfigsJson(this@FloatingWindowService)
        }

        @JavascriptInterface
        fun unlockLimitByCoin(): Boolean {
            if (isSystemDateRolledBack()) return false
            val cost = CoinConfig.getTaskLimitUnlockCost(this@FloatingWindowService)
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            val coins = prefs.getInt("coins", 0)
            if (coins >= cost) {
                prefs.edit().putInt("coins", coins - cost).remove("isLimitUnlockedByReward").apply()
                TaskLimitManager.isLimitUnlockedByReward = true
                return true
            }
            return false
        }

        @JavascriptInterface
        fun isTaskLimitUnlocked(): Boolean {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            return prefs.getBoolean("isAdFree", false) || TaskLimitManager.isLimitUnlockedByReward
        }

        @JavascriptInterface
        fun requestUnlockLimitAd() {
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            prefs.edit().putBoolean("triggerUnlockLimitAd", true).apply()
        }

        @JavascriptInterface
        fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm") {
            MelodyPlayer.play(this@FloatingWindowService, melody, looping, audioAttribute = audioAttribute)
        }

        @JavascriptInterface
        fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm", melodyMode: String = "count", melodyCount: Int = 1, melodyDurationSec: Int = 300) {
            MelodyPlayer.play(this@FloatingWindowService, melody, melodyMode, melodyCount, melodyDurationSec, audioAttribute = audioAttribute)
        }

        @JavascriptInterface
        fun stopMelody() {
            val taskId = MelodyPlayer.currentTaskId
            val taskText = MelodyPlayer.currentTaskText
            MelodyPlayer.stop()

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.cancelAll()

            if (taskId != -1L) {
                PendingHistoryManager.addPendingHistory(this@FloatingWindowService, taskId, taskText, "ストップ", "stop")
            }
        }

        @JavascriptInterface
        fun setMelodyAudioAttribute(attr: String) {
            val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("melodyAudioAttribute", attr).apply()
        }

        @JavascriptInterface
        fun setMaxMelodyDuration(seconds: Int) {
            val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("maxMelodyDuration", seconds).apply()
            MelodyPlayer.setMaxMelodyDuration(seconds)
        }

        @JavascriptInterface
        fun setMelodyCountPlayStyle(style: String) {
            val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("melodyCountPlayStyle", style).apply()
            MelodyPlayer.setMelodyCountPlayStyle(style)
        }

        @JavascriptInterface
        fun schedulePendingTaskNotifications(jsonStr: String) {
            AlarmScheduler.schedulePendingTaskNotifications(this@FloatingWindowService, jsonStr)
        }

        @JavascriptInterface
        fun getLastNativeError(): String = CrashHandler.getLastNativeError(this@FloatingWindowService) ?: ""

        @JavascriptInterface
        fun clearLastNativeError() = CrashHandler.clearLastNativeError(this@FloatingWindowService)

        @JavascriptInterface
        fun getCurrentPosition(): Int = MelodyPlayer.getCurrentPosition()

        @JavascriptInterface
        fun getDuration(): Int = MelodyPlayer.getDuration()

        @JavascriptInterface
        fun saveAutoBackup(jsonData: String) {
            try {
                val timestamp = System.currentTimeMillis()
                val fileName = "auto_backup_$timestamp.json"
                this@FloatingWindowService.openFileOutput(fileName, Context.MODE_PRIVATE).use {
                    it.write(jsonData.toByteArray())
                }
                val prefs = this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                prefs.edit().putLong("last_backup_time", timestamp).apply()
                
                // クリーンアップ処理 (サービス内でも同様)
                val maxCount = prefs.getInt("max_backup_count", 1)
                val files = this@FloatingWindowService.fileList()
                    .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
                    .sortedDescending()
                if (files.size > maxCount) {
                    for (i in maxCount until files.size) {
                        this@FloatingWindowService.deleteFile(files[i])
                    }
                }
            } catch (e: Exception) {
                AppLogger.log(this@FloatingWindowService, "Failed to save auto backup from service")
            }
        }

        @JavascriptInterface
        fun loadAutoBackup(timestamp: String?): String {
            return try {
                val fileName = if (timestamp != null && timestamp != "") {
                    "auto_backup_$timestamp.json"
                } else {
                    val files = this@FloatingWindowService.fileList()
                        .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
                        .sortedDescending()
                    if (files.isEmpty()) return ""
                    files[0]
                }
                this@FloatingWindowService.openFileInput(fileName).use {
                    it.bufferedReader().readText()
                }
            } catch (e: Exception) { "" }
        }

        @JavascriptInterface
        fun getAutoBackupList(): String {
            val files = this@FloatingWindowService.fileList()
                .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
                .map { it.removePrefix("auto_backup_").removeSuffix(".json") }
                .sortedDescending()
            return org.json.JSONArray(files).toString()
        }

        @JavascriptInterface
        fun getAutoBackupCount(): Int {
            return this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                .getInt("max_backup_count", 1)
        }

        @JavascriptInterface
        fun setAutoBackupCount(count: Int) {
            this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                .edit().putInt("max_backup_count", count.coerceIn(1, 5)).apply()
        }

        @JavascriptInterface
        fun getLastAutoBackupTime(): Long {
            return this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                .getLong("last_backup_time", 0)
        }

        @JavascriptInterface
        fun isAutoBackupEnabled(): Boolean {
            return this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                .getBoolean("enabled", true)
        }

        @JavascriptInterface
        fun setAutoBackupEnabled(enabled: Boolean) {
            this@FloatingWindowService.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)
                .edit().putBoolean("enabled", enabled).apply()
        }

        @JavascriptInterface
        fun openExternalUrl(url: String) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (e: Exception) {
                AppLogger.log(this@FloatingWindowService, "Error opening URL: $url")
            }
        }

        @JavascriptInterface
        fun getMediaFileInfo(url: String): String {
            val handler = WebMediaHandler(this@FloatingWindowService, object : WebMediaHandler.MediaActionListener {
                override fun onPickRingtone(intent: Intent) {}
                override fun onBackupData(fileName: String, jsonData: String, type: String) {}
                override fun onRestoreData() {}
                override fun onTakePhoto(uri: Uri, file: java.io.File) {}
                override fun onRecordVideo(uri: Uri, file: java.io.File) {}
                override fun onExportMedia() {}
            })
            return handler.getMediaFileInfo(url)
        }

        @JavascriptInterface
        fun getMediaStorageSize(): Long {
            val handler = WebMediaHandler(this@FloatingWindowService, object : WebMediaHandler.MediaActionListener {
                override fun onPickRingtone(intent: Intent) {}
                override fun onBackupData(fileName: String, jsonData: String, type: String) {}
                override fun onRestoreData() {}
                override fun onTakePhoto(uri: Uri, file: java.io.File) {}
                override fun onRecordVideo(uri: Uri, file: java.io.File) {}
                override fun onExportMedia() {}
            })
            return handler.getMediaStorageSize()
        }

        @JavascriptInterface
        fun shareMedia(url: String) {
            val handler = WebMediaHandler(this@FloatingWindowService, object : WebMediaHandler.MediaActionListener {
                override fun onPickRingtone(intent: Intent) {}
                override fun onBackupData(fileName: String, jsonData: String, type: String) {}
                override fun onRestoreData() {}
                override fun onTakePhoto(uri: Uri, file: java.io.File) {}
                override fun onRecordVideo(uri: Uri, file: java.io.File) {}
                override fun onExportMedia() {}
            })
            handler.shareMedia(url)
        }

        @JavascriptInterface
        fun deleteMediaFile(url: String): Boolean {
            val handler = WebMediaHandler(this@FloatingWindowService, object : WebMediaHandler.MediaActionListener {
                override fun onPickRingtone(intent: Intent) {}
                override fun onBackupData(fileName: String, jsonData: String, type: String) {}
                override fun onRestoreData() {}
                override fun onTakePhoto(uri: Uri, file: java.io.File) {}
                override fun onRecordVideo(uri: Uri, file: java.io.File) {}
                override fun onExportMedia() {}
            })
            return handler.deleteMediaFile(url)
        }

        @JavascriptInterface
        fun deleteAllMediaFiles(): Int {
            val handler = WebMediaHandler(this@FloatingWindowService, object : WebMediaHandler.MediaActionListener {
                override fun onPickRingtone(intent: Intent) {}
                override fun onBackupData(fileName: String, jsonData: String, type: String) {}
                override fun onRestoreData() {}
                override fun onTakePhoto(uri: Uri, file: java.io.File) {}
                override fun onRecordVideo(uri: Uri, file: java.io.File) {}
                override fun onExportMedia() {}
            })
            return handler.deleteAllMediaFiles()
        }

        @JavascriptInterface
        fun getDisplayMetrics(): String {
            val dm = android.content.res.Resources.getSystem().displayMetrics
            val json = org.json.JSONObject()
            json.put("widthPixels", dm.widthPixels)
            json.put("heightPixels", dm.heightPixels)
            json.put("density", dm.density)
            return json.toString()
        }

        @JavascriptInterface
        fun getAudioVolumeInfo(): String {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val json = org.json.JSONObject()
            json.put("notificationVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION))
            json.put("notificationMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_NOTIFICATION))
            json.put("alarmVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_ALARM))
            json.put("alarmMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM))
            json.put("mediaVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
            json.put("mediaMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC))
            return json.toString()
        }

        @JavascriptInterface
        fun setAudioVolume(streamTypeStr: String, volume: Int): Boolean {
            return try {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                val streamType = when (streamTypeStr) {
                    "notification" -> android.media.AudioManager.STREAM_NOTIFICATION
                    "alarm" -> android.media.AudioManager.STREAM_ALARM
                    "media" -> android.media.AudioManager.STREAM_MUSIC
                    else -> return false
                }
                val maxVol = audioManager.getStreamMaxVolume(streamType)
                val targetVol = volume.coerceIn(0, maxVol)
                audioManager.setStreamVolume(streamType, targetVol, android.media.AudioManager.FLAG_SHOW_UI)
                true
            } catch (e: Exception) {
                AppLogger.log(this@FloatingWindowService, "Error setting audio volume: ${e.message}")
                false
            }
        }

        @JavascriptInterface
        fun showErrorDialog(errorDetails: String) {
            val handler = Handler(Looper.getMainLooper())
            handler.post {
                val themedContext = android.view.ContextThemeWrapper(this@FloatingWindowService, androidx.appcompat.R.style.Theme_AppCompat_DayNight_Dialog)
                val input = EditText(themedContext).apply {
                    setText(errorDetails)
                    isFocusable = false
                    isClickable = true
                    isCursorVisible = false
                    textSize = 12f
                    setPadding(20, 20, 20, 20)
                    setBackgroundColor(android.graphics.Color.parseColor("#f8f9fa"))
                    setTextColor(android.graphics.Color.parseColor("#333333"))
                }
                val scrollView = android.widget.ScrollView(themedContext).apply {
                    addView(input, android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                    ))
                    setPadding(10, 10, 10, 10)
                }

                val isJa = Locale.getDefault().language == "ja"
                val copyText = if (isJa) "エラーをコピー" else "Copy Error"
                val copiedText = if (isJa) "エラー内容をコピーしました" else "Error copied to clipboard"
                val closeText = if (isJa) "閉じる" else "Close"

                val dialog = androidx.appcompat.app.AlertDialog.Builder(themedContext)
                    .setTitle("⚠️ Floating Window Error (Debug Mode)")
                    .setView(scrollView)
                    .setPositiveButton(copyText) { _, _ ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("Error", errorDetails)
                        clipboard.setPrimaryClip(clip)
                        android.widget.Toast.makeText(this@FloatingWindowService, copiedText, android.widget.Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton(closeText, null)
                    .create()

                dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                dialog.show()
            }
        }

        @JavascriptInterface
        fun openMainActivityForTask(taskId: Long) {
            AppLogger.log(this@FloatingWindowService, "[CAM_FLOW] FloatingWebAppInterface.openMainActivityForTask taskId=$taskId")
            val intent = Intent(this@FloatingWindowService, MainActivity::class.java).apply {
                putExtra("open_camera_for_task_id", taskId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            this@FloatingWindowService.startActivity(intent)
        }
    }
}

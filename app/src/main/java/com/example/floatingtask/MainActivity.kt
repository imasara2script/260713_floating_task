package com.example.floatingtask

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import android.util.Log
import android.view.LayoutInflater
import android.widget.EditText
import androidx.activity.OnBackPressedCallback
import android.widget.Toast
import java.security.MessageDigest

class MainActivity : AppCompatActivity(), 
    WebTaskActionHandler.TaskActionListener, 
    WebSettingsHandler.SettingsActionListener,
    WebMediaHandler.MediaActionListener,
    WebUIHandler.UIActionListener {

    private var pendingTaskCount = 0
    private var isPageLoaded = false
    private var pendingOpenCameraTaskId: Long = -1L
    private lateinit var adCoinHandler: WebAdCoinHandler
    private lateinit var taskActionHandler: WebTaskActionHandler
    private lateinit var settingsHandler: WebSettingsHandler
    private lateinit var mediaHandler: WebMediaHandler
    private lateinit var uiHandler: WebUIHandler
    private var overlayPermissionDialog: AlertDialog? = null
    private var backPressedTime: Long = 0

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val webView: WebView = findViewById(R.id.webView)
            if (!isPageLoaded) return
            
            when (intent?.action) {
                "com.example.floatingtask.DATA_CHANGED" -> {
                    webView.evaluateJavascript("refreshData();", null)
                }
                "com.example.floatingtask.POSITION_CHANGED" -> {
                    val x = intent.getIntExtra("x", 0)
                    val y = intent.getIntExtra("y", 0)
                    val isExpanded = intent.getBooleanExtra("isExpanded", false)
                    webView.evaluateJavascript("onFloatingPositionChanged($x, $y, $isExpanded);", null)
                }
                "com.example.floatingtask.SWITCH_TAB" -> {
                    val tab = intent.getStringExtra("tab")
                    if (tab != null) {
                        webView.evaluateJavascript("switchTab('$tab');", null)
                    }
                }
            }
        }
    }

    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_DATE_CHANGED) {
                val webView: WebView = findViewById(R.id.webView)
                if (isPageLoaded) {
                    webView.evaluateJavascript("if (typeof checkDailyReset === 'function') checkDailyReset(); refreshData();", null)
                }
            }
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Settings.canDrawOverlays(this)) {
            overlayPermissionDialog?.dismiss()
            overlayPermissionDialog = null
            startFloatingService(isSettingsMode = false)
        }
    }

    private var dataToBackup: String? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri?.let {
            contentResolver.openOutputStream(it)?.use { outputStream ->
                dataToBackup?.let { data ->
                    outputStream.write(data.toByteArray())
                }
            }
            dataToBackup = null
        }
    }

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            val fileName = getFileName(it) ?: "Unknown"
            contentResolver.openInputStream(it)?.use { inputStream ->
                val reader = inputStream.bufferedReader()
                val content = reader.readText()
                val webView: WebView = findViewById(R.id.webView)
                // バッククォートやエスケープ文字を処理
                val escapedContent = content.replace("\\", "\\\\")
                    .replace("`", "\\`")
                    .replace("$", "\\$")
                val escapedFileName = fileName.replace("`", "\\`").replace("$", "\\$")
                webView.evaluateJavascript("applyRestoredData(`$escapedContent`, `$escapedFileName`);", null)
            }
        }
    }

    private var filePathCallback: android.webkit.ValueCallback<Array<Uri>>? = null
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uriList = mutableListOf<Uri>()
            result.data?.dataString?.let { uriList.add(Uri.parse(it)) }
            result.data?.data?.let { if (!uriList.contains(it)) uriList.add(it) }
            result.data?.clipData?.let { clipData ->
                for (i in 0 until clipData.itemCount) {
                    val uri = clipData.getItemAt(i).uri
                    if (!uriList.contains(uri)) uriList.add(uri)
                }
            }
            if (uriList.isNotEmpty()) {
                filePathCallback?.onReceiveValue(uriList.toTypedArray())
            } else {
                filePathCallback?.onReceiveValue(null)
            }
        } else {
            filePathCallback?.onReceiveValue(null)
        }
        filePathCallback = null
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex != -1) {
                        result = cursor.getString(columnIndex)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }

    private var activePhotoFile: java.io.File? = null

    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && activePhotoFile != null && activePhotoFile!!.exists()) {
            val fileUrl = "file://" + activePhotoFile!!.absolutePath
            val webView: WebView = findViewById(R.id.webView)
            webView.evaluateJavascript("if (typeof window.onMediaCaptured === 'function') window.onMediaCaptured('${fileUrl.replace("'", "\\'")}', 'image');", null)
        }
    }

    private val recordVideoLauncher = registerForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        if (success && activePhotoFile != null && activePhotoFile!!.exists()) {
            val fileUrl = "file://" + activePhotoFile!!.absolutePath
            val webView: WebView = findViewById(R.id.webView)
            webView.evaluateJavascript("if (typeof window.onMediaCaptured === 'function') window.onMediaCaptured('${fileUrl.replace("'", "\\'")}', 'video');", null)
        }
    }

    override fun onTakePhoto(uri: Uri, file: java.io.File) {
        activePhotoFile = file
        runOnUiThread {
            takePhotoLauncher.launch(uri)
        }
    }

    override fun onRecordVideo(uri: Uri, file: java.io.File) {
        activePhotoFile = file
        runOnUiThread {
            recordVideoLauncher.launch(uri)
        }
    }

    private val openDocumentTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let { treeUri ->
            val count = mediaHandler.exportMediaToDirectory(treeUri)
            val webView: WebView = findViewById(R.id.webView)
            webView.evaluateJavascript("onMediaExported($count);", null)
        }
    }

    override fun onExportMedia() {
        runOnUiThread {
            openDocumentTreeLauncher.launch(null)
        }
    }

    private val ringtonePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val webView: WebView = findViewById(R.id.webView)
            if (uri != null) {
                val ringtone = android.media.RingtoneManager.getRingtone(this, uri)
                val title = ringtone.getTitle(this)
                webView.evaluateJavascript("onRingtoneSelected('$uri', '${title.replace("'", "\\'") }');", null)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashHandler.init(this)
        AppLogger.log(this, "MainActivity onCreate")
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val webView: WebView = findViewById(R.id.webView)
        WebView.setWebContentsDebuggingEnabled(true)
        
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true

        @Suppress("DEPRECATION")
        webView.settings.allowFileAccessFromFileURLs = true
        @Suppress("DEPRECATION")
        webView.settings.allowUniversalAccessFromFileURLs = true

        webView.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        MelodyPlayer.setMaxMelodyDuration(prefs.getInt("maxMelodyDuration", 600))
        MelodyPlayer.setMelodyCountPlayStyle(prefs.getString("melodyCountPlayStyle", "repeat_single") ?: "repeat_single")

        adCoinHandler = WebAdCoinHandler(this, webView)
        val permissionHandler = WebPermissionHandler(this)
        taskActionHandler = WebTaskActionHandler(this, permissionHandler, this)
        settingsHandler = WebSettingsHandler(this, adCoinHandler, this)
        mediaHandler = WebMediaHandler(this, this)
        uiHandler = WebUIHandler(this, this)
        
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                consoleMessage?.let {
                    android.util.Log.d("WebViewConsole", "${it.message()} -- From line ${it.lineNumber()} of ${it.sourceId()}")
                }
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: android.webkit.ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                try {
                    val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT)
                    intent.addCategory(Intent.CATEGORY_OPENABLE)
                    intent.type = "*/*"
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                        "text/html",
                        "text/css",
                        "text/plain",
                        "application/javascript",
                        "text/javascript",
                        "application/json",
                        "*/*"
                    ))
                    fileChooserLauncher.launch(intent)
                } catch (e: Exception) {
                    filePathCallback = null
                    return false
                }
                return true
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                isPageLoaded = true
                if (url?.contains("index.html") == true) {
                    webView.evaluateJavascript("checkDailyReset();", null)
                }
                checkTriggerUnlockLimitAd()
                if (pendingOpenCameraTaskId != -1L) {
                    val tid = pendingOpenCameraTaskId
                    pendingOpenCameraTaskId = -1L
                    webView.evaluateJavascript("if (typeof openMediaAttachmentModalForTaskId === 'function') openMediaAttachmentModalForTaskId($tid);", null)
                }
            }
        }

        if (permissionHandler.allEssentialPermissionsGranted()) {
            checkAndLoadInitialUrl(webView)
        } else {
            webView.loadUrl("file:///android_asset/permissions.html")
        }

        if (intent?.action == "ACTION_SHOW_STOP_MELODY") {
            showStopMelodyDialog()
        }

        // AdMobの初期化
        MobileAds.initialize(this) {
            AppLogger.log(this, "AdMob initialized")
            if (adCoinHandler.getAdLoadTiming() == "startup") {
                adCoinHandler.loadRewardedAd()
            }
        }
        
        val adView: AdView = findViewById(R.id.adView)
        if (adCoinHandler.isBannerHiddenEffective()) {
            adView.visibility = View.GONE
        } else {
            adView.visibility = View.VISIBLE
            val adRequest = AdRequest.Builder().build()
            adView.loadAd(adRequest)
        }

        // 毎日 AM 0:00 のリセットアラームと正午のチェックアラームをスケジュール
        AlarmScheduler.scheduleMidnightAlarm(this)
        AlarmScheduler.scheduleNoonAlarm(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val webView: WebView = findViewById(R.id.webView)
                webView.evaluateJavascript("handleBack()") { result ->
                    if (result == "false" || result == "null") {
                        if (backPressedTime + 3000 > System.currentTimeMillis()) {
                            // 3秒以内に再度押された場合は終了
                            isEnabled = false
                            onBackPressedDispatcher.onBackPressed()
                            isEnabled = true
                        } else {
                            // 1回目はメッセージを表示
                            Toast.makeText(
                                this@MainActivity,
                                "もう一度バックボタンを押すとアプリを終了します",
                                Toast.LENGTH_SHORT
                            ).show()
                            backPressedTime = System.currentTimeMillis()
                        }
                    }
                }
            }
        })

        // ブロードキャストレシーバーの登録
        val filter = IntentFilter().apply {
            addAction("com.example.floatingtask.DATA_CHANGED")
            addAction("com.example.floatingtask.POSITION_CHANGED")
            addAction("com.example.floatingtask.SWITCH_TAB")
        }
        ContextCompat.registerReceiver(
            this,
            dataChangeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val dateFilter = IntentFilter(Intent.ACTION_DATE_CHANGED)
        ContextCompat.registerReceiver(
            this,
            dateChangeReceiver,
            dateFilter,
            ContextCompat.RECEIVER_EXPORTED,
        )

        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("EXTRA_SHOW_FLOATING", false) == true) {
            AppLogger.log(this, "MainActivity: EXTRA_SHOW_FLOATING received")
            startFloatingService(false)
        }
        val tid = intent?.getLongExtra("open_camera_for_task_id", -1L) ?: -1L
        AppLogger.log(this, "[CAM_FLOW] handleIntent tid=$tid, isPageLoaded=$isPageLoaded")
        if (tid != -1L) {
            pendingOpenCameraTaskId = tid
            if (isPageLoaded) {
                pendingOpenCameraTaskId = -1L
                val webView: WebView = findViewById(R.id.webView)
                webView.evaluateJavascript("if (typeof openMediaAttachmentModalForTaskId === 'function') openMediaAttachmentModalForTaskId($tid);", null)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(dataChangeReceiver)
        } catch (e: Exception) {}
        try {
            unregisterReceiver(dateChangeReceiver)
        } catch (e: Exception) {}
    }

    override fun onPendingTaskCountChanged(count: Int) {
        pendingTaskCount = count
    }

    override fun startFloatingService(isSettingsMode: Boolean) {
        val intent = Intent(this, FloatingWindowService::class.java)
        intent.action = "ACTION_SHOW"
        intent.putExtra("IS_SETTINGS_MODE", isSettingsMode)
        startForegroundService(intent)
    }

    override fun onPremiumUnlocked() {
        runOnUiThread {
            val adView: AdView = findViewById(R.id.adView)
            adView.visibility = View.GONE
            val webView: WebView = findViewById(R.id.webView)
            webView.evaluateJavascript("location.reload();", null)
        }
    }

    override fun onPickRingtone(intent: Intent) {
        ringtonePickerLauncher.launch(intent)
    }

    override fun onBackupData(fileName: String, jsonData: String, type: String) {
        dataToBackup = jsonData
        createDocumentLauncher.launch(fileName)
    }

    override fun onRestoreData() {
        openDocumentLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
    }

    override fun onShowKeyboard() {
        runOnUiThread {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            val webView: WebView = findViewById(R.id.webView)
            imm.showSoftInput(webView, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
    }

    override fun onOpenHistory() {
        runOnUiThread {
            val intent = Intent(this, MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
            
            val webView: WebView = findViewById(R.id.webView)
            webView.evaluateJavascript("switchTab('history');", null)
        }
    }

    override fun onDurationSelected(h: String, m: String, s: String) {
        val webView: WebView = findViewById(R.id.webView)
        webView.evaluateJavascript("onDurationSelected('$h', '$m', '$s');", null)
    }

    override fun onDurationPickerDismissed() {
        val webView: WebView = findViewById(R.id.webView)
        webView.evaluateJavascript("onDurationPickerDismissed();", null)
    }

    override fun onPeriodSelected(y: String, m: String, w: String, d: String) {
        val webView: WebView = findViewById(R.id.webView)
        webView.evaluateJavascript("onPeriodSelected('$y', '$m', '$w', '$d');", null)
    }

    override fun onPeriodPickerDismissed() {
        val webView: WebView = findViewById(R.id.webView)
        webView.evaluateJavascript("onPeriodPickerDismissed();", null)
    }

    override fun onNativeConfirmResult(callbackId: String, result: Boolean) {
        val webView: WebView = findViewById(R.id.webView)
        webView.evaluateJavascript("window.onNativeConfirmResult('$callbackId', $result);", null)
    }

    @Suppress("unused")
    inner class WebAppInterface(private val mContext: Context) {
        private val logHandler = WebLogHandler(mContext)
        private val permissionHandler = WebPermissionHandler(mContext)

        @JavascriptInterface
        fun readAssetFile(fileName: String): String {
            return try {
                val safeName = fileName.replace("..", "").replace("/", "").replace("\\", "")
                mContext.assets.open(safeName).bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                "Error reading asset: ${e.message}"
            }
        }

        @JavascriptInterface
        fun isLoggingEnabled(): Boolean = logHandler.isLoggingEnabled()

        @JavascriptInterface
        fun setLoggingEnabled(enabled: Boolean) = logHandler.setLoggingEnabled(enabled)

        @JavascriptInterface
        fun getLogContent(): String = logHandler.getLogContent()

        @JavascriptInterface
        fun shareLog() = logHandler.shareLog()

        @JavascriptInterface
        fun shareText(title: String, text: String) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            mContext.startActivity(chooser)
        }

        @JavascriptInterface
        fun clearLog() = logHandler.clearLog()

        @JavascriptInterface
        fun getLogSize(): Double = logHandler.getLogSize()

        @JavascriptInterface
        fun logComment(comment: String) = logHandler.logComment(comment)

        @JavascriptInterface
        fun logToAppLog(message: String) = logHandler.logToAppLog(message)

        @JavascriptInterface
        fun logSystemStatus() = logHandler.logSystemStatus()

        @JavascriptInterface
        fun testIntervalNotification() = taskActionHandler.testIntervalNotification()

        @JavascriptInterface
        fun showKeyboard() = uiHandler.showKeyboard()

        @JavascriptInterface
        fun startFloatingWindow() {
            if (!permissionHandler.checkOverlayPermissionGranted()) {
                AppLogger.log(this@MainActivity, "startFloatingWindow: Overlay permission not granted. Skipping without automatic redirect.")
            } else {
                taskActionHandler.startFloatingWindow()
            }
        }

        @JavascriptInterface
        fun checkOverlayPermissionGranted(): Boolean = permissionHandler.checkOverlayPermissionGranted()

        @JavascriptInterface
        fun requestOverlayPermission() {
            runOnUiThread {
                launchOverlayPermissionSettings()
            }
        }

        @JavascriptInterface
        fun launchOverlayPermissionSettings() {
            runOnUiThread {
                overlayPermissionLauncher.launch(permissionHandler.getOverlayPermissionIntent())
            }
        }

        @JavascriptInterface
        fun stopFloatingWindow() = taskActionHandler.stopFloatingWindow()

        @JavascriptInterface
        fun setReminderAlarms(taskId: Long, taskText: String, jsonReminders: String) =
            taskActionHandler.setReminderAlarms(taskId, taskText, jsonReminders)

        @JavascriptInterface
        fun updateTaskCompletionState(taskId: Long, isCompleted: Boolean) =
            taskActionHandler.updateTaskCompletionState(taskId, isCompleted)

        @JavascriptInterface
        fun checkMissedAlarms(jsonTasks: String): String =
            taskActionHandler.checkMissedAlarms(jsonTasks)

        @JavascriptInterface
        fun getPendingHistoryItems(): String =
            taskActionHandler.getPendingHistoryItems()

        @JavascriptInterface
        fun testReminderNotification(taskText: String, message: String) =
            taskActionHandler.testReminderNotification(taskText, message)

        @JavascriptInterface
        fun onDataChanged() = taskActionHandler.onDataChanged()

        @JavascriptInterface
        fun openMainActivity() {
            val intent = Intent(mContext, MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            mContext.startActivity(intent)
        }

        @JavascriptInterface
        fun openMainActivityForTask(taskId: Long) {
            AppLogger.log(this@MainActivity, "[CAM_FLOW] WebAppInterface.openMainActivityForTask taskId=$taskId")
            val intent = Intent(mContext, MainActivity::class.java).apply {
                putExtra("open_camera_for_task_id", taskId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            mContext.startActivity(intent)
        }

        @JavascriptInterface
        fun openHistory() = uiHandler.openHistory()

        @JavascriptInterface
        fun toggleExpand(expanded: Boolean) = taskActionHandler.toggleExpand(expanded)

        @JavascriptInterface
        fun updatePendingTaskCount(count: Int) = taskActionHandler.updatePendingTaskCount(count)

        @JavascriptInterface
        fun checkBatteryOptimizationExempt(): Boolean = permissionHandler.checkBatteryOptimizationExempt()

        @JavascriptInterface
        fun requestBatteryOptimizationExemption() {
            runOnUiThread {
                try {
                    val isExempt = permissionHandler.checkBatteryOptimizationExempt()
                    val intent = if (isExempt) {
                        // 既に許可済みの場合は、確認のために一覧画面を開く
                        permissionHandler.getBatteryOptimizationSettingsIntent()
                    } else {
                        // 未許可の場合は、直接の許可リクエストを試行
                        permissionHandler.getBatteryOptimizationIntent()
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    mContext.startActivity(intent)
                } catch (e: Exception) {
                    AppLogger.log(mContext, "Error requesting battery optimization exemption: ${e.message}")
                    try {
                        // 直接のリクエストが失敗した場合はフォールバックとして一覧画面を開く
                        val fallbackIntent = permissionHandler.getBatteryOptimizationSettingsIntent()
                        fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        mContext.startActivity(fallbackIntent)
                    } catch (e2: Exception) {
                        AppLogger.log(mContext, "Fallback to battery optimization settings failed: ${e2.message}")
                    }
                }
            }
        }

        @JavascriptInterface
        fun checkNotificationPermissionGranted(): Boolean = permissionHandler.checkNotificationPermissionGranted()

        @JavascriptInterface
        fun requestNotificationPermission() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val permission = Manifest.permission.POST_NOTIFICATIONS
                    if (shouldShowRequestPermissionRationale(permission)) {
                        requestPermissionLauncher.launch(permission)
                    } else {
                        val prefs = mContext.getSharedPreferences("prefs", MODE_PRIVATE)
                        val requested = prefs.getBoolean("notif_permission_requested", false)
                        
                        if (!requested) {
                            prefs.edit { putBoolean("notif_permission_requested", true) }
                            requestPermissionLauncher.launch(permission)
                        } else {
                            launchNotificationSettings()
                        }
                    }
                } else {
                    launchNotificationSettings()
                }
            }
        }

        @JavascriptInterface
        fun launchNotificationSettings() {
            runOnUiThread {
                try {
                    val intent = permissionHandler.getNotificationSettingsIntent()
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    mContext.startActivity(intent)
                } catch (e: Exception) {
                    AppLogger.log(mContext, "Error launching notification settings: ${e.message}")
                    val intent = permissionHandler.getAppDetailsSettingsIntent()
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    mContext.startActivity(intent)
                }
            }
        }

        @JavascriptInterface
        fun checkExactAlarmPermission(): Boolean = permissionHandler.checkExactAlarmPermission()

        @JavascriptInterface
        fun openExactAlarmSettings() {
            permissionHandler.getExactAlarmSettingsIntent()?.let {
                mContext.startActivity(it)
            }
        }

        @JavascriptInterface
        fun showDurationPicker(h: String, m: String, s: String) =
            uiHandler.showDurationPicker(h, m, s)

        @JavascriptInterface
        fun showPeriodPicker(y: String, m: String, w: String, d: String) =
            uiHandler.showPeriodPicker(y, m, w, d)

        @JavascriptInterface
        fun showConfirmDialog(title: String, message: String, callbackId: String) =
            uiHandler.showConfirmDialog(title, message, callbackId)

        @JavascriptInterface
        fun setIntervalAlarm(minutes: Int) = taskActionHandler.setIntervalAlarm(minutes)

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String) =
            taskActionHandler.setTimerAlarm(taskId, taskText, durationMs, melody, melodyMode, "alarm")

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String, audioAttribute: String) =
            taskActionHandler.setTimerAlarm(taskId, taskText, durationMs, melody, melodyMode, audioAttribute)

        @JavascriptInterface
        fun setTimerAlarm(taskId: Long, taskText: String, durationMs: Long, melody: String, melodyMode: String, audioAttribute: String, melodyCount: Int, melodyDurationSec: Int) =
            taskActionHandler.setTimerAlarm(taskId, taskText, durationMs, melody, melodyMode, audioAttribute, melodyCount, melodyDurationSec)

        @JavascriptInterface
        fun pickRingtone() = mediaHandler.pickRingtone()

        @JavascriptInterface
        fun updateFloatingSettingsExtended(
            cX: Int, cY: Int, cScale: Float, showEmpty: Boolean, moveC: Boolean,
            eX: Int, eY: Int, eScale: Float, moveE: Boolean,
            width: Int, height: Int, showClose: Boolean,
            displayTaskCount: Int, scrollTaskCount: Int,
            showCheckedToggle: Boolean, scrollButtonType: String,
            allowDrag: Boolean, allowDragCollapsed: Boolean,
            showHistoryButton: Boolean, navType: String, keepService: Boolean,
            menuActionDelay: Int, checkedHideDelay: Int,
            expandOnUnlock: Boolean,
            expandOnMelody: Boolean = false,
            isCustomized: Boolean = true,
            collapsedTimerFormat: String = "default"
        ) = settingsHandler.updateFloatingSettingsExtended(
            cX, cY, cScale, showEmpty, moveC,
            eX, eY, eScale, moveE,
            width, height, showClose,
            displayTaskCount, scrollTaskCount,
            showCheckedToggle, scrollButtonType,
            allowDrag, allowDragCollapsed,
            showHistoryButton, navType, keepService,
            menuActionDelay, checkedHideDelay,
            expandOnUnlock,
            expandOnMelody,
            isCustomized,
            collapsedTimerFormat
        )

        @JavascriptInterface
        fun updateFloatingSettings(x: Int, y: Int, width: Int, height: Int, scale: Float) =
            settingsHandler.updateFloatingSettings(x, y, width, height, scale)

        @JavascriptInterface
        fun getDisplayMetrics(): String = settingsHandler.getDisplayMetrics()

        @JavascriptInterface
        fun getAudioVolumeInfo(): String = settingsHandler.getAudioVolumeInfo()

        @JavascriptInterface
        fun setAudioVolume(streamTypeStr: String, volume: Int): Boolean = settingsHandler.setAudioVolume(streamTypeStr, volume)

        @JavascriptInterface
        fun backupData(jsonData: String, type: String) = mediaHandler.backupData(jsonData, type)

        @JavascriptInterface
        fun restoreData() = mediaHandler.restoreData()

        @JavascriptInterface
        fun setAdLoadTiming(timing: String) = adCoinHandler.setAdLoadTiming(timing)

        @JavascriptInterface
        fun getAdLoadTiming(): String = adCoinHandler.getAdLoadTiming()

        @JavascriptInterface
        fun getAdStockCount(): Int = adCoinHandler.getAdStockCount()

        @JavascriptInterface
        fun setAdStockCount(count: Int) = adCoinHandler.setAdStockCount(count)

        @JavascriptInterface
        fun showRewardedAd() {
            adCoinHandler.showRewardedAdWithType("limit")
        }

        @JavascriptInterface
        fun showRewardedAdWithType(type: String) {
            adCoinHandler.showRewardedAdWithType(type)
        }

        @JavascriptInterface
        fun showRewardedAdForCoin() {
            adCoinHandler.showRewardedAdWithType("coin")
        }

        @JavascriptInterface
        fun getCoins(): Int = adCoinHandler.getCoins()

        @JavascriptInterface
        fun getRemainingDailyAdCount(): Int = adCoinHandler.getRemainingDailyAdCount()

        @JavascriptInterface
        fun canEarnCoinToday(): Boolean = adCoinHandler.canEarnCoinToday()

        @JavascriptInterface
        fun earnCoin(): Int = adCoinHandler.earnCoin()

        @JavascriptInterface
        fun consumeCoin(): Boolean = adCoinHandler.consumeCoin()

        @JavascriptInterface
        fun consumeCoinAmount(amount: Int): Boolean = adCoinHandler.consumeCoinAmount(amount)

        @JavascriptInterface
        fun unlockLimitByCoin(): Boolean = adCoinHandler.unlockLimitByCoin()

        @JavascriptInterface
        fun checkDailyCoinBonus(): Boolean = adCoinHandler.checkDailyCoinBonus()

        @JavascriptInterface
        fun isRewardedAdReady(): Boolean = adCoinHandler.isRewardedAdReady()

        @JavascriptInterface
        fun getCoinCost(featureKey: String): Int = adCoinHandler.getCoinCost(featureKey)

        @JavascriptInterface
        fun getCoinConfigs(): String = adCoinHandler.getCoinConfigs()

        @JavascriptInterface
        fun isRewardedAdLoading(): Boolean = adCoinHandler.isRewardedAdLoading()

        @JavascriptInterface
        fun getRewardedAdExpiryTime(): Long = adCoinHandler.getRewardedAdExpiryTime()

        @JavascriptInterface
        fun isTaskLimitUnlocked(): Boolean = adCoinHandler.isTaskLimitUnlocked()

        @JavascriptInterface
        fun isPremium(): Boolean = adCoinHandler.isAdFree

        @JavascriptInterface
        fun hideBannerByCoin(days: Int, cost: Int = 0): Boolean = adCoinHandler.hideBannerByCoin(days, cost)

        @JavascriptInterface
        fun boostAdLimitByCoin(days: Int, cost: Int = 0): Boolean = adCoinHandler.boostAdLimitByCoin(days, cost)

        @JavascriptInterface
        fun getMaxDailyAdCount(): Int = adCoinHandler.getMaxDailyAdCount()

        @JavascriptInterface
        fun getBannerHideExpiry(): Long = adCoinHandler.getBannerHideExpiry()

        @JavascriptInterface
        fun getAdLimitBoostExpiry(): Long = adCoinHandler.getAdLimitBoostExpiry()

        @JavascriptInterface
        fun submitUnlockCode(code: String): Boolean = settingsHandler.submitUnlockCode(code)

        @JavascriptInterface
        fun loadCustomHtml(code: String): Boolean {
            return try {
                val customDir = java.io.File(mContext.filesDir, "custom_html")
                if (!customDir.exists()) {
                    customDir.mkdirs()
                }
                val customFile = java.io.File(customDir, "custom_design.html")
                customFile.writeText(code)

                val prefs = mContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
                prefs.edit().putString(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH, customFile.absolutePath).apply()

                runOnUiThread {
                    val webView: WebView = findViewById(R.id.webView)
                    webView.loadUrl("file://" + customFile.absolutePath)
                }
                true
            } catch (e: Exception) {
                AppLogger.log(mContext, "Error loading custom html: ${e.message}")
                false
            }
        }

        @JavascriptInterface
        fun resetToDefaultHtml() {
            val prefs = mContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            prefs.edit().remove(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH).apply()
            runOnUiThread {
                val webView: WebView = findViewById(R.id.webView)
                webView.loadUrl(AppDefaults.WebDefaults.DEFAULT_HTML_PATH)
            }
        }

        @JavascriptInterface
        fun getCustomHtmlPath(): String {
            val prefs = mContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            return prefs.getString(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH, "") ?: ""
        }

        @JavascriptInterface
        fun deactivatePremium() {
            adCoinHandler.setAdFree(false)
        }

        @JavascriptInterface
        fun setAppLanguage(languageCode: String) {
            runOnUiThread {
                settingsHandler.setAppLanguage(languageCode)
            }
        }

        @JavascriptInterface
        fun getSystemLanguage(): String = settingsHandler.getSystemLanguage()

        @JavascriptInterface
        fun setHistorySetting(key: String, value: String) = settingsHandler.setHistorySetting(key, value)

        @JavascriptInterface
        fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm") = mediaHandler.playMelody(melody, looping, audioAttribute)

        @JavascriptInterface
        fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm", melodyMode: String = "count", melodyCount: Int = 1, melodyDurationSec: Int = 300) = mediaHandler.playMelody(melody, looping, audioAttribute, melodyMode, melodyCount, melodyDurationSec)

        @JavascriptInterface
        fun stopMelody() {
            val taskId = MelodyPlayer.currentTaskId
            val taskText = MelodyPlayer.currentTaskText
            MelodyPlayer.stop()

            val manager = mContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.cancelAll()

            if (taskId != -1L) {
                PendingHistoryManager.addPendingHistory(mContext, taskId, taskText, "ストップ", "stop")
            }
        }

        @JavascriptInterface
        fun setMelodyAudioAttribute(attr: String) {
            val prefs = mContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("melodyAudioAttribute", attr).apply()
        }

        @JavascriptInterface
        fun getCurrentPosition(): Int = MelodyPlayer.getCurrentPosition()

        @JavascriptInterface
        fun getDuration(): Int = MelodyPlayer.getDuration()

        @JavascriptInterface
        fun setSnoozeDuration(minutes: Int) {
            val prefs = mContext.getSharedPreferences("prefs", MODE_PRIVATE)
            prefs.edit { putInt("snoozeDuration", minutes) }
        }

        @JavascriptInterface
        fun setMaxMelodyDuration(seconds: Int) {
            val prefs = mContext.getSharedPreferences("prefs", MODE_PRIVATE)
            prefs.edit().putInt("maxMelodyDuration", seconds).apply()
            MelodyPlayer.setMaxMelodyDuration(seconds)
        }

        @JavascriptInterface
        fun setMelodyCountPlayStyle(style: String) {
            val prefs = mContext.getSharedPreferences("prefs", MODE_PRIVATE)
            prefs.edit().putString("melodyCountPlayStyle", style).apply()
            MelodyPlayer.setMelodyCountPlayStyle(style)
        }

        @JavascriptInterface
        fun schedulePendingTaskNotifications(jsonStr: String) = settingsHandler.schedulePendingTaskNotifications(jsonStr)

        @JavascriptInterface
        fun getLastNativeError(): String = CrashHandler.getLastNativeError(mContext) ?: ""

        @JavascriptInterface
        fun clearLastNativeError() = CrashHandler.clearLastNativeError(mContext)

        @JavascriptInterface
        fun saveAutoBackup(jsonData: String) = mediaHandler.saveAutoBackup(jsonData)

        @JavascriptInterface
        fun loadAutoBackup(timestamp: String?): String = mediaHandler.loadAutoBackup(if (timestamp == "") null else timestamp) ?: ""

        @JavascriptInterface
        fun getAutoBackupList(): String = mediaHandler.getAutoBackupList()

        @JavascriptInterface
        fun getAutoBackupCount(): Int = mediaHandler.getAutoBackupCount()

        @JavascriptInterface
        fun setAutoBackupCount(count: Int) = mediaHandler.setAutoBackupCount(count)

        @JavascriptInterface
        fun getLastAutoBackupTime(): Long = mediaHandler.getLastAutoBackupTime()

        @JavascriptInterface
        fun isAutoBackupEnabled(): Boolean = mediaHandler.isAutoBackupEnabled()

        @JavascriptInterface
        fun setAutoBackupEnabled(enabled: Boolean) = mediaHandler.setAutoBackupEnabled(enabled)

        @JavascriptInterface
        fun openExternalUrl(url: String) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                mContext.startActivity(intent)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error opening URL: $url", e)
            }
        }

        @JavascriptInterface
        fun takePhoto() = mediaHandler.takePhoto()

        @JavascriptInterface
        fun recordVideo() = mediaHandler.recordVideo()

        @JavascriptInterface
        fun getMediaFileInfo(url: String): String = mediaHandler.getMediaFileInfo(url)

        @JavascriptInterface
        fun getMediaStorageSize(): Long = mediaHandler.getMediaStorageSize()

        @JavascriptInterface
        fun shareMedia(url: String) = mediaHandler.shareMedia(url)

        @JavascriptInterface
        fun deleteMediaFile(url: String): Boolean = mediaHandler.deleteMediaFile(url)

        @JavascriptInterface
        fun deleteAllMediaFiles(): Int = mediaHandler.deleteAllMediaFiles()

        @JavascriptInterface
        fun exportMedia() = mediaHandler.exportMedia()

        @JavascriptInterface
        fun checkCameraPermissionGranted(): Boolean = permissionHandler.checkCameraPermissionGranted()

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

            val manager = mContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.cancelAll()

            if (taskId != -1L) {
                val prefs = mContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
                val snoozeMinutes = prefs.getInt("snoozeDuration", 5)

                AlarmScheduler.scheduleTimerAlarm(mContext, taskId, taskText, snoozeMinutes * 60 * 1000L, melody, melodyMode, "alarm", melodyCount, melodyDurationSec)
                val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
                AlarmReceiver.showSnoozeStatusNotification(mContext, taskId, taskText, triggerAt)
                PendingHistoryManager.addPendingHistory(mContext, taskId, taskText, "スヌーズ(${snoozeMinutes}分)", "snooze")
            }
        }
    }

    private fun showStopMelodyDialog() {
        val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
        val taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: ""
        runOnUiThread {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("アラーム再生中")
                .setMessage("メロディが再生されています。停止しますか？")
                .setPositiveButton("⏹ 停止") { _, _ ->
                    MelodyPlayer.stop()
                    if (taskId != -1L) {
                        PendingHistoryManager.addPendingHistory(this, taskId, taskText, "ストップ", "stop")
                    }
                }
                .setCancelable(false)
                .show()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
        checkTriggerUnlockLimitAd()
        AppLogger.log(this, "MainActivity onNewIntent")
    }

    override fun onResume() {
        super.onResume()
        AppLogger.log(this, "MainActivity onResume")

        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        prefs.edit { putBoolean("isAppInForeground", true) }

        if (Settings.canDrawOverlays(this)) {
            overlayPermissionDialog?.dismiss()
            overlayPermissionDialog = null

            val intent = Intent(this, FloatingWindowService::class.java)
            intent.action = "ACTION_HIDE"
            startService(intent)
        }

        if (isPageLoaded) {
            val webView: WebView = findViewById(R.id.webView)
            webView.requestLayout()

            val permissionHandler = WebPermissionHandler(this)
            if (webView.url?.contains("permissions.html") == true) {
                val isFromSettings = webView.url?.contains("from=settings") == true
                if (permissionHandler.allEssentialPermissionsGranted() && !isFromSettings) {
                    webView.loadUrl("file:///android_asset/index.html")
                } else {
                    webView.evaluateJavascript("updateAllStatus();", null)
                }
            } else if (webView.url?.contains("index.html") == true) {
                webView.evaluateJavascript("if (typeof checkDailyReset === 'function') checkDailyReset(); refreshData();", null)
            }
            
            val adView: AdView = findViewById(R.id.adView)
            if (adCoinHandler.isBannerHiddenEffective()) {
                adView.visibility = View.GONE
            } else {
                adView.visibility = View.VISIBLE
            }
        }
        if (adCoinHandler.getAdLoadTiming() == "startup" && !adCoinHandler.isRewardedAdReady() && !adCoinHandler.isRewardedAdLoading()) {
            adCoinHandler.loadRewardedAd()
        }
        checkTriggerUnlockLimitAd()
    }

    fun updateBannerVisibility() {
        runOnUiThread {
            val adView: AdView = findViewById(R.id.adView)
            if (adCoinHandler.isBannerHiddenEffective()) {
                adView.visibility = View.GONE
            } else {
                adView.visibility = View.VISIBLE
                val adRequest = AdRequest.Builder().build()
                adView.loadAd(adRequest)
            }
        }
    }

    private fun checkTriggerUnlockLimitAd() {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        if (prefs.getBoolean("triggerUnlockLimitAd", false)) {
            prefs.edit().putBoolean("triggerUnlockLimitAd", false).apply()
            val webView: WebView = findViewById(R.id.webView)
            webView.postDelayed({
                webView.evaluateJavascript("pendingAction = 'unlock_limit';", null)
                adCoinHandler.loadRewardedAd()
                adCoinHandler.showRewardedAdWithType("limit")
            }, 300)
        }
    }

    override fun onPause() {
        super.onPause()
        AppLogger.log(this, "MainActivity onPause")

        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        prefs.edit { putBoolean("isAppInForeground", false) }

        val showWhenEmpty = prefs.getBoolean("showWhenEmpty", false)

        if (((pendingTaskCount > 0) || showWhenEmpty) && Settings.canDrawOverlays(this)) {
            startFloatingService(isSettingsMode = false)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppLogger.log(this, "MainActivity onTrimMemory: level=$level")
        AppLogger.logMemoryStatus(this, "onTrimMemory level=$level", "MainActivity")
    }

    override fun onLowMemory() {
        super.onLowMemory()
        AppLogger.log(this, "MainActivity onLowMemory")
        AppLogger.logMemoryStatus(this, "onLowMemory", "MainActivity")
    }

    private fun checkAndLoadInitialUrl(webView: WebView) {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val customPath = prefs.getString(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH, null)
        if (!customPath.isNullOrEmpty()) {
            val file = java.io.File(customPath)
            if (file.exists()) {
                showCustomFileStartupDialog(webView, file)
                return
            } else {
                prefs.edit().remove(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH).apply()
            }
        }
        webView.loadUrl(AppDefaults.WebDefaults.DEFAULT_HTML_PATH)
    }

    private fun showCustomFileStartupDialog(webView: WebView, file: java.io.File) {
        val options = arrayOf(
            "現在選択されているファイルの読み込みを継続する",
            "現在選択されているファイルのソースコードを表示",
            "assets/index.htmlを表示する設定に戻す"
        )
        AlertDialog.Builder(this)
            .setTitle("カスタムHTMLの読み込み設定")
            .setMessage("現在、assetsフォルダ外のファイル (${file.name}) が選択されています。")
            .setCancelable(false)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        webView.loadUrl("file://" + file.absolutePath)
                    }
                    1 -> {
                        showSourceCodeDialog(webView, file)
                    }
                    2 -> {
                        resetToDefaultHtmlNative(webView)
                    }
                }
            }
            .show()
    }

    private fun showSourceCodeDialog(webView: WebView, file: java.io.File) {
        val content = try {
            file.readText()
        } catch (e: Exception) {
            "Error reading file: ${e.message}"
        }

        val scrollView = android.widget.ScrollView(this)
        val textView = android.widget.TextView(this).apply {
            text = content
            setPadding(32, 32, 32, 32)
            setTextIsSelectable(true)
            typeface = android.graphics.Typeface.MONOSPACE
            textSize = 12f
        }
        scrollView.addView(textView)

        AlertDialog.Builder(this)
            .setTitle("ソースコード: ${file.name}")
            .setView(scrollView)
            .setPositiveButton("読み込みを継続") { _, _ ->
                webView.loadUrl("file://" + file.absolutePath)
            }
            .setNegativeButton("assets/index.htmlに戻す") { _, _ ->
                resetToDefaultHtmlNative(webView)
            }
            .setNeutralButton("閉じる") { _, _ ->
                showCustomFileStartupDialog(webView, file)
            }
            .show()
    }

    private fun resetToDefaultHtmlNative(webView: WebView) {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        prefs.edit().remove(AppDefaults.WebDefaults.PREF_KEY_CUSTOM_HTML_PATH).apply()
        webView.loadUrl(AppDefaults.WebDefaults.DEFAULT_HTML_PATH)
    }
}

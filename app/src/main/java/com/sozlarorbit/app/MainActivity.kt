package com.sozlarorbit.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.os.PowerManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

/** One app-wide alarm policy shared by every task kind, group, popup and retry. */
object AlarmModeCore {
    private const val PREFS = "orbit_alarm_mode"
    private const val KEY_ENABLED = "enabled"
    fun isEnabled(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
    fun isAutoPopupEnabled(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("auto_popup", true)
    fun setAutoPopup(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("auto_popup", enabled).apply()
    }
}

class MainActivity : Activity() {
    private companion object {
        const val REQUEST_SAVE = 601
        const val REQUEST_OPEN = 602
    }

    private lateinit var webView: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSave: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preserve a live practice session. Only recover a genuinely stale lock
        // left behind by a process death, then restore the durable reminder queue.
        ReminderScheduler.recoverStalePracticeLock(this)
        SchedulerManager(this).onSystemClockChanged()
        // Pop-up ishlashi uchun asosiy ruxsat.
        if (savedInstanceState == null && !Settings.canDrawOverlays(this)) AndroidBridge(this).openPermissionCenter()

        webView = WebView(this).apply {
            setBackgroundColor(android.graphics.Color.rgb(11, 18, 32))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            // WebView o'zi fayl tanlash oynasini ochmaydi.
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                    fileCallback?.onReceiveValue(null)
                    fileCallback = callback
                    val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                    return try { startActivityForResult(pick, REQUEST_OPEN); true }
                    catch (_: Exception) { fileCallback = null; false }
                }
            }
            webViewClient = WebViewClient()
            addJavascriptInterface(AndroidBridge(this@MainActivity), "Android")
        }
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    fun saveFile(name: String, content: String) {
        pendingSave = content
        val create = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if (name.endsWith(".json")) "application/json" else "text/plain")
            .putExtra(Intent.EXTRA_TITLE, name)
        try { startActivityForResult(create, REQUEST_SAVE) }
        catch (_: Exception) { pendingSave = null; Toast.makeText(this, "Fayl saqlash oynasi topilmadi.", Toast.LENGTH_LONG).show() }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_OPEN) {
            fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
            fileCallback = null
        } else if (requestCode == REQUEST_SAVE) {
            val content = pendingSave
            pendingSave = null
            val uri = data?.data
            if (resultCode != RESULT_OK || uri == null) return
            val saved = content != null && try {
                contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)); true } ?: false
            } catch (_: Exception) { false }
            Toast.makeText(this, if (saved) "Fayl saqlandi." else "Fayl saqlanmadi, qayta urinib ko‘ring.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onPause() {
        PracticeSessionRuntime.appVisible = false
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        PracticeSessionRuntime.appVisible = true
        // Reconcile wall-clock/timezone changes and re-arm the durable alarm.
        SchedulerManager(this).onSystemClockChanged()
        if (::webView.isInitialized) webView.evaluateJavascript("if(typeof App!=='undefined'){App.render();}", null)
    }

    @Deprecated("Deprecated in Android 13; retained for older devices")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}

class AndroidBridge(private val context: Context) {
    @JavascriptInterface
    fun saveFile(name: String, content: String) {
        if (context is MainActivity) context.runOnUiThread { context.saveFile(name, content) }
    }

    @JavascriptInterface
    fun copyText(text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("So‘zlar Orbit", text))
    }

    @JavascriptInterface
    fun setAlarmMode(enabled: Boolean) {
        AlarmModeCore.setEnabled(context, enabled)
    }

    @JavascriptInterface
    fun isAlarmModeEnabled(): Boolean = AlarmModeCore.isEnabled(context)

    @JavascriptInterface
    fun isAutoPopupEnabled(): Boolean = AlarmModeCore.isAutoPopupEnabled(context)

    @JavascriptInterface
    fun setAutoPopup(enabled: Boolean) {
        AlarmModeCore.setAutoPopup(context, enabled)
        ReminderScheduler.scheduleNext(context)
    }

    /** To'liq zanjirni sinash: signal -> popup. */
    @JavascriptInterface
    fun testReminder(seconds: Int) = ReminderScheduler.scheduleTest(context, seconds.coerceIn(5, 600))

    /** Xiaomi/Redmi: "fonda qalqib chiquvchi oyna" ruxsati alohida sahifada. */
    @JavascriptInterface
    fun openVendorPopupSettings() {
        if (context !is Activity) return
        context.runOnUiThread {
            try {
                context.startActivity(Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    .putExtra("extra_pkgname", context.packageName))
            } catch (_: Exception) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            }
        }
    }

    /** WebView'da brauzer ovozi ishlamaydi, shuning uchun Android ovozi ishlatiladi. */
    @JavascriptInterface
    fun speak(text: String) {
        if (context is PracticeOverlayActivity) context.speak(text)
    }

    @JavascriptInterface
    fun testOverlayPopup() {
        val intent = Intent(context, PracticeOverlayActivity::class.java)
            .putExtra(PracticeOverlayActivity.EXTRA_GROUP_ID, 0)
            .putExtra(PracticeOverlayActivity.EXTRA_TEST_MODE, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (context is Activity) context.runOnUiThread { context.startActivity(intent) } else context.startActivity(intent)
    }

    @JavascriptInterface
    fun openPracticePopup(groupId: Int) {
        val intent = Intent(context, PracticeOverlayActivity::class.java)
            .putExtra(PracticeOverlayActivity.EXTRA_GROUP_ID, groupId)
            .putExtra(PracticeOverlayActivity.EXTRA_MANUAL, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (context is Activity) {
            context.runOnUiThread { context.startActivity(intent) }
        } else {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    @JavascriptInterface
    fun reminderStatus(): String = ReminderScheduler.status(context)

    @JavascriptInterface
    fun upcomingReminders(): String = ReminderScheduler.upcoming(context)

    @JavascriptInterface
    fun showSnooze() {
        if (context is PracticeOverlayActivity) context.runOnUiThread { context.showSnoozeDialog() }
    }

    @JavascriptInterface
    fun closePracticePopup() {
        if (context is Activity) context.runOnUiThread { context.finish() }
    }

    @JavascriptInterface
    fun setActiveReminderTask(kind: String, groupId: Int) {
        val key = when (kind) { "error-batch", "difficult", "error" -> "group-errors"; "group" -> "group-$groupId"; else -> "" }
        if (key.isNotBlank() && context is PracticeOverlayActivity) context.claimTask(key)
    }

    @JavascriptInterface
    fun releaseReminderTask() {
        if (context is PracticeOverlayActivity) context.releaseTask()
    }

    @JavascriptInterface
    fun setSessionBusy(busy: Boolean) {
        if (context is PracticeOverlayActivity) context.onSessionBusyChanged(busy)
    }

    @JavascriptInterface
    fun completeReminderTask(kind: String, groupId: Int) {
        val key = when (kind) { "error-batch", "difficult", "error" -> "group-errors"; else -> "group-$groupId" }
        if (context is PracticeOverlayActivity) {
            context.onTaskMarkedCompleted(key)
            context.runOnUiThread { context.onReminderTaskCompleted(key) }
        } else {
            ReminderScheduler.markTaskCompleted(context, key)
        }
    }

    @JavascriptInterface
    fun setQuietHours(enabled: Boolean, start: Int, end: Int) {
        if (QuietHours.set(context, enabled, start, end)) ReminderScheduler.scheduleNext(context)
    }

    @JavascriptInterface
    fun setUnfinishedReminderMinutes(minutes: Int) {
        ReminderScheduler.setRetryMinutes(context, minutes.toLong())
    }

    @JavascriptInterface
    fun getUnfinishedReminderMinutes(): Int = ReminderScheduler.getRetryMinutes(context).toInt()

    @JavascriptInterface
    fun getActiveReminderTaskKey(): String = ReminderScheduler.activeTaskKey(context)

    /** Receives the complete durable due-time mirror from the existing JS SRS engines. */
    @JavascriptInterface
    fun syncReminderQueue(tasksJson: String) {
        ReminderScheduler.replaceTasks(context, tasksJson)
    }

    @JavascriptInterface
    fun syncOrbitGroups(groupsJson: String) {
        PersistenceManager(context).syncGroups(groupsJson)
    }

    @JavascriptInterface
    fun getOrbitGroupsSnapshot(): String = OrbitDatabase.get(context).readGroups().toString()

    @JavascriptInterface
    fun eventCount(type: String, days: Int): Int {
        val since = System.currentTimeMillis() - days * 86_400_000L
        return OrbitDatabase.get(context).readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM orbit_events WHERE event_type=? AND occurred_at>=?",
            arrayOf(type, since.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    @JavascriptInterface
    fun popupInfo(): String {
        val p = context.getSharedPreferences("orbit_popup_gap", Context.MODE_PRIVATE)
        val gap = p.getLong("popup_gap_minutes", 5L)
        val next = maxOf(ReminderScheduler.nextAttemptAt(context), p.getLong("last_popup_at", 0L) + gap * 60_000L)
        return "{\"gap\":$gap,\"next\":$next}"
    }

    @JavascriptInterface
    fun setPopupGap(minutes: Int) {
        context.getSharedPreferences("orbit_popup_gap", Context.MODE_PRIVATE)
            .edit().putLong("popup_gap_minutes", minutes.coerceIn(1, 60).toLong()).apply()
    }

    @JavascriptInterface
    fun snoozedUntil(key: String): String = OrbitDatabase.get(context).reminder(key).second.toString()

    @JavascriptInterface
    fun reconcileIntervals(groupsJson: String, queueSize: Int, queuedKeysJson: String): String =
        IntervalFreezeManager(context).reconcile(groupsJson, queueSize, queuedKeysJson)

    @JavascriptInterface
    fun reconcileStoredIntervals(): String = SchedulerManager(context).reconcileIntervals().toString()

    @JavascriptInterface
    fun isQueuedTask(taskKey: String): Boolean = ReminderScheduler.isQueuedTask(context, taskKey)

    @JavascriptInterface
    fun getOrbitEventCount(): Int = PersistenceManager(context).eventCount()

    @JavascriptInterface
    fun persistAppState(key: String, valueJson: String) {
        if (key.isNotBlank()) OrbitDatabase.get(context).setState(key, valueJson)
    }

    @JavascriptInterface
    fun getAppState(key: String): String = OrbitDatabase.get(context).getState(key) ?: ""

    /** Opens the next missing user-controlled permission. Android never permits silent grant-all. */
    @JavascriptInterface
    fun openPermissionCenter() {
        if (context !is Activity) return
        context.runOnUiThread {
            val missing = permissionSteps()
            if (missing.isEmpty()) {
                Toast.makeText(context, "Asosiy ruxsatlar yoqilgan.", Toast.LENGTH_LONG).show()
                return@runOnUiThread
            }
            val step = missing.first()
            AlertDialog.Builder(context)
                .setTitle("So‘zlar Orbit — ruxsatlar markazi")
                .setMessage(step.second)
                .setCancelable(true)
                .setPositiveButton("Sozlamalarni ochish") { _, _ -> launchPermissionStep(step.first) }
                .setNegativeButton("Keyinroq", null)
                .show()
        }
    }

    @JavascriptInterface
    fun getPermissionReport(): String {
        val overlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
        val battery = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName)
        val notifications = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val fullScreen = Build.VERSION.SDK_INT < 34 || try { context.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent() } catch (_: Exception) { false }
        return org.json.JSONObject().put("overlay", overlay)
            .put("exactAlarm", exact).put("batteryOptimizationExempt", battery)
            .put("notifications", notifications).put("fullScreenIntent", fullScreen).toString()
    }

    private fun permissionSteps(): List<Pair<String, String>> {
        val steps = mutableListOf<Pair<String, String>>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context))
            steps += "overlay" to "Boshqa ilovalar ustida suzuvchi mashq oynasini ko‘rsatish uchun ruxsat kerak."
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            steps += "notifications" to "Overlay bloklanganida zaxira bildirishnomani ko‘rsatish uchun bildirishnoma ruxsati kerak."
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms())
            steps += "exact" to "Eslatmalarni belgilangan vaqtda yetkazish uchun aniq signal ruxsati kerak."
        if (Build.VERSION.SDK_INT >= 34 && !context.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent())
            steps += "fullscreen" to "Android ruxsat bersa, to‘liq ekran eslatmasi uchun maxsus ruxsat kerak."
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !pm.isIgnoringBatteryOptimizations(context.packageName))
            steps += "battery" to "Fon eslatmalarining batareya tejash sababli kechikmasligi uchun istisno so‘raladi."
        return steps
    }

    private fun launchPermissionStep(step: String) {
        try {
            val uri = Uri.parse("package:${context.packageName}")
            val intent = when (step) {
                "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri)
                "exact" -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri)
                "fullscreen" -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, uri)
                "notifications" -> {
                    if (Build.VERSION.SDK_INT >= 33) (context as? Activity)?.requestPermissions(
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 603
                    )
                    return
                }
                "battery" -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, uri)
                else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
        }
    }

    @JavascriptInterface
    fun requestOverlayPermission() {
        openPermissionCenter()
    }

    @JavascriptInterface
    fun canDrawOverlays(): Boolean {
        val overlayOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        val exactAlarmOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
        return overlayOk && exactAlarmOk
    }
}

package com.sozlarorbit.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Vibrator
import android.os.VibrationEffect
import android.speech.tts.TextToSpeech

/** Full-screen practice surface. The task remains durable until the learning engine reports completion. */
object PracticeSessionRuntime {
    /** Process-local truth: the live PracticeOverlayActivity instance, if any. */
    @Volatile var owner: Any? = null
    val overlayActive: Boolean get() = owner != null
    /** Asosiy oyna hozir ekranda. */
    @Volatile var appVisible = false
}

class PracticeOverlayActivity : Activity() {
    companion object {
        const val EXTRA_GROUP_ID = "group_id"
        const val EXTRA_REVIEW_KIND = "review_kind"
        const val EXTRA_TASK_KEY = "task_key"
        const val EXTRA_TEST_MODE = "test_mode"
        /** Foydalanuvchi ilovadagi tugmani o'zi bosgan (avtomatik eslatma emas). */
        const val EXTRA_MANUAL = "manual"
        /** Orqa fonda qolgan oynani qayta oldinga chiqarish. */
        const val EXTRA_RESUME = "resume"
        private const val ALARM_LIMIT_MS = 60_000L
    }

    private var webView: WebView? = null
    private val completedTaskKeys: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet())
    /** Sahifa o'zi "bo'shman" demaguncha oyna band hisoblanadi. */
    @Volatile private var sessionBusy = true
    /** Popup ko'rinmay qolgan vaqt; 0 = ekranda. */
    var hiddenSince = 0L
        private set
    private var shownMarked = false
    private var snoozed = false
    private val alarmTimeout = Runnable { alarmAcknowledged = true; stopAlarmFeedback() }
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    /** Foydalanuvchi ekranga tekkach budilnik jim bo'ladi. */
    private var alarmAcknowledged = false
    private var alarmTone: ToneGenerator? = null
    private var vibrator: Vibrator? = null
    private var alarmFeedbackOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PracticeSessionRuntime.owner = this
        prepareWindow()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) { tts?.setLanguage(java.util.Locale.US); ttsReady = true }
        }
        openPracticePage()
    }

    fun speak(text: String) {
        if (ttsReady && hiddenSince == 0L) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "word")
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        alarmAcknowledged = true
        stopAlarmFeedback()
        return super.dispatchTouchEvent(ev)
    }

    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_RESUME, false)) {
            alarmAcknowledged = false
            prepareWindow()
            return
        }
        val incomingKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: ""
        val heldKey = ReminderScheduler.activeTaskKey(this)
        val currentKey = heldKey.ifBlank { this.intent.getStringExtra(EXTRA_TASK_KEY) ?: "" }

        // Ochiq mashq (qo'lda ochilgani ham) hech qachon boshqa oyna bilan almashtirilmaydi.
        // Foydalanuvchining o'z tanlovi bajariladi (progress saqlanib qoladi), avtomatik eslatma esa bo'lib yubormaydi.
        if (sessionBusy && !intent.getBooleanExtra(EXTRA_MANUAL, false)) {
            if (incomingKey != currentKey) {
                Toast.makeText(this, "Avval ochiq mashqni tugating yoki yoping. Yangi vazifa navbatda qoladi.", Toast.LENGTH_LONG).show()
            }
            prepareWindow()
            return
        }

        // Oyna bo'sh: eski vazifa qulfini bo'shatib, yangisini ochamiz.
        if (heldKey.isNotBlank() && heldKey != incomingKey) ReminderScheduler.markTaskUnfinished(this, heldKey)
        completedTaskKeys.remove(incomingKey)
        shownMarked = false
        snoozed = false
        alarmAcknowledged = false
        sessionBusy = true
        setIntent(intent)
        prepareWindow()
        openPracticePage()
        acquireLock()
    }

    override fun onResume() {
        super.onResume()
        if (sessionBusy) acquireLock()
        val shownKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: ""
        if (!shownMarked && shownKey.isNotBlank()) {
            shownMarked = true
            ReminderScheduler.markShown(this, shownKey)
            ReminderNotification.cancel(this, shownKey)
        }
        // Budilnik faqat eslatma popupida chalinadi, qo'lda ochilgan mashqda emas.
        val fromReminder = !(intent.getStringExtra(EXTRA_TASK_KEY) ?: "").isBlank() || intent.getBooleanExtra(EXTRA_TEST_MODE, false)
        if (sessionBusy && fromReminder && !alarmAcknowledged && isAlarmModeEnabled()) startAlarmFeedback()
        applyImmersiveMode()
    }

    override fun onStart() {
        super.onStart()
        hiddenSince = 0L
        webView?.onResume()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            hiddenSince = System.currentTimeMillis()
            stopAlarmFeedback() // ko'rinmayotgan oyna jiringlab turmaydi
            tts?.stop()
            webView?.onPause()
            if (!isFinishing) {
                // Bosh ekran yoki boshqa ilovaga o'tilsa, oyna yopiladi va keyinroq qayta chiqadi.
                // (Ko'rinmay qolgan oyna boshqa eslatmalarni to'sib turardi.) Progress saqlangan.
                val power = getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                if (power.isInteractive) finish() else ReminderScheduler.scheduleNext(this)
            }
        }
        super.onStop()
    }

    /**
     * Qayta eslatish oralig'idan uzoq yashirin qolgan oyna: tugallanmagan mashq qayta
     * oldinga chiqariladi (progress saqlanadi), bo'sh oyna esa yopiladi.
     * true = shu signal band qilindi.
     */
    fun handleAbandoned(): Boolean {
        if (hiddenSince == 0L || System.currentTimeMillis() - hiddenSince < ReminderScheduler.retryMillis(this)) return false
        if (sessionBusy && !intent.getBooleanExtra(EXTRA_TEST_MODE, false)) {
            if (android.provider.Settings.canDrawOverlays(this) && !ReminderReceiver.inCall(this)) {
                ReminderReceiver.open(this, ReminderReceiver.popupIntent(this).setData(intent.data).putExtra(EXTRA_RESUME, true))
            }
            ReminderScheduler.retryLater(this, 2 * 60_000L)
            return true
        }
        releaseLock()
        PracticeSessionRuntime.owner = null
        finish()
        return false
    }

    /** "Keyinroq": vaqtni foydalanuvchi tanlaydi. */
    fun showSnoozeDialog() {
        if (isFinishing) return
        stopAlarmFeedback()
        val key = ReminderScheduler.activeTaskKey(this).ifBlank { intent.getStringExtra(EXTRA_TASK_KEY) ?: "" }
        val minutes = if (intent.getBooleanExtra(EXTRA_TEST_MODE, false)) 15
            else ReminderScheduler.snoozeNext(this, key)
        if (intent.getBooleanExtra(EXTRA_TEST_MODE, false)) {
            // sinovda keyingi eslatma yaratilmaydi
        } else if (key.isNotBlank()) {
            showNextTime(System.currentTimeMillis() + minutes * 60_000L)
            snoozed = true
        }
        AlertDialog.Builder(this)
            .setTitle("Keyinga qoldirildi")
            .setMessage("$minutes daqiqadan keyin yana eslataman. Guruh navbatdagi o‘rnini saqlab qoladi.")
            .setPositiveButton("Yopish") { _, _ -> finish() }
            .show()
    }

    private fun showNextTime(at: Long) {
        Toast.makeText(applicationContext, "Keyingi eslatma: " + ReminderScheduler.timeText(at), Toast.LENGTH_LONG).show()
    }

    private fun releaseLock() {
        // Sinov oynasi eslatma navbatiga tegmaydi.
        if (!intent.getBooleanExtra(EXTRA_TEST_MODE, false)) {
        val intentKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: ""
        val key = ReminderScheduler.activeTaskKey(this).ifBlank { intentKey }
        if (key.isNotBlank() && key !in completedTaskKeys) ReminderScheduler.markTaskUnfinished(this, key)
        if (key.isNotBlank() && key !in completedTaskKeys && !snoozed) showNextTime(System.currentTimeMillis() + ReminderScheduler.retryMillis(this))
        // Qo'lda ochilgan mashqda ham qulf qolib ketmasligi shart.
        if (ReminderScheduler.isPracticeActive(this)) {
            ReminderScheduler.setPracticeActive(this, false)
            // Keep the completed/unfinished task state, then let the central queue choose next.
            ReminderScheduler.holdQueue(this)
        }
        // Completion may already have released the active lock; closing the summary must
        // still re-arm the next eligible queue-head alarm.
        ReminderScheduler.scheduleNext(this)
        }
    }

    /** Qulfni hozir ochiq turgan vazifaga beradi; yakunlangan vazifa qayta qulflanmaydi. */
    private fun acquireLock() {
        if (intent.getBooleanExtra(EXTRA_TEST_MODE, false)) return
        val intentKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: ""
        if (ReminderScheduler.activeTaskKey(this).isBlank() && intentKey.isNotBlank() && intentKey !in completedTaskKeys) {
            ReminderScheduler.markTaskStarted(this, intentKey)
        } else ReminderScheduler.setPracticeActive(this, true)
    }

    fun onSessionBusyChanged(busy: Boolean) {
        sessionBusy = busy
    }

    /** JS o'quv dvigateli boshqa mashqqa o'tganda native qulf ham shu mashqqa o'tadi. */
    fun claimTask(key: String) {
        val held = ReminderScheduler.activeTaskKey(this)
        if (held.isNotBlank() && held != key) ReminderScheduler.markTaskUnfinished(this, held)
        completedTaskKeys.remove(key)
        sessionBusy = true
        ReminderScheduler.markTaskStarted(this, key)
    }

    /** Navbatda o'z kaliti yo'q mashqlar (Word Battle, gap/fe'l, aralash sessiya). */
    fun releaseTask() {
        val held = ReminderScheduler.activeTaskKey(this)
        if (held.isNotBlank()) ReminderScheduler.markTaskUnfinished(this, held)
        sessionBusy = true
        ReminderScheduler.setPracticeActive(this, true)
    }

    fun onTaskMarkedCompleted(key: String) {
        completedTaskKeys.add(key)
    }

    private fun prepareWindow() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        // Do not bypass the device's lock screen. Android decides whether this activity
        // may appear over it based on OS version and user/device policy.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.statusBarColor = android.graphics.Color.rgb(11, 18, 32)
        window.navigationBarColor = android.graphics.Color.rgb(11, 18, 32)
        applyImmersiveMode()
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveMode()
    }

    fun onReminderTaskCompleted(key: String) {
        if (key.isBlank()) return
        completedTaskKeys.add(key)
        stopAlarmFeedback()
        ReminderScheduler.markTaskCompleted(this, key)
    }

    private fun isAlarmModeEnabled(): Boolean = AlarmModeCore.isEnabled(this)

    private fun startAlarmFeedback() {
        if (alarmFeedbackOn) return
        alarmFeedbackOn = true
        window.decorView.postDelayed(alarmTimeout, ALARM_LIMIT_MS)
        try {
            alarmTone = ToneGenerator(AudioManager.STREAM_ALARM, 75).also { it.startTone(ToneGenerator.TONE_SUP_RINGTONE) }
        } catch (_: Exception) { alarmTone = null }
        try {
            vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
            vibrator?.let { v ->
                val pattern = longArrayOf(0, 650, 250)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) v.vibrate(VibrationEffect.createWaveform(pattern, 0))
                else @Suppress("DEPRECATION") v.vibrate(pattern, 0)
            }
        } catch (_: Exception) { vibrator = null }
    }

    private fun stopAlarmFeedback() {
        alarmFeedbackOn = false
        window.decorView.removeCallbacks(alarmTimeout)
        try { alarmTone?.stopTone(); alarmTone?.release() } catch (_: Exception) {}
        alarmTone = null
        try { vibrator?.cancel() } catch (_: Exception) {}
        vibrator = null
    }

    private fun openPracticePage() {
        webView?.let { (it.parent as? android.view.ViewGroup)?.removeView(it); it.destroy() }
        val groupId = intent.getIntExtra(EXTRA_GROUP_ID, 0)
        val reviewKind = intent.getStringExtra(EXTRA_REVIEW_KIND) ?: "group"
        val routeId = when (reviewKind) { "error-batch" -> -6; "difficult", "error" -> -6; else -> groupId }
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
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            addJavascriptInterface(AndroidBridge(this@PracticeOverlayActivity), "Android")
        }
        setContentView(webView)
        val testMode = intent.getBooleanExtra(EXTRA_TEST_MODE, false)
        val testParam = if (testMode) "&testMode=1" else ""
        val taskKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: ""
        val keyParam = if (taskKey.isNotBlank()) "&taskKey=" + android.net.Uri.encode(taskKey) else ""
        webView?.loadUrl("file:///android_asset/index.html?mode=overlay&groupId=$routeId$keyParam$testParam")
    }

    @Deprecated("Deprecated in Android 13; retained for older devices")
    override fun onBackPressed() {
        if (!sessionBusy) { super.onBackPressed(); return }
        showSnoozeDialog()
    }

    override fun onDestroy() {
        // Faqat hozirgi egasi qulfni bo'shatadi.
        if (!isChangingConfigurations && PracticeSessionRuntime.owner === this) releaseLock()
        if (PracticeSessionRuntime.owner === this) PracticeSessionRuntime.owner = null
        stopAlarmFeedback()
        tts?.shutdown()
        tts = null
        webView?.stopLoading()
        webView?.destroy()
        webView = null
        super.onDestroy()
    }
}

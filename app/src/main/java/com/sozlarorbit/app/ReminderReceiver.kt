package com.sozlarorbit.app

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.app.PendingIntent
import android.os.PowerManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.net.Uri
import android.widget.Toast
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/**
 * Eslatma faqat pop-up oyna orqali chiqadi. O'quv dvigateli (WebView) asosiy manba,
 * bu navbat esa uning Android signallaridagi nusxasi.
 */
class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_FIRE = "com.sozlarorbit.app.REMINDER_FIRE"
        const val ACTION_TEST = "com.sozlarorbit.app.REMINDER_TEST"
        private const val CALL_RETRY_MS = 60_000L
        private const val NO_PERMISSION_RETRY_MS = 15 * 60_000L

        /** O'z ilovamiz ekranda bo'lsa, oyna ruxsatsiz ham ochiladi. */
        fun canShow(context: Context): Boolean = PracticeSessionRuntime.appVisible || Settings.canDrawOverlays(context)

        fun inCall(context: Context): Boolean {
            val mode = context.getSystemService(AudioManager::class.java).mode
            return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION || mode == AudioManager.MODE_RINGTONE
        }

        fun popupIntent(context: Context): Intent = Intent(context, PracticeOverlayActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        fun open(context: Context, intent: Intent): Boolean {
            // Ekran o'chiq bo'lsa, oyna ochilguncha protsessor uxlab qolmasin.
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "orbit:popup").acquire(10_000L)
            return try { context.startActivity(intent); true } catch (_: Exception) { false }
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_TEST) { showTest(context); return }
        ReminderScheduler.clearDispatchPending(context)
        // Interval/freeze reconciliation still runs even when pop-ups are disabled or sleep hours are active.
        SchedulerManager(context).reconcileIntervals()
        if (!AlarmModeCore.isAutoPopupEnabled(context)) {
            ReminderScheduler.scheduleNext(context)
            return
        }
        // Tinch soatlar: hech narsa ochilmaydi, signal tugash vaqtiga qo'yiladi.
        val now = System.currentTimeMillis()
        val wake = QuietHours.shift(context, now)
        if (wake > now) { ReminderScheduler.retryLater(context, wake - now); return }
        // Jarayon o'ldirilgan bo'lsa onDestroy chaqirilmaydi: qolib ketgan qulfni shu yerda tiklaymiz.
        ReminderScheduler.recoverStalePracticeLock(context)
        // Orqa fonda tashlab qo'yilgan popup qayta oldinga chiqariladi yoki yopiladi.
        if ((PracticeSessionRuntime.owner as? PracticeOverlayActivity)?.handleAbandoned() == true) return
        if (ReminderScheduler.isPracticeActive(context)) {
            ReminderScheduler.deferWhileActive(context)
            ReminderScheduler.log(context, "Kutildi: mashq ochiq deb turibdi")
            return
        }
        // Ochiq turgan oynani almashtirmaymiz.
        if (PracticeSessionRuntime.owner != null) {
            ReminderScheduler.retryLater(context, CALL_RETRY_MS)
            return
        }
        val task = ReminderScheduler.nextDueTask(context) ?: run {
            ReminderScheduler.scheduleNext(context)
            return
        }
        if (inCall(context)) {
            ReminderScheduler.log(context, "Kutildi: qo'ng'iroq holati")
            ReminderScheduler.retryLater(context, CALL_RETRY_MS)
            return
        }
        val key = task.optString("key")
        if (task.optString("kind") == "group" && !PopUpOverlayManager(context).mayOpen(key)) {
            ReminderScheduler.scheduleNext(context)
            return
        }
        // Ikki pop-up orasidagi umumiy oraliq (standart 5 daqiqa).
        val gapPrefs = context.getSharedPreferences("orbit_popup_gap", Context.MODE_PRIVATE)
        val gapMs = gapPrefs.getLong("popup_gap_minutes", 5L).coerceIn(1L, 60L) * 60_000L
        val since = System.currentTimeMillis() - gapPrefs.getLong("last_popup_at", 0L)
        if (task.optString("kind") == "group" && since in 0L until gapMs) {
            ReminderScheduler.retryLater(context, gapMs - since)
            return
        }
        gapPrefs.edit().putLong("last_popup_at", System.currentTimeMillis()).apply()
        ReminderScheduler.recordPopupRequest(context, key)
        val popup = popupIntent(context)
            .setData(Uri.parse("sozlarorbit://task/" + Uri.encode(key)))
            .putExtra(PracticeOverlayActivity.EXTRA_GROUP_ID, task.optInt("groupId", 0))
            .putExtra(PracticeOverlayActivity.EXTRA_REVIEW_KIND, task.optString("reviewKind", task.optString("kind", "group")))
            .putExtra(PracticeOverlayActivity.EXTRA_TASK_KEY, key)
        if (!PracticeSessionRuntime.appVisible) {
            val posted = ReminderNotification.show(context, key, task.optInt("groupId", 0), task.optString("kind", "group"), task.optString("reviewKind", task.optString("kind", "group")))
            // "Boshqa ilovalar ustida" ruxsati bo'lsa, Android fondan oyna ochishga ruxsat beradi.
            // Bildirishnoma zaxira sifatida qoladi; oyna ko'ringach u o'chiriladi.
            val opened = Settings.canDrawOverlays(context) && open(context, popup)
            if (posted || opened) {
                ReminderScheduler.markNotified(context, key)
                ReminderScheduler.log(context, if (opened) "Fonda oyna ochish so'raldi: $key" else "Bildirishnoma yuborildi: $key")
            } else {
                ReminderScheduler.log(context, "Oyna va bildirishnoma ruxsati yo'q: $key")
                ReminderScheduler.retryLater(context, NO_PERMISSION_RETRY_MS)
            }
            return
        }
        ReminderScheduler.markNotified(context, key)
        val sent = open(context, popup)
        if (!sent) {
            val posted = ReminderNotification.show(context, key, task.optInt("groupId", 0), task.optString("kind", "group"), task.optString("reviewKind", task.optString("kind", "group")))
            if (!posted) ReminderScheduler.retryLater(context, NO_PERMISSION_RETRY_MS)
        }
        ReminderScheduler.log(context, if (sent) "Foreground overlay ochish so'raldi: $key" else "Overlay ochilmadi: bildirishnoma fallback")
    }

    private fun showTest(context: Context) {
        if (!canShow(context)) {
            Toast.makeText(context, "Pop-up uchun \"Boshqa ilovalar ustida ko‘rsatish\" ruxsatini yoqing.", Toast.LENGTH_LONG).show()
            return
        }
        open(context, popupIntent(context)
            .setData(Uri.parse("sozlarorbit://test"))
            .putExtra(PracticeOverlayActivity.EXTRA_TEST_MODE, true))
    }
}

object ReminderScheduler {
    private const val PREFS = "orbit_reminders_v3"
    private const val KEY_TASKS = "tasks_json"
    private const val KEY_ACTIVE = "practice_active"
    private const val KEY_ACTIVE_SINCE = "practice_active_since"
    private const val DEFAULT_RETRY_MINUTES = 15L
    private const val KEY_RETRY_MINUTES = "unfinished_retry_minutes"
    private const val KEY_DAILY_ENABLED = "daily_reminders_enabled"
    private const val KEY_LAST_COMPLETED = "last_completed_task"
    private const val KEY_DISPATCH_PENDING = "queue_dispatch_pending_key"
    private const val KEY_DISPATCH_PENDING_AT = "queue_dispatch_pending_at"
    private const val MIN_RETRY_MINUTES = 1L
    private const val MAX_RETRY_MINUTES = 1440L
    fun retryMillis(context: Context, key: String = activeTaskKey(context)): Long {
        val tasks = readTasks(context)
        val item = (0 until tasks.length()).mapNotNull { tasks.optJSONObject(it) }.firstOrNull { it.optString("key") == key }
        return if (item != null) retryFor(context, item) else retryMs(context)
    }

    private fun retryFor(context: Context, item: JSONObject): Long =
        item.optLong("retryMs", 0L).takeIf { it > 0L } ?: retryMs(context)

    private fun snoozedUntil(context: Context, key: String): Long {
        val stored = OrbitDatabase.get(context).reminder(key).second
        return if (stored > 0L) stored else prefs(context).getLong("snooze_$key", 0L)
    }

    @Synchronized fun snoozeNext(context: Context, key: String): Int {
        if (key.isBlank()) return 120
        val minutes = ReminderManager(context).snooze(key)
        scheduleNext(context)
        return minutes
    }

    private fun retryMs(context: Context): Long =
        prefs(context).getLong(KEY_RETRY_MINUTES, DEFAULT_RETRY_MINUTES).coerceIn(MIN_RETRY_MINUTES, MAX_RETRY_MINUTES) * 60_000L

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized fun replaceTasks(context: Context, json: String) {
        // Buzuq ma'lumot kelsa, mavjud navbat o'chirib yuborilmaydi.
        val parsed = try { JSONArray(json) } catch (_: Exception) { return }
        val old = readTasks(context)
        val notified = HashMap<String, Long>()
        val pendingSince = HashMap<String, Long>()
        for (i in 0 until old.length()) {
            val item = old.optJSONObject(i) ?: continue
            val key = item.optString("key")
            if (key.isNotBlank()) {
                notified[key] = item.optLong("lastNotifiedAt", 0L)
                pendingSince[key] = item.optLong("pendingSince", 0L)
            }
        }
        for (i in 0 until parsed.length()) {
            val item = parsed.optJSONObject(i) ?: continue
            val last = notified[item.optString("key")] ?: 0L
            if (last > 0L) item.put("lastNotifiedAt", last)
            val itemDueAt = item.optLong("dueAt", Long.MAX_VALUE)
            val isDue = itemDueAt <= System.currentTimeMillis()
            val oldPending = pendingSince[item.optString("key")] ?: 0L
            if (isDue) {
                if (oldPending > 0L) item.put("pendingSince", oldPending)
                if (item.optLong("pendingSince", 0L) == 0L) item.put("pendingSince", itemDueAt)
            } else {
                // A completed task advances to a future dueAt; release its old queue lock.
                item.remove("pendingSince")
                item.put("lastNotifiedAt", 0L)
            }
        }
        // Preserve the native kernel's unfinished lock even when the JS engine refreshes the task mirror.
        val current = readTasks(context)
        for (i in 0 until parsed.length()) {
            val item = parsed.optJSONObject(i) ?: continue
            val key = item.optString("key")
            val prior = (0 until current.length()).mapNotNull { current.optJSONObject(it) }.firstOrNull { it.optString("key") == key }
            // Faqat shu vazifaning dueAt vaqti o'zgarsa, uning eski kutish/snooze holati bekor.
            // Boshqa guruhlar va so'z toifalarining intervaliga tegilmaydi.
            if (prior != null && prior.optLong("dueAt") != item.optLong("dueAt")) {
                item.remove("pendingSince")
                item.remove("nextRetryAt")
                item.remove("unfinished")
                item.put("lastNotifiedAt", 0L)
                prefs(context).edit().remove("snooze_" + item.optString("key")).apply()
                OrbitDatabase.get(context).clearReminder(item.optString("key"))
                continue
            }
            if (prior != null && item.optLong("dueAt", Long.MAX_VALUE) <= System.currentTimeMillis() && prior.optLong("pendingSince", 0L) > 0L) {
                item.put("pendingSince", prior.optLong("pendingSince"))
                item.put("lastNotifiedAt", prior.optLong("lastNotifiedAt", 0L))
                item.put("unfinished", prior.optBoolean("unfinished", false))
                if (prior.optLong("nextRetryAt", 0L) > 0L) item.put("nextRetryAt",
                    if (prior.optLong("retryMs") == item.optLong("retryMs")) prior.optLong("nextRetryAt")
                    else System.currentTimeMillis() + retryFor(context, item))
            }
        }
        if (parsed.toString() != old.toString()) saveTasks(context, parsed)
        QueueManager(context).reconcile()
        // Admission/turn ownership starts the call immediately. This helper only
        // dispatches the current queue head; groups behind it remain queued silently.
        dispatchQueueHeadIfReady(context, "TASKS_SYNC")
        scheduleNext(context)
    }

    /**
     * Starts the reminder flow immediately when a due task owns the queue head.
     * It never opens a queued-behind task and uses a short durable de-duplication
     * latch so repeated WebView syncs cannot create duplicate pop-ups.
     */
    @Synchronized fun dispatchQueueHeadIfReady(context: Context, reason: String) {
        if (!AlarmModeCore.isAutoPopupEnabled(context)) { scheduleNext(context); return }
        val now = System.currentTimeMillis()
        if (QuietHours.shift(context, now) > now) { scheduleNext(context); return }
        if (isPracticeActive(context)) { scheduleWatchdog(context); return }
        val task = nextDueTask(context) ?: run { scheduleNext(context); return }
        if (task.optString("kind") != "group") { scheduleNext(context); return }
        val key = task.optString("key")
        if (key.isBlank() || !PopUpOverlayManager(context).mayOpen(key)) { scheduleNext(context); return }
        val p = prefs(context)
        val pendingKey = p.getString(KEY_DISPATCH_PENDING, "") ?: ""
        val pendingAt = p.getLong(KEY_DISPATCH_PENDING_AT, 0L)
        if (pendingKey == key && now - pendingAt in 0L..15_000L) return
        p.edit().putString(KEY_DISPATCH_PENDING, key).putLong(KEY_DISPATCH_PENDING_AT, now).apply()
        context.sendBroadcast(Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE))
        log(context, "Navbat boshidagi guruh darhol chaqirildi ($reason): $key")
    }

    fun clearDispatchPending(context: Context) {
        prefs(context).edit().remove(KEY_DISPATCH_PENDING).remove(KEY_DISPATCH_PENDING_AT).apply()
    }

    @Synchronized fun setPracticeActive(context: Context, active: Boolean) {
        val p = prefs(context)
        if (active) {
            // Do not reset the original start time when the same session resumes.
            val edit = p.edit().putBoolean(KEY_ACTIVE, true)
            if (p.getLong(KEY_ACTIVE_SINCE, 0L) == 0L) edit.putLong(KEY_ACTIVE_SINCE, System.currentTimeMillis())
            edit.apply()
            scheduleWatchdog(context)
        } else {
            // Explicit global release: clear every lock field together.
            p.edit().putBoolean(KEY_ACTIVE, false)
                .remove(KEY_ACTIVE_SINCE)
                .remove("active_task_key")
                .apply()
            // As soon as the previous practice releases its slot, call the new head.
            dispatchQueueHeadIfReady(context, "PRACTICE_SLOT_RELEASED")
            scheduleNext(context)
        }
    }

    @Synchronized fun markTaskStarted(context: Context, key: String) {
        if (key.isBlank()) return
        PracticeEngine(context).started(key)
        val p = prefs(context)
        val existingKey = p.getString("active_task_key", "") ?: ""
        val alreadyActive = p.getBoolean(KEY_ACTIVE, false)
        // A second task must never steal the lock from an unfinished active session.
        if (alreadyActive && existingKey.isNotBlank() && existingKey != key) return

        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("key") == key) {
                if (item.optLong("pendingSince", 0L) == 0L) item.put("pendingSince", now)
                item.put("unfinished", true)
                if (item.optLong("startedAt", 0L) == 0L) item.put("startedAt", now)
            }
        }
        saveTasks(context, tasks)
        val edit = p.edit().putBoolean(KEY_ACTIVE, true).putString("active_task_key", key)
        if (p.getLong(KEY_ACTIVE_SINCE, 0L) == 0L || existingKey != key) edit.putLong(KEY_ACTIVE_SINCE, now)
        edit.apply()
        scheduleWatchdog(context)
    }

    @Synchronized fun markTaskUnfinished(context: Context, key: String) {
        if (key.isBlank()) return
        val p = prefs(context)
        val activeKey = p.getString("active_task_key", "") ?: ""
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        var found = false
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("key") == key) {
                found = true
                if (item.optLong("pendingSince", 0L) == 0L) item.put("pendingSince", now)
                item.put("unfinished", true)
                item.put("lastNotifiedAt", now)
                item.put("nextRetryAt", now + retryFor(context, item))
            }
        }
        if (found) saveTasks(context, tasks)
        // Popup yopilgan zahoti navbatdagisi otilib chiqmasin.
        // Only the owner of the current lock may release it. A stale/mismatched
        // Activity must not clear another task's active key or active timestamp.
        if (activeKey == key || (activeKey.isBlank() && p.getBoolean(KEY_ACTIVE, false))) {
            p.edit().putBoolean(KEY_ACTIVE, false)
                .remove(KEY_ACTIVE_SINCE)
                .remove("active_task_key")
                .apply()
            scheduleNext(context)
        } else if (!p.getBoolean(KEY_ACTIVE, false)) {
            scheduleNext(context)
        }
    }

    @Synchronized fun markTaskCompleted(context: Context, key: String) {
        if (key.isBlank()) return
        prefs(context).edit().remove("snooze_$key").remove("snooze_stage_$key").apply()
        ReminderManager(context).clear(key)
        PracticeEngine(context).completed(key)
        val tasks = readTasks(context)
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("key") == key) {
                item.remove("pendingSince")
                item.remove("nextRetryAt")
                item.remove("unfinished")
                item.remove("startedAt")
                item.put("lastNotifiedAt", 0L)
            }
        }
        saveTasks(context, tasks)
        val p = prefs(context)
        // Yakunlangan vazifa faqat o'z intervalini yangilaydi; boshqa vazifalar sun'iy kechiktirilmaydi.
        val activeKey = p.getString("active_task_key", "") ?: ""
        if (activeKey == key || activeKey.isBlank()) {
            p.edit().putString(KEY_LAST_COMPLETED, key)
                .putBoolean(KEY_ACTIVE, false)
                .remove(KEY_ACTIVE_SINCE)
                .remove("active_task_key")
                .apply()
            scheduleNext(context)
        }
        // If another key owns the lock, completion of this task cannot unlock it.
    }

    @Synchronized fun setRetryMinutes(context: Context, minutes: Long) {
        // Ilova har ochilganda shu funksiya chaqiriladi; qiymat o'zgarmagan bo'lsa eslatmalar surilmaydi.
        if (minutes.coerceIn(MIN_RETRY_MINUTES, MAX_RETRY_MINUTES) == getRetryMinutes(context)) return
        prefs(context).edit().putLong(KEY_RETRY_MINUTES, minutes.coerceIn(MIN_RETRY_MINUTES, MAX_RETRY_MINUTES)).apply()
        val tasks = readTasks(context); val now = System.currentTimeMillis()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optBoolean("unfinished", false)) item.put("nextRetryAt", now + retryFor(context, item))
        }
        saveTasks(context, tasks); scheduleNext(context)
    }

    fun getRetryMinutes(context: Context): Long = prefs(context).getLong(KEY_RETRY_MINUTES, DEFAULT_RETRY_MINUTES)

    fun activeTaskKey(context: Context): String = prefs(context).getString("active_task_key", "") ?: ""

    fun isPracticeActive(context: Context): Boolean = prefs(context).getBoolean(KEY_ACTIVE, false)

    /**
     * Recover only when this process has no live PracticeOverlayActivity.
     * There is deliberately no elapsed-time expiry: long sessions remain valid.
     * The interrupted task is retained and made eligible for a fresh reminder.
     */
    @Synchronized fun recoverStalePracticeLock(context: Context) {
        if (!prefs(context).getBoolean(KEY_ACTIVE, false)) return
        if (PracticeSessionRuntime.overlayActive) return
        recoverInterruptedSession(context)
    }

    @Synchronized fun recoverInterruptedSession(context: Context) {
        val p = prefs(context)
        val activeKey = p.getString("active_task_key", "") ?: ""
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        if (activeKey.isNotBlank()) {
            for (i in 0 until tasks.length()) {
                val item = tasks.optJSONObject(i) ?: continue
                if (item.optString("key") == activeKey) {
                    if (item.optLong("pendingSince", 0L) == 0L) item.put("pendingSince", now)
                    item.put("unfinished", true)
                    item.put("nextRetryAt", now)
                    item.put("lastNotifiedAt", 0L)
                }
            }
            saveTasks(context, tasks)
        }
        p.edit().putBoolean(KEY_ACTIVE, false)
            .remove(KEY_ACTIVE_SINCE)
            .remove("active_task_key")
            .apply()
        scheduleNext(context)
    }

    @Synchronized fun nextDueTask(context: Context): JSONObject? {
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        // Group tasks are strictly head-of-queue: snoozing the head keeps its slot
        // and prevents the second/third group from being opened ahead of it.
        // Word-review tasks remain independent of the three group slots.
        val all = (0 until tasks.length()).mapNotNull { i -> tasks.optJSONObject(i) }
            .filterNot { it.optString("key") == "word-error" || it.optString("key") == "word-difficult" }
        val admittedGroups = QueueManager(context).reconcile(now)
        val headGroupKey = admittedGroups.firstOrNull()
        return all
            .filter { item ->
                val key = item.optString("key")
                item.optLong("dueAt", Long.MAX_VALUE) <= now && item.optLong("slotAt", 0L) <= now &&
                    (item.optString("kind") != "group" || key == headGroupKey)
            }
            .filter { item ->
                // "Keyinroq" tanlangan bo'lsa, faqat o'sha vaqt hisobga olinadi.
                val snoozed = snoozedUntil(context, item.optString("key"))
                if (snoozed > 0L) return@filter now >= snoozed
                val retryAt = item.optLong("nextRetryAt", 0L)
                val last = item.optLong("lastNotifiedAt", 0L)
                val readyAt = if (retryAt > 0L) retryAt
                    else if (last == 0L) item.optLong("dueAt", now)
                    else last + retryFor(context, item)
                now >= readyAt
            }
            // Eng yaqin haqiqiy tayyor vaqt birinchi; snooze boshqa vazifalardan
            // sun'iy ravishda past ustuvor qilinmaydi.
            .sortedWith(compareBy<JSONObject> { item ->
                val snoozed = snoozedUntil(context, item.optString("key"))
                val due = item.optLong("dueAt", Long.MAX_VALUE)
                if (snoozed > 0L) maxOf(due, snoozed)
                else {
                    val retry = item.optLong("nextRetryAt", 0L)
                    val last = item.optLong("lastNotifiedAt", 0L)
                    if (retry > 0L) maxOf(due, retry)
                    else if (last == 0L) due else maxOf(due, last + retryFor(context, item))
                }
            }.thenBy { it.optInt("priority", 99) }
             .thenBy { it.optLong("pendingSince", Long.MAX_VALUE) })
            .firstOrNull()
    }

    /** Faqat bitta popup oynani bir vaqtda ko'rsatish mumkin; intervalga global tanaffus qo'yilmaydi. */
    @Synchronized fun holdQueue(context: Context) {
        scheduleNext(context)
    }

    fun retryLater(context: Context, delayMs: Long) {
        val now = System.currentTimeMillis()
        val requested = now + delayMs
        val boundary = SchedulerManager(context).nextBoundary(now)
        if (boundary <= requested) scheduleAt(context, maxOf(boundary, now + 1_000L), applyQuietHours = false)
        else scheduleAt(context, requested)
    }

    /** A notification has been delivered even if the user has not opened its Activity yet. */
    @Synchronized fun markNotified(context: Context, key: String) {
        if (key.isBlank()) return
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("key") == key) {
                item.put("lastNotifiedAt", now)
                if (item.optBoolean("unfinished", false)) item.put("nextRetryAt", now + retryFor(context, item))
            }
        }
        saveTasks(context, tasks)
        scheduleNext(context)
    }

    /** Faqat oyna ekranda ko'ringanda chaqiriladi. */
    @Synchronized fun markShown(context: Context, key: String) {
        prefs(context).edit().remove("snooze_$key").apply()
        OrbitDatabase.get(context).clearSnoozeUntil(key)
        log(context, "Ekranda ko'rsatildi: $key")
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("key") == key) {
                item.put("lastNotifiedAt", now)
                if (item.optBoolean("unfinished", false)) item.put("nextRetryAt", now + retryFor(context, item))
            }
        }
        saveTasks(context, tasks)
    }

    @Synchronized fun deferWhileActive(context: Context) {
        scheduleWatchdog(context)
    }

    /** Mashq paytida yangi oyna chiqmaydi; nazorat signali navbat to'xtab qolmasligi uchun turadi. */
    private fun scheduleWatchdog(context: Context) {
        val now = System.currentTimeMillis()
        IntervalFreezeManager(context).reconcileStored(now)
        val hidden = (PracticeSessionRuntime.owner as? PracticeOverlayActivity)?.hiddenSince ?: 0L
        val watchdogAt = if (hidden > 0L) maxOf(now + 5_000L, hidden + retryMillis(context)) else now + retryMillis(context)
        val boundary = SchedulerManager(context).nextBoundary(now)
        if (boundary <= watchdogAt) scheduleAt(context, maxOf(boundary, now + 1_000L), applyQuietHours = false)
        else scheduleAt(context, watchdogAt)
    }

    @Synchronized fun scheduleNext(context: Context) {
        val reconcileNow = System.currentTimeMillis()
        IntervalFreezeManager(context).reconcileStored(reconcileNow)
        if (!AlarmModeCore.isAutoPopupEnabled(context)) {
            val boundary = SchedulerManager(context).nextBoundary(reconcileNow)
            if (boundary < Long.MAX_VALUE) scheduleAt(context, maxOf(boundary, reconcileNow + 1_000L), applyQuietHours = false)
            else cancelAlarm(context)
            return
        }
        if (isPracticeActive(context)) {
            scheduleWatchdog(context)
            return
        }
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        // Schedule the earliest next-ready task across ALL active groups. A task
        // in retry cooldown remains queued, but cannot starve another due group.
        val queueHead = QueueManager(context).reconcile(now).firstOrNull()
        val candidates = (0 until tasks.length()).mapNotNull { i -> tasks.optJSONObject(i) }
            .filter { it.optLong("dueAt", Long.MAX_VALUE) < Long.MAX_VALUE }
            .filter { !(it.optString("kind") == "group" && it.optBoolean("frozen", false)) }
            .filter {
                it.optString("kind") != "group" ||
                    (!it.optBoolean("frozen", false) && (it.optLong("dueAt", Long.MAX_VALUE) > now || it.optString("key") == queueHead))
            }
            .map { item ->
                val dueAt = item.optLong("dueAt", Long.MAX_VALUE)
                val last = item.optLong("lastNotifiedAt", 0L)
                val retryAt = item.optLong("nextRetryAt", 0L)
                val snoozed = snoozedUntil(context, item.optString("key"))
                val slot = item.optLong("slotAt", 0L)
                val readyAt = maxOf(slot, if (snoozed > 0L) maxOf(dueAt, snoozed)
                    else if (dueAt > now) dueAt
                    else if (retryAt > 0L) maxOf(dueAt, retryAt)
                    else if (last == 0L) dueAt else maxOf(dueAt, last + retryFor(context, item)))
                Pair(item, readyAt)
            }
        // Snooze vaqti qat'iy: boshqa eslatmalar sababli 15/30/60/90/120 daqiqalik
        // bosqichlar surilmaydi. Bir vaqtda kelgan vazifalarda dueAt/priority hal qiladi.
        val next = candidates.minWithOrNull(
            compareBy<Pair<JSONObject, Long>> { it.second }
                .thenByDescending { it.first.optLong("pendingSince", 0L) > 0L }
                .thenBy { it.first.optInt("priority", 99) }
                .thenBy { it.first.optLong("dueAt", Long.MAX_VALUE) }
        )
        val boundary = SchedulerManager(context).nextBoundary(now)
        val reminderAt = next?.second ?: Long.MAX_VALUE
        if (boundary <= reminderAt) {
            // Internal interval boundary must fire even during quiet hours so a group
            // freezes at exactly 05:00; this signal never opens a popup by itself.
            scheduleAt(context, maxOf(boundary, now + 1_000L), applyQuietHours = false)
            return
        }
        if (next == null) { cancelAlarm(context); return }
        scheduleAt(context, maxOf(next.second, now + 5_000L))
    }

    fun log(context: Context, text: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        val old = prefs(context).getString("log", "") ?: ""
        prefs(context).edit().putString("log", (listOf("$time $text") + old.split("\n").filter { it.isNotBlank() }).take(8).joinToString("\n")).apply()
    }

    /** Zanjir uzilgan bo'lsa (signal yo'q yoki o'tib ketgan), qayta quradi. */
    fun ensureAlive(context: Context) {
        val at = nextAttemptAt(context)
        if (at == 0L || at < System.currentTimeMillis() - 60_000L) scheduleNext(context)
    }

    /** Har bir vazifa qachon chiqishi: ilovada ko'rsatish uchun. */
    fun upcoming(context: Context): String {
        val tasks = readTasks(context)
        val now = System.currentTimeMillis()
        val result = JSONArray()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            val key = item.optString("key")
            val due = item.optLong("dueAt", 0L)
            val snoozed = snoozedUntil(context, key)
            val retry = item.optLong("nextRetryAt", 0L)
            val last = item.optLong("lastNotifiedAt", 0L)
            val at = if (snoozed > 0L) maxOf(due, snoozed)
                else if (due > now) due
                else if (retry > 0L) maxOf(due, retry)
                else if (last == 0L) due else maxOf(due, last + retryFor(context, item))
            result.put(JSONObject().put("key", key).put("at", at)
                .put("snoozed", snoozed > 0L).put("postponed", snoozed > 0L || (due <= now && at > now)))
        }
        return result.toString()
    }

    fun timeText(at: Long): String = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.US).format(java.util.Date(at))

    fun nextAttemptAt(context: Context): Long = prefs(context).getLong("next_at", 0L)
    fun clearNextAttempt(context: Context) { prefs(context).edit().remove("next_at").apply() }

    fun status(context: Context): String {
        val format = java.text.SimpleDateFormat("dd.MM HH:mm:ss", java.util.Locale.US)
        fun time(at: Long) = if (at <= 0L) "yo'q" else format.format(java.util.Date(at))
        fun yes(v: Boolean) = if (v) "HA" else "YO'Q"
        val tasks = readTasks(context)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        val lines = mutableListOf(
            "Boshqa ilovalar ustida: ${yes(Settings.canDrawOverlays(context))}",
            "Aniq signal: ${yes(exact)}",
            "Avtomatik popup: ${yes(AlarmModeCore.isAutoPopupEnabled(context))}",
            "Mashq band: ${yes(isPracticeActive(context))} ${activeTaskKey(context)}",
            "Keyingi urinish: ${time(nextAttemptAt(context))}",
            "Navbatda: ${tasks.length()} ta")
        for (i in 0 until minOf(tasks.length(), 6)) {
            val item = tasks.optJSONObject(i) ?: continue
            val key = item.optString("key")
            val wait = maxOf(snoozedUntil(context, key), item.optLong("nextRetryAt", 0L))
            lines.add("  $key: ${time(item.optLong("dueAt"))}" + if (wait > System.currentTimeMillis()) " (kutish: ${time(wait)})" else "")
        }
        lines.add("Oxirgi hodisalar:")
        lines.add(prefs(context).getString("log", "") ?: "")
        return lines.joinToString("\n")
    }

    private fun scheduleAt(context: Context, requested: Long, applyQuietHours: Boolean = true) {
        val at = if (applyQuietHours) QuietHours.shift(context, requested) else requested
        prefs(context).edit().putLong("next_at", at).apply()
        val alarm = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE)
        val pending = PendingIntent.getBroadcast(context, 44, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()) {
            // Budilnik turidagi signal uyqu rejimida ham kechikmaydi.
            val show = PendingIntent.getActivity(context, 47, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            alarm.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun cancelAlarm(context: Context) {
        clearNextAttempt(context)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE)
        val pending = PendingIntent.getBroadcast(context, 44, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java).cancel(pending)
    }

    fun restoreAfterBoot(context: Context) = scheduleNext(context)

    fun scheduleTest(context: Context, seconds: Int) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_TEST)
        val pending = PendingIntent.getBroadcast(context, 45, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val at = System.currentTimeMillis() + seconds * 1000L
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    private fun readTasks(context: Context): JSONArray {
        val store = OrbitDatabase.get(context)
        val durable = store.readTasks()
        if (durable.length() > 0) return durable
        // One-time migration from the 2.20.1 SharedPreferences task mirror.
        val legacy = try { JSONArray(prefs(context).getString(KEY_TASKS, "[]")) } catch (_: Exception) { JSONArray() }
        if (legacy.length() > 0) {
            store.replaceTasks(legacy)
            prefs(context).edit().remove(KEY_TASKS).apply()
        }
        return legacy
    }

    private fun saveTasks(context: Context, tasks: JSONArray) {
        OrbitDatabase.get(context).replaceTasks(tasks)
        // Remove the old non-transactional mirror after SQLite has committed.
        prefs(context).edit().remove(KEY_TASKS).apply()
    }

    fun isQueuedTask(context: Context, key: String): Boolean =
        PopUpOverlayManager(context).mayOpen(key)

    fun recordPopupRequest(context: Context, key: String) {
        OrbitDatabase.get(context).transaction { db ->
            OrbitDatabase.get(context).appendEvent(db, "POPUP_REQUEST:$key:${System.currentTimeMillis() / 1000}",
                "OVERLAY_REQUESTED", key, "")
        }
    }
}

/** Restores durable reminder scheduling after reboot, app update, unlock, or clock changes.
 * It deliberately restores alarms rather than silently opening an Activity: Android restricts
 * background Activity launches and users remain in control of when the app UI appears.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_USER_PRESENT -> {
                ReminderScheduler.recoverStalePracticeLock(context)
                ReminderScheduler.restoreAfterBoot(context)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                // Restore monotonic deadlines against the new boot's elapsed clock.
                SchedulerManager(context).onSystemClockChanged(rearm = false)
                ReminderScheduler.recoverInterruptedSession(context)
                ReminderScheduler.restoreAfterBoot(context)
            }
            Intent.ACTION_USER_UNLOCKED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> {
                SchedulerManager(context).onSystemClockChanged()
            }
        }
    }
}

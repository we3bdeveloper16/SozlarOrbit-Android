package com.sozlarorbit.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 1. Group Manager: stores the current group snapshot independently from WebView UI. */
class GroupManager(private val context: Context) {
    private val store = OrbitDatabase.get(context)
    fun synchronize(groupsJson: String) {
        val groups = try { JSONArray(groupsJson) } catch (_: Exception) { return }
        val persisted = store.readGroups()
        val byId = mutableMapOf<Int, JSONObject>()
        for (i in 0 until persisted.length()) persisted.optJSONObject(i)?.let { byId[it.optInt("groupId", -1)] = it }
        val intervalFields = listOf("status","intervalIndex","nextReviewAt","originalDueAt","frozen",
            "frozenRemainingMs","frozenAt","frozenOriginalDueAt","expiredAt","intervalResumedAt")
        for (i in 0 until groups.length()) {
            val incoming = groups.optJSONObject(i) ?: continue
            val old = byId[incoming.optInt("groupId", -1)] ?: continue
            if (old.optLong("updatedAt", 0L) <= incoming.optLong("updatedAt", 0L)) continue
            intervalFields.forEach { field ->
                if (old.has(field)) incoming.put(field, old.opt(field))
                else incoming.remove(field)
            }
            incoming.put("updatedAt", old.optLong("updatedAt"))
        }
        if (persisted.toString() != groups.toString()) store.replaceGroups(groups)
    }
    fun get(groupId: Int): JSONObject? = store.readGroup(groupId)
}

/** 2. Interval Engine: computes the next interval boundary without per-group timers. */
class IntervalEngine(private val context: Context) {
    fun nextBoundary(now: Long = System.currentTimeMillis(), queueFull: Boolean): Long {
        val groups = OrbitDatabase.get(context).readGroups()
        var next = Long.MAX_VALUE
        for (i in 0 until groups.length()) {
            val group = groups.optJSONObject(i) ?: continue
            if (group.optString("status") != "active" || group.optBoolean("frozen", false)) continue
            val due = group.optLong("nextReviewAt", Long.MAX_VALUE)
            if (due <= now) continue
            val boundary = if (queueFull) due - 5 * 60_000L else due
            if (boundary > now) next = minOf(next, boundary)
        }
        return next
    }
}

/** 3. Queue Manager: exactly three group slots, stable existing order, oldest expiry first. */
class QueueManager(private val context: Context) {
    private val store = OrbitDatabase.get(context)
    @Synchronized fun reconcile(now: Long = System.currentTimeMillis()): List<String> {
        store.reconcileGroupTasks()
        val tasks = store.readTasks()
        val byKey = linkedMapOf<String, JSONObject>()
        val expired = mutableListOf<JSONObject>()
        for (i in 0 until tasks.length()) {
            val item = tasks.optJSONObject(i) ?: continue
            if (item.optString("kind") != "group" || item.optBoolean("frozen", false)) continue
            val key = item.optString("key")
            if (key.isBlank()) continue
            byKey[key] = item
            if (item.optLong("dueAt", Long.MAX_VALUE) <= now) expired += item
        }
        expired.sortWith(compareBy<JSONObject> { it.optLong("dueAt", Long.MAX_VALUE) }
            .thenBy { it.optInt("groupId", Int.MAX_VALUE) })
        val selected = mutableListOf<String>()
        store.queueKeys().forEach { key ->
            val item = byKey[key]
            if (item != null && item.optLong("dueAt", Long.MAX_VALUE) <= now && selected.size < 3) selected += key
        }
        expired.forEach { item ->
            val key = item.optString("key")
            if (selected.size < 3 && key !in selected) selected += key
        }
        store.replaceQueue(selected.map { key -> key to (byKey[key]?.optInt("groupId") ?: 0) })
        return selected
    }
    fun isQueued(key: String): Boolean = key in reconcile()
    fun isHead(key: String): Boolean = reconcile().firstOrNull() == key
}

/** 4. Interval Freeze Manager: freezes only at/below five minutes and never increases remaining time. */
class IntervalFreezeManager(private val context: Context) {
    private val store = OrbitDatabase.get(context)

    /** Applies the 5-minute cap to the complete group snapshot and returns the reconciled snapshot. */
    @Synchronized fun reconcile(groupsJson: String, queueSize: Int, queuedKeysJson: String, now: Long = System.currentTimeMillis()): String {
        val groups = try { JSONArray(groupsJson) } catch (_: Exception) { return groupsJson }
        val persisted = store.readGroups()
        val persistedById = mutableMapOf<Int, JSONObject>()
        for (i in 0 until persisted.length()) persisted.optJSONObject(i)?.let { persistedById[it.optInt("groupId", -1)] = it }
        val fields = listOf("status","intervalIndex","nextReviewAt","originalDueAt","frozen",
            "frozenRemainingMs","frozenAt","frozenOriginalDueAt","expiredAt","intervalResumedAt")
        for (i in 0 until groups.length()) {
            val incoming = groups.optJSONObject(i) ?: continue
            val old = persistedById[incoming.optInt("groupId", -1)] ?: continue
            if (old.optLong("updatedAt", 0L) <= incoming.optLong("updatedAt", 0L)) continue
            fields.forEach { field -> if (old.has(field)) incoming.put(field, old.opt(field)) else incoming.remove(field) }
            incoming.put("updatedAt", old.optLong("updatedAt"))
        }
        val queued = try {
            val a = JSONArray(queuedKeysJson); (0 until a.length()).map { a.optString(it) }.toSet()
        } catch (_: Exception) { emptySet() }
        val full = queueSize >= 3
        // Navbat qachondan beri uzluksiz to'la ekanini aniqlaydi (kechikkan alarm uchun).
        val guard = context.getSharedPreferences("orbit_freeze_guard", Context.MODE_PRIVATE)
        var openAt = guard.getLong("queue_open_at", now)
        if (!full || openAt > now) openAt = now
        guard.edit().putLong("queue_open_at", openAt).apply()
        var fullSince = openAt
        val tasks = store.readTasks()
        for (i in 0 until tasks.length()) {
            val t = tasks.optJSONObject(i) ?: continue
            if (t.optString("key") !in queued) continue
            val pending = t.optLong("pendingSince", 0L)
            fullSince = maxOf(fullSince, if (pending > 0L) pending else t.optLong("dueAt", 0L))
        }
        var changed = false
        for (i in 0 until groups.length()) {
            val g = groups.optJSONObject(i) ?: continue
            if (g.optString("status") != "active") continue
            val key = "group-" + g.optInt("groupId")
            val frozen = g.optBoolean("frozen", false)
            if (frozen) {
                if (!full) {
                    val remaining = g.optLong("frozenRemainingMs", 0L).coerceAtLeast(0L)
                    g.put("updatedAt", now)
                    g.put("frozen", false).put("frozenRemainingMs", JSONObject.NULL)
                        .put("frozenAt", JSONObject.NULL).put("nextReviewAt", now + remaining)
                        .put("intervalResumedAt", now)
                    store.transaction { db ->
                        store.appendEvent(db, "INTERVAL_RESUMED:$key:${g.optLong("intervalResumedAt")}",
                            "INTERVAL_RESUMED", key, "remainingMs=$remaining")
                    }
                    changed = true
                }
                continue
            }
            val due = g.optLong("nextReviewAt", 0L)
            if (due <= 0L) continue
            val left = if (full && key !in queued) frozenLeft(now, due, fullSince) else null
            if (left != null) {
                g.put("updatedAt", now).put("frozen", true).put("frozenRemainingMs", left).put("frozenAt", now)
                    .put("frozenOriginalDueAt", due).put("originalDueAt", g.optLong("originalDueAt", due))
                store.transaction { db ->
                    store.appendEvent(db, "INTERVAL_FROZEN:$key:$due", "INTERVAL_FROZEN", key, "remainingMs=$left;dueAt=$due")
                }
                changed = true
            } else if (due <= now && (!g.has("expiredAt") || g.isNull("expiredAt"))) {
                g.put("expiredAt", due).put("updatedAt", now)
                changed = true
            }
        }
        if (changed) store.replaceGroups(groups)
        return groups.toString()
    }

    @Synchronized fun reconcileStored(now: Long = System.currentTimeMillis()): JSONArray {
        val groups = store.readGroups()
        val keys = QueueManager(context).reconcile(now)
        val updated = JSONArray(reconcile(groups.toString(), keys.size, JSONArray(keys).toString(), now))
        if (updated.toString() != groups.toString()) store.syncGroupTimingToTasks(updated)
        QueueManager(context).reconcile(now)
        return updated
    }

    /** Saqlanadigan qoldiq; null = muzlatilmaydi. */
    fun frozenLeft(now: Long, dueAt: Long, fullSince: Long): Long? {
        val freezeAt = maxOf(dueAt - 300_000L, fullSince)
        return if (now >= freezeAt && freezeAt < dueAt) dueAt - freezeAt else null
    }
    fun resumeDueAt(now: Long, frozenRemainingMs: Long): Long = now + frozenRemainingMs.coerceAtLeast(0L)
}

/** 5. Pop-up Overlay Manager: only permits a key already admitted by Queue Manager. */
class PopUpOverlayManager(private val context: Context) {
    fun mayOpen(taskKey: String): Boolean {
        if (taskKey.isBlank()) return false
        if (taskKey.startsWith("group-")) return QueueManager(context).isHead(taskKey)
        return ReminderScheduler.nextDueTask(context)?.optString("key") == taskKey
    }
    fun open(taskKey: String, groupId: Int, kind: String) {
        if (!mayOpen(taskKey)) return
        val intent = ReminderReceiver.popupIntent(context)
            .setData(android.net.Uri.parse("sozlarorbit://task/" + android.net.Uri.encode(taskKey)))
            .putExtra(PracticeOverlayActivity.EXTRA_GROUP_ID, groupId)
            .putExtra(PracticeOverlayActivity.EXTRA_REVIEW_KIND, kind)
            .putExtra(PracticeOverlayActivity.EXTRA_TASK_KEY, taskKey)
        ReminderReceiver.open(context, intent)
    }
}

/** 6. Reminder Manager: durable snooze progression in SQLite. */
class ReminderManager(private val context: Context) {
    private val store = OrbitDatabase.get(context)
    fun snooze(taskKey: String, now: Long = System.currentTimeMillis()): Int {
        val legacy = context.getSharedPreferences("orbit_reminders_v3", Context.MODE_PRIVATE)
        val (storedStage, storedUntil) = store.reminder(taskKey)
        val stage = if (storedStage == 0) legacy.getInt("snooze_stage_$taskKey", 0) else storedStage
        if (storedUntil == 0L) {
            val oldUntil = legacy.getLong("snooze_$taskKey", 0L)
            if (oldUntil > 0L || stage > 0) store.saveReminder(taskKey, stage, oldUntil)
            legacy.edit().remove("snooze_stage_$taskKey").remove("snooze_$taskKey").apply()
        }
        val step = stage.coerceAtLeast(0) % 4
        val minutes = intArrayOf(15, 30, 60, 80)[step]
        store.saveReminder(taskKey, (step + 1) % 4, now + minutes * 60_000L)
        return minutes
    }
    fun until(taskKey: String): Long = store.reminder(taskKey).second
    fun clear(taskKey: String) {
        store.clearReminder(taskKey)
        context.getSharedPreferences("orbit_reminders_v3", Context.MODE_PRIVATE).edit()
            .remove("snooze_stage_$taskKey").remove("snooze_$taskKey").apply()
    }
}

/** 7. Practice Engine: records start/finish transitions idempotently at the event layer. */
class PracticeEngine(private val context: Context) {
    private val store = OrbitDatabase.get(context)
    fun started(taskKey: String) = store.recordPractice(taskKey, "STARTED")
    fun completed(taskKey: String) = store.recordPractice(taskKey, "COMPLETED")
}

/** 8. Persistence Manager: single transactional facade and idempotent event store. */
class PersistenceManager(private val context: Context) {
    private val store = OrbitDatabase.get(context)
    fun syncTasks(json: String) { try { store.replaceTasks(JSONArray(json)) } catch (_: Exception) { } }
    fun syncGroups(json: String) { GroupManager(context).synchronize(json) }
    fun eventCount(): Int = store.eventCount()
    fun record(eventId: String, type: String, entityId: String, payload: String): Boolean =
        store.transaction { db -> store.appendEvent(db, eventId, type, entityId, payload) }
}

/** 9. Scheduler Manager: calculates the next meaningful boundary, not a one-second polling loop. */
class SchedulerManager(private val context: Context) {
    fun nextBoundary(now: Long = System.currentTimeMillis()): Long {
        val queue = QueueManager(context).reconcile(now)
        return IntervalEngine(context).nextBoundary(now, queue.size >= 3)
    }

    fun reconcileIntervals(now: Long = System.currentTimeMillis()): JSONArray =
        IntervalFreezeManager(context).reconcileStored(now)
    fun onSystemClockChanged(rearm: Boolean = true) {
        val store = OrbitDatabase.get(context)
        val nowWall = System.currentTimeMillis()
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val zone = QuietHours.currentZoneId()
        val boot = try {
            android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1)
        } catch (_: Exception) { -1 }
        val prefs = context.getSharedPreferences("orbit_clock_guard", Context.MODE_PRIVATE)
        val oldWall = prefs.getLong("wall_time", 0L)
        val oldElapsed = prefs.getLong("elapsed_time", 0L)
        val oldBoot = prefs.getInt("boot_count", -1)
        val oldZone = prefs.getString("zone_id", "") ?: ""
        val bootChanged = oldWall > 0L && oldBoot != boot
        val timezoneChanged = oldZone.isNotBlank() && oldZone != zone
        val clockChanged = oldWall > 0L && oldBoot == boot &&
            kotlin.math.abs((nowWall - oldWall) - (nowElapsed - oldElapsed)) > 2_000L
        val reconciliationNeeded = oldWall == 0L || bootChanged || timezoneChanged || clockChanged
        if (reconciliationNeeded) {
            store.reconcileClock()
            store.syncGroupTimingToTasks(store.readGroups())
            store.transaction { db ->
                val reason = when {
                    bootChanged -> "BOOT_CHANGED"
                    timezoneChanged -> "TIMEZONE_CHANGED"
                    clockChanged -> "WALL_CLOCK_CHANGED"
                    else -> "INITIAL_CLOCK_BASELINE"
                }
                store.appendEvent(db, "CLOCK_EVENT:$boot:$nowWall:$zone", reason, "device-clock",
                    "wall=$nowWall;elapsed=$nowElapsed;zone=$zone;boot=$boot")
            }
        }
        prefs.edit().putLong("wall_time", nowWall).putLong("elapsed_time", nowElapsed)
            .putInt("boot_count", boot).putString("zone_id", zone).apply()
        if (reconciliationNeeded) store.setState("last_clock_reconcile", "$nowWall@$zone#$boot")
        if (rearm) ReminderScheduler.restoreAfterBoot(context)
    }

}

package com.sozlarorbit.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Durable local store. All queue/task snapshots and event records are committed in SQLite
 * transactions; SharedPreferences are retained only for small Android UI/permission settings.
 */
class OrbitDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "sozlar_orbit.db", null, 2) {
    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE orbit_events(
            event_id TEXT PRIMARY KEY NOT NULL,
            event_type TEXT NOT NULL,
            entity_id TEXT NOT NULL,
            payload TEXT NOT NULL,
            occurred_at INTEGER NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_groups(
            group_id INTEGER PRIMARY KEY NOT NULL,
            status TEXT NOT NULL,
            due_at INTEGER NOT NULL DEFAULT 0,
            frozen_remaining_ms INTEGER,
            expired_at INTEGER,
            due_elapsed INTEGER NOT NULL DEFAULT 0,
            boot_count INTEGER NOT NULL DEFAULT -1,
            payload TEXT NOT NULL,
            updated_at INTEGER NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_tasks(
            task_key TEXT PRIMARY KEY NOT NULL,
            sort_order INTEGER NOT NULL,
            due_at INTEGER NOT NULL,
            slot_at INTEGER NOT NULL,
            kind TEXT NOT NULL,
            payload TEXT NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_queue(
            position INTEGER PRIMARY KEY NOT NULL,
            task_key TEXT UNIQUE NOT NULL,
            group_id INTEGER NOT NULL,
            entered_at INTEGER NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_reminders(
            task_key TEXT PRIMARY KEY NOT NULL,
            snooze_stage INTEGER NOT NULL DEFAULT 0,
            snooze_until INTEGER NOT NULL DEFAULT 0,
            updated_at INTEGER NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_practice(
            task_key TEXT PRIMARY KEY NOT NULL,
            state TEXT NOT NULL,
            started_at INTEGER NOT NULL,
            updated_at INTEGER NOT NULL
        )""")
        db.execSQL("""CREATE TABLE orbit_state(
            state_key TEXT PRIMARY KEY NOT NULL,
            state_value TEXT NOT NULL,
            updated_at INTEGER NOT NULL
        )""")
        db.execSQL("CREATE INDEX idx_orbit_tasks_due ON orbit_tasks(due_at, slot_at)")
        db.execSQL("CREATE INDEX idx_orbit_groups_due ON orbit_groups(due_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE orbit_groups ADD COLUMN due_elapsed INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE orbit_groups ADD COLUMN boot_count INTEGER NOT NULL DEFAULT -1")
        }
        // Never drop user learning data during schema upgrades.
    }

    fun <T> transaction(block: (SQLiteDatabase) -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val result = block(db)
            db.setTransactionSuccessful()
            return result
        } finally {
            db.endTransaction()
        }
    }

    fun appendEvent(db: SQLiteDatabase, eventId: String, type: String, entityId: String, payload: String): Boolean {
        val values = ContentValues().apply {
            put("event_id", eventId); put("event_type", type); put("entity_id", entityId)
            put("payload", payload); put("occurred_at", System.currentTimeMillis())
        }
        return db.insertWithOnConflict("orbit_events", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L
    }

    fun replaceTasks(tasks: JSONArray) {
        val canonical = tasks.toString()
        val eventId = "TASK_SNAPSHOT:" + sha256(canonical)
        transaction { db ->
            db.delete("orbit_tasks", null, null)
            for (i in 0 until tasks.length()) {
                val item = tasks.optJSONObject(i) ?: continue
                val key = item.optString("key")
                if (key.isBlank()) continue
                val values = ContentValues().apply {
                    put("task_key", key); put("sort_order", i)
                    put("due_at", item.optLong("dueAt", Long.MAX_VALUE))
                    put("slot_at", item.optLong("slotAt", 0L))
                    put("kind", item.optString("kind", "group"))
                    put("payload", item.toString())
                }
                db.insertWithOnConflict("orbit_tasks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            appendEvent(db, eventId, "TASK_SNAPSHOT_REPLACED", "task-queue", "sha256=${sha256(canonical)};bytes=${canonical.length}")
        }
    }

    fun readTasks(): JSONArray {
        val result = JSONArray()
        readableDatabase.rawQuery("SELECT payload FROM orbit_tasks ORDER BY sort_order ASC", null).use { c ->
            while (c.moveToNext()) result.put(JSONObject(c.getString(0)))
        }
        return result
    }

    /** Rebuilds the native group-task mirror from every persisted group, including groups
     * that were waiting outside the three-slot queue when the WebView process was stopped. */
    fun reconcileGroupTasks() {
        transaction { db ->
            val groups = readGroups()
            val activeIds = mutableSetOf<Int>()
            var nextOrder = 0
            db.rawQuery("SELECT COALESCE(MAX(sort_order),-1)+1 FROM orbit_tasks", null).use {
                if (it.moveToFirst()) nextOrder = it.getInt(0)
            }
            for (i in 0 until groups.length()) {
                val group = groups.optJSONObject(i) ?: continue
                if (group.optString("status") != "active") continue
                val id = group.optInt("groupId", -1)
                if (id < 0) continue
                activeIds += id
                val key = "group-$id"
                val existing = db.rawQuery("SELECT payload,sort_order FROM orbit_tasks WHERE task_key=?", arrayOf(key)).use {
                    if (it.moveToFirst()) JSONObject(it.getString(0)) to it.getInt(1) else null
                }
                val due = group.optLong("nextReviewAt", Long.MAX_VALUE)
                val task = (existing?.first ?: JSONObject())
                    .put("key", key).put("kind", "group").put("groupId", id)
                    .put("dueAt", due).put("slotAt", due).put("priority", 3)
                    .put("frozen", group.optBoolean("frozen", false))
                    .put("frozenRemainingMs", if (group.has("frozenRemainingMs")) group.opt("frozenRemainingMs") else JSONObject.NULL)
                    .put("expiredAt", if (group.has("expiredAt")) group.opt("expiredAt") else JSONObject.NULL)
                if (existing?.first?.toString() == task.toString()) continue
                val values = ContentValues().apply {
                    put("task_key", key); put("sort_order", existing?.second ?: nextOrder++)
                    put("due_at", due); put("slot_at", due); put("kind", "group"); put("payload", task.toString())
                }
                db.insertWithOnConflict("orbit_tasks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            val remove = mutableListOf<String>()
            db.rawQuery("SELECT task_key FROM orbit_tasks WHERE kind='group'", null).use { c ->
                while (c.moveToNext()) {
                    val key = c.getString(0)
                    val id = key.removePrefix("group-").toIntOrNull()
                    if (key != "group-errors" && (id == null || id !in activeIds)) remove += key
                }
            }
            remove.forEach { db.delete("orbit_tasks", "task_key=?", arrayOf(it)) }
        }
    }

    fun replaceGroups(groups: JSONArray) {
        val canonical = groups.toString()
        val eventId = "GROUP_SNAPSHOT:" + sha256(canonical)
        transaction { db ->
            db.delete("orbit_groups", null, null)
            val wallNow = System.currentTimeMillis()
            val elapsedNow = android.os.SystemClock.elapsedRealtime()
            val bootCount = currentBootCount()
            for (i in 0 until groups.length()) {
                val g = groups.optJSONObject(i) ?: continue
                val id = g.optInt("groupId", -1)
                if (id < 0) continue
                val values = ContentValues().apply {
                    put("group_id", id); put("status", g.optString("status", "active"))
                    put("due_at", g.optLong("nextReviewAt", 0L))
                    if (g.has("frozenRemainingMs") && !g.isNull("frozenRemainingMs")) put("frozen_remaining_ms", g.optLong("frozenRemainingMs")) else putNull("frozen_remaining_ms")
                    if (g.has("expiredAt") && !g.isNull("expiredAt")) put("expired_at", g.optLong("expiredAt")) else putNull("expired_at")
                    val frozen = g.optBoolean("frozen", false)
                    val dueAt = g.optLong("nextReviewAt", 0L)
                    put("due_elapsed", if (frozen || dueAt <= 0L) 0L else elapsedNow + (dueAt - wallNow))
                    put("boot_count", bootCount)
                    put("payload", g.toString()); put("updated_at", wallNow)
                }
                db.insertWithOnConflict("orbit_groups", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            appendEvent(db, eventId, "GROUP_SNAPSHOT_REPLACED", "groups", "sha256=${sha256(canonical)};bytes=${canonical.length}")
        }
    }

    fun readGroup(groupId: Int): JSONObject? =
        readableDatabase.rawQuery("SELECT payload FROM orbit_groups WHERE group_id=?", arrayOf(groupId.toString())).use {
            if (it.moveToFirst()) JSONObject(it.getString(0)) else null
        }

    fun readGroups(): JSONArray {
        val result = JSONArray()
        readableDatabase.rawQuery("SELECT payload FROM orbit_groups ORDER BY group_id ASC", null).use { c ->
            while (c.moveToNext()) result.put(JSONObject(c.getString(0)))
        }
        return result
    }

    fun syncGroupTimingToTasks(groups: JSONArray) {
        val byId = mutableMapOf<Int, JSONObject>()
        for (i in 0 until groups.length()) groups.optJSONObject(i)?.let { byId[it.optInt("groupId", -1)] = it }
        transaction { db ->
            val updates = mutableListOf<Pair<String, JSONObject>>()
            db.rawQuery("SELECT task_key, payload FROM orbit_tasks", null).use { c ->
                while (c.moveToNext()) {
                    val key = c.getString(0)
                    val original = c.getString(1)
                    val task = JSONObject(original)
                    if (task.optString("kind") != "group") continue
                    val group = byId[task.optInt("groupId", -1)] ?: continue
                    task.put("dueAt", group.optLong("nextReviewAt", task.optLong("dueAt")))
                    task.put("slotAt", group.optLong("nextReviewAt", task.optLong("slotAt")))
                    task.put("frozen", group.optBoolean("frozen", false))
                    task.put("frozenRemainingMs", if (group.has("frozenRemainingMs")) group.opt("frozenRemainingMs") else JSONObject.NULL)
                    task.put("expiredAt", if (group.has("expiredAt")) group.opt("expiredAt") else JSONObject.NULL)
                    if (task.toString() != original) updates += key to task
                }
            }
            updates.forEach { (key, task) ->
                val values = ContentValues().apply {
                    put("due_at", task.optLong("dueAt", Long.MAX_VALUE))
                    put("slot_at", task.optLong("slotAt", 0L))
                    put("payload", task.toString())
                }
                db.update("orbit_tasks", values, "task_key=?", arrayOf(key))
            }
        }
    }

    /** Rebuilds wall-clock deadlines from monotonic elapsed time when the device clock changes
     * during the same boot. After a reboot, persisted wall timestamps are the recovery source. */
    fun reconcileClock(): Boolean {
        var changed = false
        transaction { db ->
            val wallNow = System.currentTimeMillis()
            val elapsedNow = android.os.SystemClock.elapsedRealtime()
            val boot = currentBootCount()
            val rows = mutableListOf<Triple<Int, JSONObject, Pair<Long, Int>>>()
            db.rawQuery("SELECT group_id,payload,due_elapsed,boot_count FROM orbit_groups", null).use { c ->
                while (c.moveToNext()) rows += Triple(c.getInt(0), JSONObject(c.getString(1)), c.getLong(2) to c.getInt(3))
            }
            rows.forEach { (id, payload, clockState) ->
                val dueElapsed = clockState.first
                val oldBoot = clockState.second
                val frozen = payload.optBoolean("frozen", false)
                val oldDue = payload.optLong("nextReviewAt", 0L)
                var newDue = oldDue
                var newElapsed = dueElapsed
                if (frozen) {
                    newElapsed = 0L
                } else if (oldBoot == boot && dueElapsed != 0L) {
                    newDue = wallNow + (dueElapsed - elapsedNow)
                    newElapsed = dueElapsed
                } else {
                    newElapsed = elapsedNow + (oldDue - wallNow)
                }
                if (newDue != oldDue) {
                    payload.put("nextReviewAt", newDue).put("updatedAt", wallNow)
                    changed = true
                }
                val values = ContentValues().apply {
                    put("due_at", newDue); put("due_elapsed", newElapsed); put("boot_count", boot)
                    put("payload", payload.toString()); put("updated_at", wallNow)
                }
                db.update("orbit_groups", values, "group_id=?", arrayOf(id.toString()))
                if (newDue != oldDue) appendEvent(db, "CLOCK_GROUP:$boot:$wallNow:$id", "GROUP_DEADLINE_RECONCILED",
                    "group-$id", "oldDue=$oldDue;newDue=$newDue;boot=$boot")
            }
            if (changed) appendEvent(db, "CLOCK_RECONCILE:$boot:$wallNow", "CLOCK_RECONCILED", "device-clock", "groupsUpdated=true")
        }
        return changed
    }

    private fun currentBootCount(): Int = try {
        android.provider.Settings.Global.getInt(appContext.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1)
    } catch (_: Exception) { -1 }

    fun queueKeys(): List<String> {
        val result = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT task_key FROM orbit_queue ORDER BY position ASC", null).use {
            while (it.moveToNext()) result += it.getString(0)
        }
        return result
    }

    fun replaceQueue(keys: List<Pair<String, Int>>) {
        transaction { db ->
            val old = mutableMapOf<String, Long>()
            val oldRows = mutableListOf<Pair<String, Int>>()
            db.rawQuery("SELECT task_key, group_id, entered_at FROM orbit_queue ORDER BY position ASC", null).use { c ->
                while (c.moveToNext()) {
                    old[c.getString(0)] = c.getLong(2)
                    oldRows += c.getString(0) to c.getInt(1)
                }
            }
            val bounded = keys.take(3)
            if (oldRows == bounded) return@transaction
            db.delete("orbit_queue", null, null)
            bounded.forEachIndexed { index, pair ->
                val v = ContentValues().apply {
                    put("position", index); put("task_key", pair.first); put("group_id", pair.second)
                    put("entered_at", old[pair.first] ?: System.currentTimeMillis())
                }
                db.insertWithOnConflict("orbit_queue", null, v, SQLiteDatabase.CONFLICT_REPLACE)
            }
            val payload = bounded.joinToString("|") { it.first }
            appendEvent(db, "QUEUE:" + sha256(payload), "QUEUE_RECONCILED", "queue", payload)
        }
    }

    fun reminder(taskKey: String): Pair<Int, Long> =
        readableDatabase.rawQuery("SELECT snooze_stage,snooze_until FROM orbit_reminders WHERE task_key=?", arrayOf(taskKey)).use {
            if (it.moveToFirst()) it.getInt(0) to it.getLong(1) else 0 to 0L
        }

    fun saveReminder(taskKey: String, stage: Int, until: Long) {
        transaction { db ->
            val v = ContentValues().apply {
                put("task_key", taskKey); put("snooze_stage", stage); put("snooze_until", until); put("updated_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("orbit_reminders", null, v, SQLiteDatabase.CONFLICT_REPLACE)
            appendEvent(db, "SNOOZE:$taskKey:$stage:$until", "REMINDER_SCHEDULED", taskKey, "$stage:$until")
        }
    }

    fun clearReminder(taskKey: String) {
        transaction { db ->
            db.delete("orbit_reminders", "task_key=?", arrayOf(taskKey))
            appendEvent(db, "REMINDER_CLEAR:$taskKey:${System.currentTimeMillis() / 1000}", "REMINDER_CLEARED", taskKey, "")
        }
    }

    fun clearSnoozeUntil(taskKey: String) {
        val (stage, _) = reminder(taskKey)
        saveReminder(taskKey, stage, 0L)
    }

    fun recordPractice(taskKey: String, state: String) {
        transaction { db ->
            val previous = db.rawQuery("SELECT state FROM orbit_practice WHERE task_key=?", arrayOf(taskKey)).use {
                if (it.moveToFirst()) it.getString(0) else ""
            }
            if (previous == state) return@transaction
            val now = System.currentTimeMillis()
            val v = ContentValues().apply {
                put("task_key", taskKey); put("state", state)
                put("started_at", now); put("updated_at", now)
            }
            db.insertWithOnConflict("orbit_practice", null, v, SQLiteDatabase.CONFLICT_REPLACE)
            appendEvent(db, "PRACTICE:$taskKey:$state:$now", "PRACTICE_$state", taskKey, "")
        }
    }

    fun setState(key: String, value: String) {
        transaction { db ->
            val old = db.rawQuery("SELECT state_value FROM orbit_state WHERE state_key=?", arrayOf(key)).use {
                if (it.moveToFirst()) it.getString(0) else null
            }
            if (old == value) return@transaction
            val v = ContentValues().apply { put("state_key", key); put("state_value", value); put("updated_at", System.currentTimeMillis()) }
            db.insertWithOnConflict("orbit_state", null, v, SQLiteDatabase.CONFLICT_REPLACE)
            appendEvent(db, "APP_STATE:$key:" + sha256(value), "APP_STATE_SAVED", key,
                "sha256=${sha256(value)};bytes=${value.length}")
        }
    }

    fun getState(key: String): String? =
        readableDatabase.rawQuery("SELECT state_value FROM orbit_state WHERE state_key=?", arrayOf(key)).use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    fun eventCount(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM orbit_events", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    companion object {
        @Volatile private var instance: OrbitDatabase? = null
        fun get(context: Context): OrbitDatabase = instance ?: synchronized(this) {
            instance ?: OrbitDatabase(context).also { instance = it }
        }
    }
}

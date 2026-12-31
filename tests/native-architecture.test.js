// Run: node tests/native-architecture.test.js
// Static contract checks for native service boundaries and durable Android scheduling.
const fs = require('fs');
const path = require('path');
const assert = require('assert');
const base = path.join(__dirname, '../app/src/main/java/com/sozlarorbit/app');
const read = name => fs.readFileSync(path.join(base, name), 'utf8');
const db = read('OrbitDatabase.kt');
const services = read('OrbitServices.kt');
const receiver = read('ReminderReceiver.kt');
const quiet = read('QuietHours.kt');
const notification = read('ReminderNotification.kt');
const main = read('MainActivity.kt');
const overlay = read('PracticeOverlayActivity.kt');
const database = db;
const manifest = fs.readFileSync(path.join(__dirname, '../app/src/main/AndroidManifest.xml'), 'utf8');

for (const name of [
  'GroupManager','IntervalEngine','QueueManager','IntervalFreezeManager',
  'PopUpOverlayManager','ReminderManager','PracticeEngine','PersistenceManager','SchedulerManager'
]) assert(services.includes(`class ${name}(`), `missing service ${name}`);

assert(db.includes('event_id TEXT PRIMARY KEY'), 'event store must enforce unique event IDs');
assert(db.includes('db.beginTransaction()') && db.includes('db.setTransactionSuccessful()'), 'SQLite transactions required');
assert(db.includes('orbit_groups') && db.includes('orbit_tasks') && db.includes('orbit_queue'), 'durable group/task/queue tables required');
assert(db.includes('due_elapsed') && db.includes('BOOT_COUNT'), 'monotonic deadline and boot reconciliation required');
assert(db.includes('keys.take(3)'), 'queue capacity must remain 3');
assert(services.includes('dueAt - 300_000L, fullSince'), '5-minute freeze boundary required');
assert(services.includes('now + remaining'), 'frozen remaining time must resume unchanged');
assert(services.includes('fun isHead(key: String)'), 'popup must be queue-head only');
assert(receiver.includes('key == headGroupKey'), 'native scheduler must not skip a snoozed queue head');
assert(receiver.includes('ReminderManager(context).snooze(key)'), 'snooze must use persistent manager');
assert(quiet.includes('TimeZone.getDefault()'), 'quiet hours must use current device timezone');
assert(receiver.includes('applyQuietHours = false'), 'internal freeze boundaries must still run during sleep hours');
assert(receiver.includes('SchedulerManager(context).reconcileIntervals()'), 'alarm receiver must reconcile state before deciding popup');
assert(notification.includes('setFullScreenIntent'), 'Android full-screen intent fallback must be wired');
assert(notification.includes('setContentIntent'), 'normal notification tap fallback must be wired');
assert(manifest.includes('android.permission.RECEIVE_BOOT_COMPLETED'), 'boot restore receiver required');
assert(manifest.includes('android.permission.SCHEDULE_EXACT_ALARM'), 'exact alarm permission declared');
assert(manifest.includes('android.permission.POST_NOTIFICATIONS'), 'notification fallback permission declared');
assert(manifest.includes('android.permission.USE_FULL_SCREEN_INTENT'), 'full-screen intent permission declared');
assert(!manifest.includes('ReminderService'), 'persistent polling foreground service should be removed');
assert(database.includes('key != \"group-errors\"'), 'synthetic error-batch task must survive native group reconciliation');
assert(!services.includes('priorityKey'), 'native queue must put unified error batch first');
assert(main.includes('\"error-batch\"') && main.includes('\"group-errors\"'), 'native bridge must claim and complete the unified task key');
assert(receiver.includes('task.optString(\"reviewKind\"'), 'notification and popup must preserve reviewKind');
assert(overlay.includes('\"error-batch\" -> -6'), 'overlay must route directly to unified error practice');
assert(notification.includes('reviewKind: String = kind'), 'notification fallback must retain unified review route');

console.log('PASS 26: native services, SQLite/event store, queue priority, unified error task routing, popup, snooze, boot/timezone/alarm permissions');
// Muddati o'tgan guruhning asl vaqti soat o'zgarganda saqlansin.
assert(!db.includes('wallNow).coerceAtLeast(0L)'), 'overdue deadlines must not be clamped to now');
assert(db.includes('dueElapsed != 0L'), 'negative monotonic deadline must stay usable after reboot');

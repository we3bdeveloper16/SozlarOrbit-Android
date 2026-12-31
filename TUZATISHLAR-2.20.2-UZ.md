# So‘zlarOrbit 2.20.2 — arxitektura va pop-up yakunlash

## 1. To‘qqizta modul
Quyidagi Kotlin servis chegaralari alohida faylda yaratildi va Android oqimiga ulandi:
1. `GroupManager`
2. `IntervalEngine`
3. `QueueManager`
4. `IntervalFreezeManager`
5. `PopUpOverlayManager`
6. `ReminderManager`
7. `PracticeEngine`
8. `PersistenceManager`
9. `SchedulerManager`

WebView interfeysi qoladi; guruhlar, interval muzlatish, navbatga ruxsat, scheduler va Android overlay boshqaruvi native servis qatlamiga ko‘chirildi. JavaScript qatlamida UI va SRS/mashq tajribasi saqlanadi.

## 2. SQLite va yagona hodisalar jurnali
`sozlar_orbit.db` yaratildi:
- `orbit_groups`
- `orbit_tasks`
- `orbit_queue`
- `orbit_reminders`
- `orbit_practice`
- `orbit_state`
- `orbit_events`

Yozishlar SQLite transaction orqali bajariladi. `orbit_events.event_id` PRIMARY KEY va `INSERT OR IGNORE` semantikasi bilan takroriy hodisalar ikkinchi marta qayd qilinmaydi. Guruhlar, navbat, eslatma, mashq holatlari va WebView DB kalitlari SQLite'ga mirror qilinadi. Eski SharedPreferences task/snooze qiymatlari bir martalik migratsiya bilan o‘qiladi.

## 3. Navbat va interval
- Navbat sig‘imi qat’iy 3.
- Native Queue Manager barcha faol guruhlarni SQLite snapshotidan qayta tiklaydi.
- Avvalgi navbat tartibi saqlanadi; yangi muddati tugagan guruhlar `dueAt`, keyin `groupId` bo‘yicha qo‘shiladi.
- Faqat navbat boshidagi guruh avtomatik pop-up ochishi mumkin.
- Bosh guruh snooze qilinganda keyingi guruh uning o‘rniga chiqmaydi.
- 5:00 chegarasida muzlatiladi; 3:00 bo‘lsa aynan 3:00 saqlanadi.
- Navbatdan joy bo‘shaganda avval 00:00 guruhlar bilan to‘ldiriladi. Muddati tugagan guruh bo‘lmasa, muzlatilgan guruh o‘z qolgan vaqtidan davom etadi.
- Native Scheduler interval tugashidan 5 daqiqa oldingi chegarani ham Android AlarmManager orqali uyg‘otadi.

## 4. Pop-up va mashq oqimi
- `openRequested()` endi `isQueueHeadTask()` orqali native Queue Manager tasdig‘ini tekshiradi.
- `startNextQueuedTask()` boshqa guruhni `MON.overdueQueue` yoki saqlangan sessiyalar ro‘yxatidan o‘zboshimchalik bilan tanlamaydi. Joriy overlay yopiladi; navbat boshidagi keyingi vazifani native scheduler tanlaydi.
- Qisqa pop-up ko‘rish to‘liq mashq hisoblanmaydi.
- `Keyinroq` endi native `showSnooze()` oqimini chaqiradi; 15 → 30 → 60 → 90 → 120 → 120 daqiqa bosqichlari SQLite'da saqlanadi.
- Faqat to‘liq `GAME.finish()` yakunlanganda task tugallangan deb belgilanadi.
- Tugallanmagan overlay yopilsa, mashq progressi saqlanadi va guruh navbat boshida qoladi.
- Overlay ruxsati yoki background Activity launch bloklansa, bildirishnoma fallback ishlatiladi; Android 14+ full-screen ruxsati alohida tekshiriladi.

## 5. Scheduler va Android
- HTML ichidagi `QUEUEGUARD` endi har soniya interval/navbatni tekshirmaydi; keyingi muhim vaqt chegarasiga `setTimeout` bilan uyg‘onadi.
- Doimiy foreground `ReminderService` va 5 soniyalik `ReminderTicker` olib tashlandi. AlarmManager + BootReceiver asosiy rejalashtirish mexanizmi.
- Exact alarm ruxsati bo‘lsa `setAlarmClock`; ruxsat bo‘lmasa `setAndAllowWhileIdle` fallback.
- Boot, app update, user unlock, vaqt o‘zgarishi, timezone o‘zgarishi va exact-alarm ruxsati yangilanishida scheduler tiklanadi.
- Interval deadline bir boot ichida `elapsedRealtime` va `BOOT_COUNT` yordamida device wall-clock sakrashidan himoyalanadi. Rebootdan keyin saqlangan wall-clock due time asosida qayta tiklanadi.
- Uyqu oynasi joriy qurilma timezone'i bilan hisoblanadi: 23:00–10:00. Ichki 5 daqiqalik muzlatish hodisasi uyqu vaqtida ham qayta ishlanadi, faqat pop-up 10:00 gacha suriladi.

## 6. Qolgan cheklov
Android SDK/Gradle 8.9 distributivi ushbu ish muhitida mavjud emas; `./gradlew assembleDebug` Gradle distributivini yuklashda `UnknownHostException` bilan to‘xtadi. Shu sabab Kotlin kompilyatsiyasi, APK yaratish va haqiqiy Android qurilmadagi Boot/Doze/Overlay/Full-screen sinovlari tasdiqlanmagan. Qo‘lda bajariladigan qabul sinovlari `ANDROID-QURILMA-SINOVI-2.20.2-UZ.md` faylida berilgan.

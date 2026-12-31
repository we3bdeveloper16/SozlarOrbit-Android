# So‘zlarOrbit 2.20.4 — test hisoboti

## Avtomatik tekshiruvlar

Quyidagi JavaScript test to‘plamlarining barchasi bajarildi:

- `native-architecture.test.js` — PASS (26 tekshiruv)
- `popup-flow.test.js` — PASS (17 tekshiruv)
- `queue-dispatch.test.js` — PASS (8 yangi dispatch tekshiruvi)
- `queue-logic.test.js` — PASS (7 tekshiruv)
- `priority-queue.test.js` — PASS
- `unified-error-group.test.js` — PASS

Yangi dispatch tekshiruvlari:

1. Navbat boshidagi tayyor guruh aniqlanadi.
2. Faqat QueueManager boshidagi guruh chaqiriladi.
3. Mashq faol bo‘lsa ikkinchi oyna ochilmaydi.
4. Uyqu vaqtida chaqiruv kechiktiriladi.
5. ACTION_FIRE darhol yuboriladi.
6. Takroriy WebView sync dublikat chaqiruv yaratmaydi.
7. Mashq qulfdan chiqqanda keyingi bosh guruh chaqiriladi.
8. Receiver navbat boshini qayta tekshiradi.

XML manifest tekshiruvi va JS testlar bajarildi.

## Build holati

`bash gradlew --no-daemon assembleDebug` ishga tushirildi, ammo Gradle 8.9 distributivini `services.gradle.org` dan yuklash `UnknownHostException` bilan to‘xtadi. Muhitda `ANDROID_HOME` va `ANDROID_SDK_ROOT` ham sozlanmagan. Shu sabab Kotlin/Android kompilyatsiyasi va APK build tasdiqlanmadi.

## Qurilma sinovlari

Haqiqiy Android qurilmada boot, Doze, exact alarm, full-screen intent va overlay ruxsatlari bilan sinov o‘tkazilmadi. Bu testlar bajarilgan deb belgilanmagan.

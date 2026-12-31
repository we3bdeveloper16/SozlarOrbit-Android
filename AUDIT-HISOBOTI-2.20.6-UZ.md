# So'zlar Orbit 2.20.6 — to'liq statik audit va sinov hisoboti

Sana: 2026-12-28

## Qamrov
- Android loyiha konfiguratsiyasi: `settings.gradle.kts`, root/app `build.gradle.kts`, Gradle wrapper.
- Android manifest, ruxsatlar, activity/receiver ro'yxati.
- Kotlin native qatlam: `MainActivity`, `OrbitDatabase`, `OrbitServices`, `ReminderReceiver`, `ReminderNotification`, `QuietHours`, `PracticeOverlayActivity`.
- WebView interfeysi: `app/src/main/assets/index.html` ichidagi inline JavaScript sintaksisi.
- `tests/*.test.js` dagi mavjud regression va arxitektura testlari.

## Tuzatilgan muammo
- `gradlew` fayli arxivda executable ruxsatisiz kelgan. Shu sabab `./gradlew` chaqiruvi `Permission denied` bilan to'xtardi. Faylga executable (`+x`) ruxsati berildi.

## Tekshiruv natijalari

| Tekshiruv | Natija | Izoh |
|---|---|---|
| Node.js regression testlari | PASS | 8 ta test fayli, 8/8 muvaffaqiyatli, 0 ta yiqilgan |
| `index.html` inline JavaScript sintaksisi | PASS | 1 ta inline script `node --check` orqali tekshirildi |
| Native arxitektura statik tekshiruvi | PASS | SQLite tranzaksiyalari, navbat sig'imi/ustuvorligi, snooze, quiet hours, alarm/boot tiklash va notification yo'llari tekshirildi |
| Manifest va native komponentlar | PASS (statik) | Manifestdagi activity/receiver va ruxsatlar manba kod bilan solishtirildi |
| Gradle wrapper ishga tushishi | QISMAN | Executable ruxsati tuzatildi; wrapper endi ishga tushadi, ammo Gradle 8.9 yuklanishi kerak |
| Android unit test / APK build | BLOKLANGAN | `services.gradle.org` DNS/tarmoq orqali ochilmadi (`UnknownHostException`). APK yig'ilgani yo'q |
| Haqiqiy Android qurilmada sinov | BAJARILMADI | Ushbu muhitda Android qurilma/emulator mavjud emas |

## Regression testlar tafsiloti

- `native-architecture.test.js`
- `popup-flow.test.js`
- `priority-queue.test.js`
- `queue-dispatch.test.js`
- `queue-immediate-admission.test.js`
- `queue-logic.test.js`
- `unified-error-group.test.js`
- `v123-removed.test.js`

Buyruq: `node --test tests/*.test.js`

Natija: 8 test suite muvaffaqiyatli yakunlandi.

## Jarayonlar bo'yicha statik qamrov

1. Ma'lumotlarni saqlash: SQLite jadvallari, event ID takrorlanmasligi va tranzaksiya ishlatilishi tekshirildi.
2. Guruh/vazifa/navbat: navbat sig'imi 3, ustuvor xatolar guruhi, navbat boshidagi vazifani tanlash va takroriy popupdan himoya testlar bilan tekshirildi.
3. Mashqni boshlash/tugatish: native bridge, to'g'ridan-to'g'ri mashqni ochish, yakunlash va vazifani bo'shatish oqimi statik kontrakt testlarida tekshirildi.
4. Kechiktirish (snooze): doimiy saqlash va navbat boshidagi vazifani o'tkazib yubormaslik qoidalari tekshirildi.
5. Interval va pauza: 5 daqiqalik chegara, muzlatilgan qolgan vaqtni tiklash va quiet-hours sharti tekshirildi.
6. Eslatmalar: alarm receiver, boot/timezone o'zgarishidan keyin qayta moslashtirish va notification fallback yo'llari tekshirildi.
7. WebView interfeysi: inline JavaScript sintaksisi tekshirildi.
8. V1/V2/V3: olib tashlangan modulga oid regression test muvaffaqiyatli; Sentence/Tense yo'nalishi test kontraktida saqlangan.

## Cheklov va keyingi zarur tekshiruv

Bu audit manba kod va mavjud avtomatlashtirilgan testlar doirasida bajarildi. APK kompilyatsiyasi, Kotlin/Android compiler tekshiruvi, real notification/overlay/alarm ishlashi, Android versiyalari bo'yicha ruxsat dialoglari va qurilma restartidan keyingi xatti-harakatni tasdiqlash uchun Gradle 8.9 hamda Android SDK bilan internetga chiqadigan CI yoki Android qurilma kerak. Shu sabab loyiha to'liq qurilmada sinovdan o'tdi deb hisoblanmasligi kerak.

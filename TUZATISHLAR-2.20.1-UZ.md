# 2.20.1 — navbat va interval tuzatishlari

## Tuzatildi
- Markaziy guruh navbati faqat intervali tugagan (`00:00`) guruhlarni haqiqiy 3 ta o‘ringa qabul qiladi.
- Navbatdagi mavjud guruhlarning tartibi saqlanadi; yangi muddati tugagan guruhlar `expiredAt` / `dueAt` va G-ID tartibida qo‘shiladi.
- Kelajakdagi guruhlar navbat a’zosi hisoblanmaydi; ular faqat bo‘sh o‘rin doirasida Android alarmini oldindan rejalashtirish uchun uzatiladi.
- Navbat to‘lganda tashqi guruh 5 daqiqalik chegarada muzlaydi. Agar navbat to‘lgan paytda unda 3 daqiqa qolgan bo‘lsa, aynan 3 daqiqa saqlanadi; 5 daqiqaga sun’iy oshirilmaydi.
- `frozenRemainingMs`, `frozenAt`, `originalDueAt` va `expiredAt` guruh obyektida saqlanadi.
- Navbatdan joy bo‘shaganda muzlatilgan guruh qolgan vaqtining o‘zidan davom etadi.
- Muddati tugagan guruh `EXPIRED_WAITING` mazmunida qoladi; u muzlatilmaydi va boshqa guruhlar ustidan navbatga kiritilmaydi.
- Mashq muvaffaqiyatli tugagach yangi interval boshlanadi va eski freeze/expired maydonlari tozalanadi.
- `Keyinroq` ketma-ketligi 15 → 30 → 60 → 90 → 120 → 120 daqiqa qilib o‘zgartirildi. Bosqich mashq tugaguncha saqlanadi va boshqa eslatmalar sababli surilmaydi.
- Eski 5/15/30/60/180/1440 daqiqalik dialog va 5 daqiqalik snooze-to‘qnashuv mexanizmi olib tashlandi.
- 23:00–10:00 tinch vaqt sozlamasi saqlandi; Android scheduler shu vaqt oralig‘idagi eslatmani 10:00 dan keyinga suradi.
- Ishlatilmayotgan `LaterQueue.kt` olib tashlandi.

## Tekshiruv
- `node --check` — JavaScript sintaksisi: PASS.
- `node tests/queue-logic.test.js` — 7 ta navbat/muzlatish invariant testi: PASS.
- Android APK build — bajarilmadi: muhitda Android SDK yo‘q va Gradle 8.9 yuklash serveri (`services.gradle.org`) tarmoqqa ulanmaydi. Shuning uchun Kotlin kompilyatsiyasi va real Android qurilma sinovi tasdiqlanmagan.

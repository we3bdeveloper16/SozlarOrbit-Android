# So'zlar Orbit — 2.11 mustaqil eslatmalar

## Asosiy o'zgarishlar
- Guruhlar ketma-ket ochilish darvozasidan chiqarildi: to'liq guruhlarning har biri o'zining 1-intervalini mustaqil oladi.
- Faol guruhning intervali yoki `nextReviewAt` qiymati boshqa guruh sababli o'zgartirilmaydi.
- Xato va qiyin so'zlar alohida navbat yozuvlari sifatida saqlanadi.
- Umumiy 2 daqiqalik cooldown olib tashlandi. Umumiy qatlam endi intervalni boshqarmaydi; faqat ayni vaqtda bitta popup ochilishini ta'minlaydi.
- Navbat barcha vazifalarni haqiqiy keyingi vaqt bo'yicha solishtiradi; eng erta vaqti kelgan vazifa birinchi ochiladi.
- Interval vaqti tahrirlanganda faqat shu vazifaning eski snooze/retry holati bekor qilinadi. Boshqa guruhlar o'zgarmaydi.
- Monitoring guruhlar, xato va qiyin so'zlarni `nextReviewAt` bo'yicha birlashtirib, eng yaqin vazifani ko'rsatadi.
- Har bir xato/qiyin so'z sessiyasi uchun 15 tagacha so'z olinadi (`WORD_GROUP_SIZE = 15`).

## Muhim arxitektura farqi
Har bir guruh va so'z toifasi intervalni o'zi hisoblaydi. Android `ReminderScheduler` endi interval egasi emas: u faqat barcha mustaqil vaqt belgilarini solishtirib, eng erta tayyor vazifaga signal beradi. Bir vaqtning o'zida ikki popup ochilmasligi uchun faol sessiya qulfi saqlanadi.

## Tekshiruv
- HTML ichidagi JavaScript `node --check` orqali sintaksis tekshiruvidan o'tdi.
- Gradle/Kotlin build bajarilmadi: Gradle 8.9 distributivi internetdan yuklanishi kerak, muhitda `services.gradle.org` DNS ulanishi mavjud emas.
- Real Android qurilmada pop-up, lock screen, autostart va batareya cheklovlari sinovdan o'tkazilishi kerak.

# So‘zlar Orbit 2.12.0 — doimiy navbat ko‘rsatkichi va faol nazorat

## Kiritilgan o‘zgarishlar
- Interval monitoringida guruhlar, xato so‘zlar va qiyin so‘zlar bitta vaqt bo‘yicha tartiblangan ro‘yxatda ko‘rsatiladi.
- Birinchi bo‘lib ochiladigan vazifa `🥇 BIRINCHI OCHILADI` belgisi bilan ko‘rsatiladi.
- Keyingi 20 ta eslatma vaqt bo‘yicha oldindan ko‘rinadi; sanalar va qolgan vaqtlar jonli yangilanadi.
- Android `upcomingReminders()` natijasi endi `at` vaqti, priority va pending holati bo‘yicha tartiblangan hamda rank beradi.
- Foreground service har 60 soniyada health-check bajaradi; navbat signali yo‘qolgan yoki muddati o‘tgan bo‘lsa tiklaydi.
- Har 5 daqiqada scheduler signalni qayta ro‘yxatdan o‘tkazadi. Bu takroriy alarmni cheksiz tez-tez yaratmaslik uchun cheklangan.
- Guruhlarning `dueAt` va interval qiymatlari o‘zgartirilmaydi; scheduler faqat eng yaqin vazifani tanlaydi.

## Muhim Android cheklovi
Android/MIUI fon jarayonini majburan to‘xtatishi, force-stop qilishi yoki fon Activity ochilishini bloklashi mumkin. Foreground Service, AlarmManager, boot receiver va ruxsatlar barqarorlikni oshiradi, lekin 100% uzluksizlikni kafolatlamaydi. Redmi qurilmada Autostart, batareya cheklovlari va overlay ruxsatlari yoqilgan bo‘lishi kerak.

## Tekshiruv
Manba kodi yangilandi. APK build va real qurilma sinovi alohida bajarilishi kerak.


## 2.12.1 — sekund aniqligi
- Monitoringdagi rejalashtirilgan vaqtlar `HH:mm:ss` formatida ko‘rsatiladi.
- Qolgan vaqt kun/soat/daqiqadan tashqari soniyagacha hisoblanadi; yaxlitlash yuqoriga qilinadi, shuning uchun 0 ga erta tushmaydi.
- Bu ko‘rsatish aniqligi; Android alarmining real ishga tushish aniqligi qurilma, Doze va ruxsatlarga bog‘liq.

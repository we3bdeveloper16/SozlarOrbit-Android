# So‘zlar Orbit 2.14.1 — integratsion tekshiruv hisoboti

## Aniqlangan va tuzatilgan xato
Oldingi `reconcileSequentialUnlocks()` funksiyasi `GAME.start()` ichida guruh `learning` holatiga o'tgach chaqirilardi. Funksiya `learning` holatini alohida saqlamagani sabab uni yana `ready` qilib qo'yishi mumkin edi. Bu sessiya tiklanishi va guruh navbati uchun xavf tug'dirardi.

Tuzatish:
- `learning` holati saqlanadi.
- O'rganish tugamaguncha keyingi guruh LOCKED qoladi.
- LOCKED guruhni `GAME.start(..., 'learn')` orqali bevosita boshlash rad etiladi.
- Saqlangan faol sessiyani davom ettirishga ruxsat beriladi.

## Bajarilgan avtomatlashtirilgan tekshiruvlar
1. Guruhlar boshlanishida faqat birinchi guruh READY, qolganlari LOCKED.
2. Birinchi guruh LEARNING holatiga o'tganda shu holat saqlanadi.
3. Birinchi guruh mashqi tugagach faqat uning intervali boshlanadi; ikkinchi guruh READY bo'ladi.
4. Ikkinchi guruh tugamaguncha uchinchi guruh LOCKED va intervali bo'sh qoladi.
5. Ikkinchi guruh tugagach uning intervali aynan o'z tugash vaqtidan hisoblanadi.
6. Birinchi guruh takrorlanganda faqat birinchi guruh intervali siljiydi; ikkinchi guruh vaqti o'zgarmaydi.
7. Muvaffaqiyatsiz takrorlash interval bosqichini oshirmaydi.
8. Muvaffaqiyatli takrorlash faqat tegishli guruh intervalini oshiradi.
9. JavaScript sintaksisi `node --check` orqali tekshirildi.
10. ZIP yaxlitligi tekshirildi.

## Hali bajarilmagan
- Android/Kotlin compile va APK build: Gradle 8.9 distributivi internetdan yuklanmagani sababli bajarilmadi (`services.gradle.org` DNS/ulanish yo'q).
- Redmi qurilmada haqiqiy popup, lock-screen, reboot va force-stop sinovlari bajarilmadi.
- Android alarmning real vaqt aniqligi qurilma va OS ruxsatlariga bog'liq.

## Ishlash qoidasi
Guruh 1 o'rganish tugagach interval oladi. Guruh 2 ochiladi va faqat o'zining 15 so'zlik mashqi tugagach interval oladi. Shu tartibda barcha guruhlar ketma-ket faollashadi. Avval o'rganilgan guruhlar esa o'z intervali kelganda mustaqil takrorlash pop-upini oladi.

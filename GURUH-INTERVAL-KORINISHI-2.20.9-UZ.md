# So'zlarOrbit 2.20.9 — Guruh interval monitoring ko'rinishi

## O'zgarish
- Har bir guruh kartasida interval bosqichi va bosqichlar yo'li ko'rsatiladi.
- ACTIVE guruhlar uchun joriy interval, qolgan vaqt, rejalashtirilgan ochilish vaqti va keyingi interval ko'rsatiladi.
- READY/LEARNING/LOCKED/BUILDING guruhlar uchun boshlang'ich bosqich (0/N), birinchi interval davomiyligi va nima sababdan hisoblagich hali boshlanmagani ko'rsatiladi.
- MASTERED guruhlar uchun barcha interval bosqichlari yakunlangani ko'rsatiladi.
- UI ko'rinishi o'zgardi; interval hisoblash, SRS holatlari, navbatga qabul qilish va Android chaqiruv mexanizmi o'zgartirilmadi.

## Muhim interval qoidasi
Birinchi interval hisoblagichi birinchi o'quv mashqi to'liq yakunlangandan keyingina boshlanadi. Ungacha ko'rsatilgan birinchi interval — rejalashtirilgan interval, qolgan vaqt hisoblanmaydi. LOCKED guruh oldingi guruhning ochilish shartini kutadi.

## Tekshiruv
- Inline JavaScript `node --check` tekshiruvidan o'tdi.
- Eski testlardan queue-immediate-admission.test.js o'tmadi: u yangi/READY guruhlarni navbatga kiritishni talab qiladi; bu loyiha uchun amaldagi qat'iy talabga zid va eskirgan test.
- Qolgan mavjud JS testlari muvaffaqiyatli o'tdi.
- Gradle/APK build ushbu tekshiruvda bajarilmadi.

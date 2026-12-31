# So'zlar Orbit 2.4 — Popup va interval navbati

## O'zgarishlar

- Android asosiy ilovasi boshqaruv markazi bo'lib qoldi; mashqni boshlash/davom ettirish tugmalari asosiy oynada yashiriladi. Mashq PracticeOverlayActivity popup oynasida ishlaydi.
- Flash popup'da har bir til tomoni 6 soniya ko'rsatiladi (inglizcha yoki o'zbekcha, so'ng jufti). To'liq mashq tugmasi popup ichida qoladi.
- Ketma-ket guruh qulfida oldingi guruh interval 1 ni muvaffaqiyatli tugatgach, keyingi tayyor guruh interval 1 ga faollashadi. Oldingi guruh interval 2 da o'z mustaqil jadvalini davom ettiradi.
- Barcha `active` guruhlar Android eslatmalar navbatiga yuboriladi.
- Native scheduler endi bitta guruhning retry cooldown'i boshqa muddati kelgan guruh eslatmasini bloklamaydi. Har bir due/ready vazifa mustaqil hisoblanadi; bildirishnomalar bittadan, navbat bilan ko'rsatiladi.

## Muhim xulq

- Guruh intervali faqat uning barcha so'zlari mashqda muvaffaqiyatli bajarilganda keyingi bosqichga o'tadi; muvaffaqiyatsiz yoki tugallanmagan mashq joriy intervalni saqlaydi.
- Yangi ochilgan keyingi guruh interval 1 uchun o'zining `nextReviewAt` vaqtini oladi; avvalgi guruhning interval holati o'zgarmaydi.
- Android heads-up/full-screen ko'rsatish OS ruxsatlari va qurilma siyosatiga bog'liq.

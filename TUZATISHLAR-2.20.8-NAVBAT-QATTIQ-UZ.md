# So‘zlarOrbit 2.20.8 — interval navbati qat’iyligi

- `ready` va `learning` guruhlar interval eslatma navbatiga endi avtomatik qo‘shilmaydi.
- Navbatga faqat `active` holatdagi, haqiqiy `nextReviewAt` qiymati mavjud guruhlar nomzod bo‘ladi.
- Guruhning `nextReviewAt` vaqti kelmaguncha eski/stale chaqiruv ham mashqni ocholmaydi; 60 soniyalik oldindan ruxsat olib tashlandi.
- Monitoringda guruhning joriy intervali, tugash vaqti, navbatga kirgan-kirmagani va navbatdagi o‘rni ko‘rsatiladi.
- Avtomatik pop-up mexanizmi mavjud native navbat boshini chaqirish oqimida qoldirildi; navbatga qabul qilingan due guruh avtomatik chaqiriladi (auto-popup vaqti yoqilgan, quiet-hours tugagan va mashg‘ulot band bo‘lmagan holatda).

Muhim: dastlabki yangi guruhni o‘rganish (READY/LEARNING) interval takrorlash navbatidan alohida oqim bo‘lib qoladi. Guruhning SRS intervali uning o‘rganish bosqichi tugagach boshlanadi; shu mavjud SRS boshlanish qoidasi o‘zgartirilmadi.

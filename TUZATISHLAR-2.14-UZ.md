# So‘zlar Orbit 2.14.0 — guruhlarni ketma-ket ochish

## Yangi aniq qoida
1. To'liq guruhlar orasida faqat eng birinchi o'rganilmagan guruh `READY` bo'ladi.
2. Qolgan guruhlar `LOCKED` holatida turadi; ularga `nextReviewAt` berilmaydi.
3. Foydalanuvchi ochiq guruhdagi mashqni to'liq tugatganda `SRS.completeLearning()` ishlaydi.
4. Shu paytdan faqat o'sha guruhning intervali boshlanadi (`nextReviewAt = tugash vaqti + interval`).
5. `DB.saveGroups()` orqali navbat qayta hisoblanadi va keyingi bitta guruh `READY` bo'ladi.
6. Ikkinchi guruh tugatilmaguncha uchinchi guruh `LOCKED` qoladi.
7. Oldingi guruhlarning allaqachon boshlangan takrorlash intervallari davom etadi; yangi guruhlar esa o'z mashqi tugamaguncha interval hisoblamaydi.
8. Xato va qiyin so'zlar o'z mustaqil takrorlash jadvalida qoladi; guruhlarning ochilish ketma-ketligini o'zgartirmaydi.

## Import
Import qilingan so'zlar avtomatik o'rganilgan deb belgilanmaydi. Birinchi to'liq guruh mashqqa tayyor bo'ladi; importning o'zi interval taymerini boshlamaydi.

## Eski ma'lumotlar migratsiyasi
Birinchi ishga tushishda oldingi versiyalarda avtomatik faollashtirilgan, hali review tarixi bo'lmagan keyingi guruhlar LOCKED navbatiga qaytariladi. So'zlar va guruh ID'lari o'chirilmaydi. Birinchi faol guruh saqlanadi; review tarixi bor guruhlar saqlanadi.

## Tekshiruv
Manba kodi yangilandi. APK build va real qurilma sinovi hali bajarilmagan.

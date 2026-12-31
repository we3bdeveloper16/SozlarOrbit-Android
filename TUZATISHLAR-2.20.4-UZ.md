# So‘zlarOrbit 2.20.4 — tuzatishlar

## Asosiy tuzatish: navbatga kirishi bilan chaqiruv

Oldingi oqimda navbatning boshidagi guruh uchun scheduler alarmi rejalashtirilgan bo‘lsa-da, navbat holati yangilangani bilan darhol `ReminderReceiver` ishga tushmasligi mumkin edi. Natijada guruh navbatga qo‘shilgan, lekin pop-up chaqiruvi keyingi watchdog/alarmgacha kechikishi mumkin edi.

2.20.4 da:

1. `ReminderScheduler.replaceTasks()` SQLite task snapshotini yangilab, `QueueManager.reconcile()` orqali haqiqiy navbatni qayta hisoblaydi.
2. `dispatchQueueHeadIfReady()` faqat `nextDueTask()` qaytargan, ya'ni muddati yetgan va QueueManager navbatining boshida turgan guruhni oladi.
3. Chaqiruv `ReminderReceiver.ACTION_FIRE` orqali darhol yuboriladi.
4. Navbatning ikkinchi yoki uchinchi guruhiga navbati kelmasdan pop-up ochilmaydi.
5. Oldingi mashq qulfdan chiqqanda `PRACTICE_SLOT_RELEASED` sababi bilan yangi bosh guruh darhol chaqiriladi.
6. 15 soniyalik persistent dispatch latch WebView bir necha marta sync qilganda dublikat broadcast yuborilishining oldini oladi.
7. Receiver ishga tushganda latch tozalanadi; Receiver yana QueueManager bosh-guruhini tekshiradi.
8. Uyqu vaqti, snooze, mashq faol holati, bitta faol overlay va notification/full-screen fallback qoidalari saqlanadi.

## O‘zgarmagan asosiy qoidalar

- Navbat maksimal 3 guruh.
- Navbatga faqat intervali tugagan guruh kiradi.
- Navbat to‘la bo‘lsa, boshqa guruhlar 5:00 chegarasida muzlatiladi.
- Muzlatilgan guruhning haqiqiy qolgan vaqti o‘zgartirilmaydi.
- Keyinroq bosilganda guruh navbatdagi o‘rnini saqlaydi.
- Xato/Difficult so‘zlar yagona xatolar guruhiga yig‘iladi; 15 elementda ustuvorlik oladi.
- Mashq tugamaguncha guruh navbatdan chiqarilmaydi.
- Uyqu vaqti 23:00–10:00.

## Android cheklovi

Ilova ekranda bo‘lsa, Receiver mashq Activity oynasini bevosita ochadi. Ilova fon rejimida bo‘lsa, Android 10+ background activity start cheklovlari sabab full-screen notification yo‘li ishlatiladi; u ham Android versiyasi, notification ruxsati va Full-screen Intent ruxsatiga bog‘liq. Shuning uchun har qanday Android qurilmada foydalanuvchi aralashuvisiz majburiy Activity ochilishi kafolatlanmaydi.

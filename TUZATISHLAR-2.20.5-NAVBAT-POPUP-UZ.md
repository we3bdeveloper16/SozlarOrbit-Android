# So'zlar Orbit 2.20.5 — Navbat va pop-up tuzatishi

- Yangi `learning` yoki `ready` guruh navbatga qo'shilishi bilan `dueAt=now` holatida navbatga kiritiladi.
- Navbatning birinchi mos guruhini Android navbat dispetcheri darhol chaqiradi; guruhlar navbat tartibini saqlaydi.
- Pop-up chaqirilmagan yoki bildirishnoma yetkazilmagan holatlarda qayta urinish shu vazifaning `retryMs` intervaliga tayanadi.
- `Keyinroq` vaqtini saqlash mexanizmi o'zgartirilmadi: har bir guruhning snooze vaqti alohida saqlanadi.
- Alohida “Tugallanmagan popup va majburiy eslatma” sozlamalari olib tashlandi.
- V1/V2/V3 kengaytirilgan qo'shish tugmasi olib tashlandi.
- JS regressiya testlari va mavjud navbat/pop-up testlari o'tkazildi.

## Tekshiruv
Node.js testlari muvaffaqiyatli o'tdi. Android Gradle build tekshirilmadi: Gradle 8.9 distributivi muhitda yo'q va `services.gradle.org` manziliga tarmoq ulanishi mavjud emas.

# So‘zlar Orbit — mantiqiy tuzatishlar

## Saqlangan mexanizmlar
- WebView o‘quv dvigateli va uning SRS ma’lumotlari o‘zgartirilmadi.
- Guruh, qiyin so‘z, xato so‘z va tugallanmagan mashqlar uchun bitta native reminder queue saqlandi.
- `pendingSince`, `nextRetryAt`, retry interval va task key modeli saqlandi.
- Full-screen practice Activity va Android permission flow saqlandi.

## Tuzatishlar
1. `scheduleNext()` va `nextDueTask()` endi bir xil head-of-line ustuvorlik qoidasidan foydalanadi. Muddati o‘tgan vazifa navbat boshida qoladi; hali muddati kelmagan vazifalar orasida eng yaqin dueAt tanlanadi.
2. Budilnik yoqilgan/o‘chirilgan holati uchun alohida Android notification channel ishlatiladi. Android 8+ kanal ovozi o‘zgarmasligi sababli yangi `_alarm_v3` va `_silent_v3` kanallari qo‘llanadi.
3. Mashq muvaffaqiyatli tugagach Activity yopilganda global queue lock bo‘shatiladi. Oldingi kodda tugallangan task uchun `practice_active` true qolib, navbat to‘xtab qolishi mumkin edi.
4. Launcher ochilishi endi har safar faol mashqni majburan o‘chirmaydi. Faqat 12 soatdan ortiq davom etgan, ehtimol process death sabab qolib ketgan lock tiklanadi. Reboot receiver esa rebootdan keyin lockni tozalaydi.

## Tekshiruv
- AndroidManifest XML parse: OK.
- HTML ichidagi JavaScript `node --check`: OK.
- ZIP yaxlitligi: tekshirildi.
- APK build: bajarilmadi; Gradle 8.9 uchun `services.gradle.org` tarmoqdan yechilmagani sabab `UnknownHostException` qaytdi.
- Qurilmada runtime test: bajarilmadi.

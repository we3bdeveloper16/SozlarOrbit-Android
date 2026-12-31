# So'zlar Orbit 2.2.0 — tuzatishlar

O'quv algoritmi, intervallar, so'zlar bazasi va dizayn o'zgartirilmadi.

## Hisobotdagi 6 ta xavf
1. Eski sessiya yangi vazifani egallashi — tasdiqlandi, tuzatildi. Bildirishnoma task key bilan keladi.
   Boshqa mashqning progressi o'chirilmaydi, kutish joyiga saqlanadi (`so_parked_sessions`).
2. Qo'lda ochilgan mashq ustiga boshqa oyna — tasdiqlandi, tuzatildi (oyna band bo'lsa almashtirilmaydi).
3. IndexedDB yozuvlari o'chishi — tasdiqlandi, tuzatildi. Ta'siri kichik edi: bu baza faqat nusxa.
4. Qayta yuklashdan keyin nomuvofiqlik — 1-band bilan birga hal bo'ldi.
5. Ayrim mashqlar native navbatga ulanmagani — Word Battle, gap/fe'l va aralash mashqda muddat yo'q,
   shuning uchun navbatga vazifa qo'shilmadi; ular faqat oynani band qiladi.
6. PendingIntent to'qnashuvi — ehtimoli juda kichik edi; baribir har vazifaga alohida manzil berildi.

## Hisobotda yo'q, tekshiruvda topilgan xatolar
- Qo'lda ochilgan mashq yopilgach qulf qolib ketar va eslatmalar to'xtardi.
- Yakunlangan mashqdan boshqa ilovaga o'tib qaytilsa, qulf qolib ketardi.
- Ilova jarayoni o'chirilsa (xotiradan tozalansa), eslatmalar ilova ochilmaguncha kelmasdi.
- Ilova har ochilganda tugallanmagan vazifa eslatmasi kechga surilardi.
- Word Battle va gap/fe'l mashqi ekranda ko'rinmasdi; gap/fe'l mashqi ochilsa qulardi.
- Flash eslatma tugagach, shu vazifaning keyingi eslatmasi qulardi.
- Yozilayotgan javob maydoni har 5 soniyada qayta chizilardi.
- Boshqa guruh boshlansa, oldingi tugallanmagan mashq progressi o'chardi.
- Bildirishnomada so'ralgan guruh o'rniga eng eski guruh ochilardi.

## Tekshirilgani
- Brauzerda (Chromium), Android ko'prigi soxtalashtirilgan holda: mashq oynalari va sessiya almashishlari.
- Kotlin 2.0.21 kompilyatorida, soxta Android sinflari bilan: 12 ta hayot sikli stsenariysi.

## Tekshirilmagani
- Haqiqiy Android SDK bilan APK yig'ish.
- Telefonda (Redmi) sinov: fon rejimi, qulflangan ekran, ovoz, batareya cheklovlari.

## O'rnatishdan OLDIN
Ilovada zaxira nusxa (backup) oling. Boshqa kompyuterda yig'ilgan APK eski ilova ustiga o'rnatilmasligi
mumkin (imzo farqi). Eski ilovani o'chirsangiz, ma'lumotlar ham o'chadi.

## Telefonda sinab ko'rish
1. Guruh mashqini yarmida yopib, boshqa guruh bildirishnomasini bosing, keyin birinchisiga qayting.
2. Mashqni ochib, ilovani oxirgi ilovalardan surib tashlang va qayta eslatish vaqtini kuting.
3. Telefonni o'chirib yoqing va eslatma kelishini kuting.

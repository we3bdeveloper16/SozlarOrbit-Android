# So‘zlar Orbit — fon ishlashi va pop-up ruxsatlari

## Avtomatik ishga tushish
- Ilova birinchi marta ochilganda `ReminderService` foreground service sifatida ishga tushadi.
- Android qayta yuklanganda `BOOT_COMPLETED` orqali xizmat va navbat tiklanadi.
- Ilova yangilanganda `MY_PACKAGE_REPLACED` orqali navbat tiklanadi.
- Ekran qulfdan ochilganda xizmat holati qayta tekshiriladi.
- Recent Apps ro'yxatidan ilova surib yopilganda `onTaskRemoved` 15 soniyadan keyin tiklash signalini rejalashtiradi.
- Foreground service `START_STICKY` rejimida ishlaydi; tizim jarayonni xotira sababli o'ldirsa, Android uni qayta yaratishga urinishi mumkin.

## Redmi/Xiaomi uchun qo'lda yoqiladigan sozlamalar
1. Sozlamalar → Ilovalar → Ruxsatlar → Autostart — yoqing.
2. Batareya tejash → So‘zlar Orbit → Cheklovsiz / No restrictions.
3. Boshqa ilovalar ustida ko'rsatish — ruxsat bering.
4. Qulflangan ekranda ko'rsatish va fon qalqib chiquvchi oynalari — yoqing.
5. Android 12+ da aniq signallar ruxsatini yoqing.
6. Android 13+ da bildirishnoma ruxsatini yoqish tavsiya etiladi; foreground service bildirishnomasi xizmat holatini ko'rsatadi.

## Muhim cheklov
Android'da foydalanuvchi ilovani **Force stop / Majburan to'xtatish** qilsa, tizim ilovaning receiver, alarm va xizmatlarini bloklaydi. Bunday holatda ilova o'zini yashirincha qayta ishga tushira olmaydi. Foydalanuvchi ilovani qo'lda qayta ochishi kerak. Recent Apps'dan surib yopish Force stop bilan bir xil emas, lekin ayrim ishlab chiqaruvchi ROM'lari fon xizmatini ham to'xtatishi mumkin. Hech bir oddiy Android ilovasi 100% doimiy ishlashni kafolatlay olmaydi.

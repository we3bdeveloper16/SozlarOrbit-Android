# So‘zlar Orbit 2.13.0 — avtomatik fon ishga tushishi

- Ilova ochilishi bilan foreground ReminderService start qilinadi.
- `START_STICKY` saqlangan.
- Telefon qayta yoqilishi va ilova yangilanishi receiver orqali tiklanadi.
- `USER_PRESENT` paytida xizmat/navbat qayta tekshiriladi.
- Recent Apps'dan surib yopilganda `onTaskRemoved` 15 soniyalik recovery signalini rejalashtiradi.
- Recovery receiver stale practice lockni tiklaydi va eslatma navbatini qayta rejalashtiradi.
- Redmi/Xiaomi Autostart, batareya istisnosi, overlay va lock-screen popup ruxsatlari bo'yicha ko'rsatma qo'shildi.

**Cheklov:** Android `Force stop / Majburan to'xtatish` holatida ilovaning barcha fon ishlarini bloklaydi. Uni oddiy ilova o'zi chetlab o'tolmaydi. Recent Apps'dan surish va Force stop bir xil emas.
APK build va real Redmi qurilma sinovi hali bajarilmagan.

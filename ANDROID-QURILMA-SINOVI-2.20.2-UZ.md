# So‘zlarOrbit 2.20.2 — Android qurilma sinov protokoli

## Muhim holat
Ushbu muhitda Android SDK/Gradle 8.9 yuklanmadi va jismoniy Android qurilma ulanmagan. Shu sabab quyidagi qurilma sinovlari **bajarilgan deb belgilanmaydi**. Ular Redmi/Xiaomi va boshqa Android qurilmalarda yakuniy qabul sinovi uchun tayyorlandi.

## 1. Ruxsatlar
- Boshqa ilovalar ustida ko‘rsatish (SYSTEM_ALERT_WINDOW).
- Aniq signallar (SCHEDULE_EXACT_ALARM).
- Bildirishnomalar (POST_NOTIFICATIONS).
- Android 14+ to‘liq ekran ruxsati (USE_FULL_SCREEN_INTENT); ruxsat berilmasa oddiy yuqori ustuvor bildirishnoma fallback ishlashi kerak.
- Batareya optimizatsiyasi cheklovlari qurilma sozlamalarida tekshiriladi.

## 2. Navbat va pop-up
1. G1/G2/G3 guruhlarini navbatga kiriting.
2. G4 intervalini 5:01 ga qo‘ying: u ishlashi kerak.
3. G4 ni 5:00 ga olib keling: FROZEN bo‘lishi va 5:00 saqlanishi kerak.
4. G5 ni 3:00 qoldiq bilan navbat to‘la holatda tekshiring: aynan 3:00 saqlanishi kerak.
5. G1 ni mashqda qoldiring; G2/G3 boshqa popup sifatida ochilmasligi kerak.
6. G1 da “Keyinroq” bosing: 15 daqiqalik eslatma belgilanadi, G1 navbat boshida qoladi, G2/G3 chaqirilmaydi.
7. G1 mashqini to‘liq tugating: faqat shundan keyin navbat boshidagi keyingi guruh chaqiriladi.
8. G1 ni mashq o‘rtasida yoping: progress saqlanadi, guruh tugallangan deb belgilanmaydi.

## 3. Uyqu rejimi
- 22:59 da keladigan eslatma darhol ochilishi mumkin.
- 23:00–09:59 oralig‘idagi eslatma pop-up ko‘rsatmasligi kerak.
- Eslatma keyingi mahalliy 10:00 vaqtiga surilishi kerak.
- 10:00 dan keyin navbat boshidagi vazifa chaqirilishi kerak.
- Tinch soatlarda 5 daqiqalik interval chegarasi scheduler orqali qayta ishlanishi, ammo pop-up 10:00 gacha ochilmasligi kerak.

## 4. Boot / Doze / exact alarm
ADB orqali:
```bash
adb shell dumpsys alarm | grep -i sozlarorbit
adb shell dumpsys deviceidle force-idle
adb shell dumpsys deviceidle unforce
adb shell am broadcast -a android.intent.action.TIME_SET
adb shell am broadcast -a android.intent.action.TIMEZONE_CHANGED
adb shell am force-stop com.sozlarorbit.app
```
Qurilmani qayta yuklang va foydalanuvchi birinchi marta unlock qilgandan keyin `dumpsys alarm` orqali alarm qayta tiklanganini tekshiring.

## 5. Vaqt va vaqt zonasi
- Interval 20 daqiqaga qo‘yiladi.
- Qurilma soatini 10 daqiqa oldinga suring: monotonic deadline qolgan vaqtni saqlashi kerak.
- Soatni 10 daqiqa orqaga suring: qolgan vaqt sun’iy uzaymasligi kerak.
- Vaqt zonasini o‘zgartiring: intervalning real qolgan vaqti o‘zgarmasligi, 23:00–10:00 oynasi esa yangi mahalliy vaqtga moslashishi kerak.
- Telefonni qayta yuklang: yangi bootda saqlangan wall-clock due timestamp asosida tiklanishi kerak.

## 6. Qabul mezonlari
- Bir vaqtda faqat bitta overlay.
- Overlay faqat QueueManager tasdiqlagan navbat boshidagi vazifani ochadi.
- Snooze navbat joyini bo‘shatmaydi.
- Mashq tugallanmasa COMPLETED bo‘lmaydi.
- Reboot/Doze/vaqt zonasi o‘zgarishidan keyin takroriy alarm yoki takroriy overlay bo‘lmaydi.

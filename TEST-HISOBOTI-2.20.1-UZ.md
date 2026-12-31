# So‘zlarOrbit 2.20.1 — tekshiruv hisoboti

## Qamrov
Tekshirilgan manba: SozlarOrbit-Android 2.20.0 ZIP.
Tuzatilgan manba versiyasi: 2.20.1.

## Tuzatilgan joylar
1. JavaScript `QUEUE.admit()` endi 3 ta joyni faqat muddati tugagan guruhlar bilan to‘ldiradi.
2. Avvalgi navbat a’zolarining tartibi saqlanadi; navbatga yangi kiruvchilar interval tugash vaqti va G-ID bo‘yicha tanlanadi.
3. Kelajakdagi guruhlar navbat a’zosi emas; faqat mavjud bo‘sh o‘rinlar miqdorida kelajak alarmi sifatida uzatiladi.
4. `QUEUE.freeze()` 5:00 chegarasida muzlatadi va guruhning haqiqiy qolgan vaqtini `frozenRemainingMs` sifatida saqlaydi.
5. Navbat to‘lganda guruhda 3:00 qolgan bo‘lsa, 3:00 saqlanadi; 5:00 ga oshirilmaydi.
6. 00:00 bo‘lgan guruh `expiredAt` bilan muddati tugagan holatda qoladi; muzlatilgan guruh sifatida noto‘g‘ri tasniflanmaydi.
7. Joy bo‘shaganda muzlatilgan guruh aynan saqlangan qolgan vaqtidan davom etadi.
8. Mashq tugagach yangi interval boshlanadi; eski muzlatish va muddati tugash maydonlari tozalanadi.
9. `Keyinroq` ketma-ketligi 15 → 30 → 60 → 90 → 120 → 120 daqiqa qilib yangilandi. Har bir vazifa o‘z bosqichini saqlaydi; mashq yakunlanganda bosqich nollanadi.
10. Snooze vaqtiga boshqa eslatmalarning yaqinligi sababli qo‘shimcha 5 daqiqa qo‘shish bekor qilindi.
11. Ishlatilmayotgan `LaterQueue.kt` olib tashlandi.
12. 23:00–10:00 uyqu/tinch soat sozlamasi mavjud konfiguratsiya sifatida saqlandi.

## Avtomatik tekshiruvlar
- JavaScript sintaksisi (`node --check`): PASS.
- Navbat va muzlatish invariantlari: 7/7 PASS.
- AndroidManifest XML parse: PASS.
- Web manifest JSON parse: PASS.

Test fayli: `tests/queue-logic.test.js`
Ishga tushirish: `node tests/queue-logic.test.js`

## Build va qurilma cheklovi
Android APK build bajarilmadi. `./gradlew assembleDebug` Gradle 8.9 distributivini `services.gradle.org` dan yuklay olmadi (`UnknownHostException`). Ushbu muhitda Android SDK ham mavjud emas. Shu sabab Kotlin kompilyatsiyasi, APK o‘rnatish, real Android overlay, qayta yuklash va Redmi/Xiaomi fon rejimi sinovlari tasdiqlanmagan.

## Hali to‘liq bajarilmagan talablar
- To‘qqizta modul alohida Kotlin/JS servislariga to‘liq ajratilmagan; asosiy guruh intervali va navbat logikasi hanuz HTML ichidagi JavaScript qatlamida.
- DB tranzaksiyalari va hodisalar uchun to‘liq yagona event store/idempotency qatlami yo‘q; hozirgi saqlash localStorage + SharedPreferences asosida.
- Real Android qurilmada boot, Doze, exact alarm, full-screen intent va overlay ruxsatlari bilan sinov o‘tkazilmagan.
- Uyqu vaqtida eslatma 10:00 ga surilishi kodda bor, ammo qurilma soati/vaqt zonasi almashishi bilan amaliy test qilinmagan.

Natija: navbatning 3 joyi, 5 daqiqalik muzlatish, muzlatilgan vaqtni davom ettirish va snooze ketma-ketligi bo‘yicha manba kod tuzatildi va avtomatik JS testlari o‘tdi. To‘liq Android tayyor deb hisoblash uchun Android Studio/SDK muhitida build va qurilma sinovi hali shart.

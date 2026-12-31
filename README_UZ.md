# So‘zlarOrbit Android 2.20.4

## 2.20.4 — navbatga kirgan guruhni darhol chaqirish

- Navbat boshidagi muddati yetgan guruh uchun `ACTION_FIRE` darhol yuboriladi.
- Yangi guruh navbatga qo‘shilganda chaqiruv avtomatik boshlanadi, lekin navbat boshida bo‘lmasa popup ochilmaydi.
- Oldingi mashq tugab navbat joyi bo‘shaganda yangi bosh guruh darhol chaqiriladi.
- Bir vaqtning o‘zida faqat bitta mashq oynasi ochiladi.
- 15 soniyalik idempotent dispatch latch takroriy WebView synclardan keladigan dublikat chaqiruvlarni to‘sadi.
- Uyqu vaqti, snooze, faol mashq qulfi va QueueManager bosh-guruh tekshiruvi saqlanadi.

# So‘zlarOrbit Android 2.20.4

## 2.20.3 dagi muhim o‘zgarishlar
- Xato va Difficult so‘zlar uchun alohida interval va alohida tasklar bekor qilindi.
- Noto‘g‘ri javobli noyob so‘z/gaplar yagona xatolar havzasiga yig‘iladi.
- 15 ta element yig‘ilganda `group-errors` ustuvor vazifa sifatida markaziy 3 o‘rinli navbat boshiga chiqadi.
- Pop-up ochilganda qisqa majburiy eslatma emas, bevosita haqiqiy mashq ekrani ochiladi.
- Tugallanmagan xatolar mashqi saqlanadi va qayta ochilganda davom etadi.
- Oddiy guruhlar ro‘yxatida aynan joriy interval bosqichi/nomi ko‘rsatiladi.

# So‘zlar Orbit — Android (Kotlin + WebView) migratsiyasi

Ushbu loyiha `sozlar-orbit-v1v2v3.zip` ichidagi amaldagi So‘zlar Orbit HTML/CSS/JavaScript dasturini Android ilovasiga ko‘chiradi. Asl o‘quv mexanizmlari va boshqaruv sahifalari saqlangan, Android bilan ishlash uchun alohida native Activity va bildirishnoma qatlami qo‘shilgan.

## Asosiy o‘zgarishlar

1. **Faqat foydalanuvchi kiritgan so‘zlar**: standart 300 ta tayyor so‘z bazasi olib tashlangan. Yangi o‘rnatishda lug‘at bo‘sh ochiladi. Eski saqlangan bazadan faqat `custom=true` deb belgilangan, ya’ni foydalanuvchi kiritgan/import qilgan so‘zlar saqlanadi.
2. **Sozlanadigan guruh hajmi**: yangi guruhlar uchun 5, 10, 15, 20, 25, 30, 40 yoki 50 ta element tanlanadi. Sozlama faqat keyin yaratiladigan guruhlarga qo‘llanadi; mavjud guruhlar tarkibi va hajmi o‘zgarmaydi. Mashq sessiyasi guruhdagi barcha `wordIds` ni oladi — 15 ta bilan cheklanmaydi.
3. **Asosiy ilova — boshqaruv markazi**: Bosh sahifa, Guruhlar, Intervallar, Statistika va Sozlamalar bo‘limlari shu yerda qoladi. Asosiy oynada mashq savollari ko‘rsatilmaydi.
4. **Mashq oynasi alohida**: mashq boshlash amallari `PracticeOverlayActivity` ni ochadi. Mashqning savollari va javoblari shu alohida oynada ko‘rsatiladi.
5. **Native bildirishnoma va yagona navbat**: JavaScript SRS dvigateli keyingi vazifani Android `AlarmManager` ga uzatadi. Qiyin so‘zlar → xato so‘zlar → muddati kelgan guruhlar → yangi guruhlar tartibi saqlanadi. Har safar faqat navbatdagi vazifa bildiriladi; vazifa tugagach keyingisi avtomatik boshlanadi. Guruh vazifasi butun guruhni ketma-ket mashq qildiradi, bitta so‘z uchun alohida interval yaratmaydi. Bildirishnoma vazifa nomi va so‘zlar sonini ko‘rsatadi; bosilganda tegishli mashq oynasi ochiladi. Qurilma qayta yoqilganda navbat qayta rejalashtiriladi.
6. **Statistika va progress**: mavjud JavaScript statistikasi, guruh progressi, xato/qiyin so‘zlar va takrorlash tarixi saqlangan.

## Guruh hajmi

Standart yangi guruh hajmi 15 ta. Uni **Sozlamalar → Guruh hajmi** bo‘limidan o‘zgartirish mumkin. Masalan, 20 tanlansa keyingi yangi guruhlar 20 tadan tuziladi. Avvalgi guruhlar o‘zining saqlangan hajmida qoladi.

## Gradle Wrapper

Loyihaga `gradlew`, `gradlew.bat` va `gradle/wrapper/` qo‘shildi. Birinchi ishga tushirishda Gradle 8.9 internet orqali yuklanadi; keyingi safar keshlangan nusxa ishlatiladi.

- Linux/macOS/Termux: `./gradlew assembleDebug`
- Windows: `gradlew.bat assembleDebug`
- APK manzili: `app/build/outputs/apk/debug/app-debug.apk`

Wrapper uchun Java/JDK 17 va internet kerak. Android SDK Platform 35 ham o‘rnatilgan bo‘lishi kerak.

## Android Studio orqali ishga tushirish

- Android Studio (AGP 8.7.3 bilan mos versiya) o‘rnating.
- JDK 17 ni tanlang.
- Android Studio → **Open** → ushbu papkani tanlang.
- Gradle sync tugashini kuting.
- Android SDK Platform 35 va Build Tools o‘rnatilgan bo‘lsin.
- Telefonni USB debugging bilan ulang yoki emulator tanlang.
- **Run** tugmasini bosing.
- APK yaratish: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Android ruxsatlari va avtomatik ochilish chegaralari

- Android 13+ da `POST_NOTIFICATIONS` ruxsati kerak.
- Android 12+ da aniq alarm ruxsati mavjud bo‘lsa `setExactAndAllowWhileIdle`, aks holda `setAndAllowWhileIdle` ishlatiladi.
- Android 14+ da to‘liq ekran bildirishnomasi uchun `USE_FULL_SCREEN_INTENT` ruxsati ham tekshiriladi. Sozlamalardagi **Ruxsat berish** tugmasi kerakli Android ruxsat sahifasini ochadi.
- Bildirishnoma to‘liq ekran intent bilan yuboriladi; ruxsat berilgan va Android siyosati imkon bergan holatda `PracticeOverlayActivity` boshqa ilova ustidan ochilishi mumkin. Activity ekran yoqish va qulflangan ekranda ko‘rinish bayroqlaridan foydalanadi.
- Android 10+ fon rejimidan Activity ochilishini cheklaydi. Shuning uchun Instagram yoki boshqa ilova ustida avtomatik ochilish Android versiyasi, ishlab chiqaruvchi sozlamalari va full-screen ruxsatiga bog‘liq; mutlaq kafolat yo‘q. Ruxsat bo‘lmasa, bildirishnomani bosish orqali mashq ochiladi.
- Bu alohida Activity — `SYSTEM_ALERT_WINDOW` asosidagi suzuvchi oynani ishlatmaydi.
- Force stop qilingan ilovada Android alarm va eslatmalarni to‘xtatishi mumkin. Ilovani qayta ochish kerak.
- Batareya optimizatsiyasi/OEM (ayniqsa Xiaomi/Redmi) fon eslatmalarini kechiktirishi mumkin. Ilova uchun battery optimization cheklovini o‘chirib qo‘yish tavsiya etiladi.

## Muhim texnik ma’lumot

- Android package: `com.sozlarorbit.app`
- Min SDK: 26 (Android 8.0)
- Target SDK: 35
- Kotlin + Android WebView; HTML/JS ilova `app/src/main/assets/index.html` ichida.
- So‘zlar, guruhlar, progress va statistika WebView DOM Storage/localStorage da saqlanadi. Qurilma almashtirishdan oldin ilovaning Backup funksiyasidan foydalaning.

## Tekshiruv holati

Manba loyihasidagi asosiy muammo — Gradle Wrapper fayllari yo‘qligi edi. `gradlew`, `gradlew.bat`, wrapper konfiguratsiyasi va Gradle bootstrap qo‘shildi. AndroidManifest, WebView uchun internet ruxsati va JavaScript’dan native Activity ochish oqimi ham tuzatildi. Ushbu muhitda Android SDK mavjud emasligi sababli APK build va real qurilma sinovi bajarilmadi; build uchun SDK Platform 35 kerak.


## 2026-12-26 yangilanishi

- Asosiy Activity faqat boshqaruv paneli: o‘yin, quiz, Word Battle va Advanced Practice interfeyslari faqat `PracticeOverlayActivity` ichida ko‘rsatiladi.
- Android WebView’da `Notification` API mavjud bo‘lmasligi mumkin. Shu sabab Android ilovasida bildirishnoma ruxsati endi native `POST_NOTIFICATIONS` orqali so‘raladi; brauzerning “qo‘llab-quvvatlamaydi” xabari Android ilovasida chiqmasligi kerak.
- Native Android eslatmasining kengaytirilgan matnida guruhdagi inglizcha so‘zlar va o‘zbekcha tarjimalar juftlik ko‘rinishida yuboriladi.
- Yangi o‘zgarishlar faqat yangidan yig‘ilgan APK o‘rnatilgandan keyin ishlaydi.


## Guruhlar uchun interval boshqaruvi

- Oddiy so‘z importi yakunlanganda yangi so‘zlar guruh hajmiga qarab guruhlarga ajratiladi.
- Importga tegishli har bir guruh darhol faol SRS holatiga o‘tadi; hisob import tugagan vaqtdan boshlanadi.
- Standart jadval: 1 soat → 3 soat → 6 soat → 1 kun → 3 kun → 7 kun → 1 oy.
- Birinchi eslatma import tugaganidan 1 soat keyin yuboriladi (standart sozlama). Keyingi intervallar har bir guruhdagi muvaffaqiyatli mashq tugagan vaqtdan hisoblanadi.
- `Sozlamalar → Guruhlar uchun standart interval jadvali` orqali umumiy jadval o‘zgartiriladi. Umumiy jadvalni saqlash individual jadvali belgilanmagan faol guruhlarning keyingi eslatma vaqtini ham qayta hisoblaydi.
- `Guruhlar` bo‘limidagi har bir guruhning `Interval` tugmasi orqali faqat shu guruh uchun alohida jadval o‘rnatiladi yoki umumiy jadvalga qaytariladi.
- Jadval misoli: `1 soat, 3 soat, 6 soat, 1 kun, 3 kun, 7 kun, 30 kun`. Daqiqa, soat, kun, hafta va oy birliklari qo‘llab-quvvatlanadi.


## Inglizcha–o‘zbekcha gap flash-kartasi

- Gap mashqida savol inglizcha yoki o‘zbekcha gap ko‘rinishida chiqadi; foydalanuvchi uning mos tarjimasini tanlaydi.
- Javobdan keyin 3D aylanish animatsiyasi bilan flash-karta ochilib, savoldagi gap va to‘g‘ri tarjima ko‘rsatiladi.
- Gapdagi so‘zlar ikki tilda ketma-ket animatsiya bilan chiqariladi. So‘zlar tartibi tillar orasida farq qilishi mumkinligi sababli bu qator taxminiy moslik sifatida belgilanadi.
- Keyingi gapga foydalanuvchi “Keyingi gap” tugmasi orqali o‘tadi; noto‘g‘ri javobdan keyin ham to‘g‘ri tarjimani o‘rganishga vaqt beriladi.
- Fe’l shakllari mashqi va guruhlarning interval hisoblash tizimi saqlab qolingan.


## Smart Queue Manager — navbat va bildirishnomalar

- Android'ga faqat bitta vazifa emas, barcha kutayotgan vazifalar ustuvorlik tartibida yuboriladi.
- Native navbat bir vaqtda faqat bitta umumiy bildirishnoma chiqaradi; yangi eslatma eski bildirishnomani almashtiradi, alohida-alohida yig'ilib ketmaydi.
- Ustuvorlik: qiyin so'zlar → xato so'zlar → muddati kelgan guruhlar. Bir xil ustuvorlikda avval muddati kelgan vazifa tanlanadi.
- Mashq oynasi ochiq va faol bo'lsa, yangi bildirishnoma chiqarilmaydi; navbat kutadi. Mashq oynasi yopilganda navbat bo'shatilib, keyingi vazifa qayta rejalashtiriladi.
- Bildirishnoma telefon ishlatilayotgan paytda faqat bitta heads-up/notification ko'rinishida chiqadi. Full-screen mashq oynasi faqat ekran o'chiq bo'lganda Android ruxsat bersa chaqiriladi; ekranni ishlatayotgan foydalanuvchining ustiga majburan qayta-qayta otilmaydi.
- Bitta vazifa eslatilganidan keyin global 2 soatlik takroriy eslatma oralig'i qo'llanadi. Foydalanuvchi mashqni ochib tugatgach, global kutish bekor qilinadi va navbatdagi vazifa darhol rejalashtiriladi.
- Ilova qayta ishga tushganda yoki telefon qayta yoqilganda eskirgan faol-mashq qulfi tozalanadi va navbat tiklanadi.
- Android fon rejimi, ishlab chiqaruvchi batareya cheklovlari va full-screen intent siyosati sabab boshqa ilovalar ustida avtomatik ochilish har doim kafolatlanmaydi; notification bosilganda mashq oynasi ochiladi.


## Interval monitoring — real vaqt
- Monitoring oynasi ochiq turganda har 1 soniyada yangilanadi.
- Xato va qiyin so‘zlar, har bir so‘zning keyingi vaqti, xatolar soni va navbatdagi o‘rni ko‘rsatiladi.
- Faol guruhlar interval bosqichi, rejalashtirilgan vaqti va qolgan daqiqalari bilan ko‘rsatiladi.
- Birinchi eslatma algoritmi: muddati o‘tgan qiyin so‘zlar, muddati kelgan qiyin so‘zlar, muddati o‘tgan xato so‘zlar, muddati kelgan xato so‘zlar, so‘ng guruhlar; kelajakdagi vazifalarda eng yaqin vaqt ko‘rsatiladi.
- Bildirishnoma reconciliation har 30 soniyada ishlaydi; ekrandagi monitoring esa har soniyada yangilanadi.


## Smart pending queue — muddati o'tgan mashqlar

- Har bir due task Android navbatida `pendingSince` bilan saqlanadi; navbat yangilanganda ham muddati o'tgan va bajarilmagan vazifa o'zining kutish vaqtini yo'qotmaydi.
- Navbat boshidagi muddati o'tgan vazifa bajarilmaguncha keyingi vazifalar uning ustidan o'tmaydi (head-of-line priority lock).
- Ustuvorlik: muddati o'tgan qiyin so'zlar, muddati o'tgan xato so'zlar, muddati o'tgan guruhlar; keyin muddati endi kelgan vazifalar. Bir xil toifadagi vazifalarda eng eski muddati o'tgan vazifa oldin turadi.
- Bildirishnoma matnida inglizcha — o'zbekcha so'z juftlari va qancha daqiqadan beri navbatda turgani ko'rsatiladi.
- Bitta umumiy Android notification ID ishlatiladi; yangi xabar alohida notification sifatida ko'paymaydi.
- Faol popup paytida alarm to'xtaydi. Mashq yakunlanmasa, saqlangan sessiya va due vazifa navbatda qoladi; popup qayta ochilganda sessiya davom ettiriladi.
- Bajarilmagan navbat boshidagi vazifa 15 daqiqadan keyin qayta eslatiladi; global bildirishnoma oralig'i 2 daqiqa. Bu interval notification spamni cheklaydi, lekin navbat ustuvorligini o'zgartirmaydi.
- Vazifa bajarilib, `nextReviewAt` kelajakka surilganda eski `pendingSince` tozalanadi va keyingi vazifa navbatga chiqadi.

## Smart Reminder Core — tugallanmagan vazifalar

- Android `ReminderScheduler` endi navbatning doimiy yadro holatini `SharedPreferences` ichida saqlaydi: task key, `pendingSince`, `unfinished`, `lastNotifiedAt`, `nextRetryAt` va faol vazifa kaliti.
- Popup ochilganda vazifa yadroda `started` sifatida belgilanadi. Popup mashq yakunlanmasdan yopilsa yoki foydalanuvchi chiqib ketsa, vazifa `unfinished` bo‘lib qoladi va belgilangan qayta-eslatish oralig‘ida yana navbat boshiga qaytadi.
- Mashq muvaffaqiyatli yakunlangandagina native queue task lockni bo‘shatadi; JS SRS jadvali keyingi due vaqtni yangilaydi.
- Sozlamalar → “Tugallanmagan popup va majburiy eslatma” orqali qayta eslatish oralig‘i 1 daqiqadan 24 soatgacha belgilanadi. Takrorlash muddatsiz davom etadi; vazifa bajarilganda to‘xtaydi.
- Bir vaqtning o‘zida bitta popup/aktiv mashq locki ishlaydi. Faol mashq davomida navbat signali keyinga suriladi; boshqa vazifalar faol sessiya ustidan chiqmaydi.
- Native alarm Android qayta yuklangandan keyin tiklanadi. Aniq vaqt uchun Android exact-alarm va notification ruxsatlari, shuningdek ishlab chiqaruvchi batareya cheklovlari ahamiyatli.


## 2.11 — Mustaqil eslatmalar
Guruhlar va xato/qiyin so'zlar alohida interval oladi. Android qatlamidagi yagona navbat faqat eng erta dueAt vaqtini tanlaydi va bitta popupni ko'rsatadi; interval vaqtlarini o'zgartirmaydi. Batafsil: `TUZATISHLAR-2.11-MUSTAQIL-NAVBAT-UZ.md`.


## Versiya 2.12.0
Monitoringda barcha eslatmalar yagona vaqt tartibida ko‘rsatiladi; birinchi vazifa alohida belgilanadi. Fon xizmati scheduler zanjirini davriy tekshiradi va uzilsa qayta tiklaydi. Batafsil: `TUZATISHLAR-2.12-UZ.md`.
\n\n## Versiya 2.14.0\nGuruhlar endi ketma-ket ochiladi: faqat bitta keyingi guruh READY; guruh intervali faqat o‘sha guruh mashqi tugagach boshlanadi. Keyingi guruh oldingisi tugagach ochiladi. Batafsil: `TUZATISHLAR-2.14-UZ.md`.\n\n\n## Versiya 2.14.1\nGuruh mashqi davomida `learning` holati saqlanadi; keyingi guruh tugallangunga qadar qulflanadi. Locked guruhni bevosita ishga tushirish bloklanadi. Integratsion test natijalari `TEST-HISOBOTI-2.14.1-UZ.md` faylida.\n

## Versiya 2.20.1 — qat’iy guruh navbati va snooze

- Guruh navbati maksimal 3 ta haqiqiy due guruhni saqlaydi; kelajakdagi guruhlar navbatga kirmaydi.
- Navbat to‘lganda guruh intervali qolgan vaqtini saqlagan holda muzlaydi; bo‘sh joy ochilganda o‘sha qolgan vaqtdan davom etadi.
- Muddati tugagan guruhlar haqiqiy tugash vaqtiga ko‘ra tanlanadi; muzlatilgan guruhlar `00:00` bo‘lmaguncha navbatga kirmaydi.
- “Keyinroq” bosqichlari: 15, 30, 60, 90, so‘ng har safar 120 daqiqa. Bosqich guruh mashqi tugagach qayta boshlanadi.
- Tinch vaqt standart holatda 23:00–10:00; shu oraliqda pop-up ko‘rsatilmaydi, 10:00 dan keyin qayta rejalashtiriladi.
- Navbat logikasi uchun avtomatik test: `node tests/queue-logic.test.js`.

**Build cheklovi:** ushbu tuzatishlar JavaScript sintaksis va navbatning 7 ta avtomatik testi bilan tekshirildi. Android APK bu muhitda yig‘ilmadi: Android SDK o‘rnatilmagan va Gradle distributivi internetdan yuklanmadi. Kotlin/native Android o‘zgarishlari telefon yoki Android Studio muhitida build qilinib tekshirilishi shart.


## 2.20.2 — Native Queue / SQLite / Popup Flow

- To‘qqizta Kotlin servis chegarasi `app/src/main/java/com/sozlarorbit/app/OrbitServices.kt` ichida.
- SQLite va yagona event store: `OrbitDatabase.kt`.
- Android eslatma va navbat scheduleri: `ReminderReceiver.kt`.
- Overlay fallback: `ReminderNotification.kt`.
- Uyqu vaqti / timezone: `QuietHours.kt`.
- Avtomatik JS testlari: `tests/queue-logic.test.js`, `tests/popup-flow.test.js`, `tests/native-architecture.test.js`.
- Android real qurilma qabul protokoli: `ANDROID-QURILMA-SINOVI-2.20.2-UZ.md`.

Android SDK bo‘lmagan muhitda APK build tasdiqlanmagan; test hisoboti alohida faylda.

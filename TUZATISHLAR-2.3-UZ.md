# So‘zlar Orbit 2.3 — interval va mashq navbati tuzatishlari

## 1. Guruh intervalini raqam bilan sozlash
- Standart guruh interval jadvali endi matn satri emas, alohida raqamli maydonlar orqali sozlanadi.
- Har bir qator uchun musbat butun son va vaqt birligi (daqiqa, soat, kun, hafta, oy) tanlanadi.
- Interval qatorlarini qo‘shish yoki o‘chirish mumkin; kamida bitta qator qolishi shart.
- Saqlashdan oldin qiymatlar va millisekund hisoblari tekshiriladi.

## 2. Guruhlarning ketma-ket ochilishi
- Birinchi tayyor guruh o‘rganish uchun ochiq bo‘ladi.
- Guruh o‘rganilib, 1-intervalga o‘tgach, keyingi guruh hali ochilmaydi.
- Birinchi interval mashqi barcha guruh so‘zlari kamida bir marta to‘g‘ri javob bilan bajarilgandagina yakunlangan hisoblanadi.
- Muvaffaqiyatli yakunda guruh 2-intervalga o‘tadi va navbatdagi bitta guruh ochiladi.
- Mashq bajarilmasa, guruh o‘z interval bosqichida qoladi va shu interval bo‘yicha qayta rejalashtiriladi.
- Boshqa guruhlarning interval indeksi va keyingi vaqti o‘zgartirilmaydi.
- Eski tayyor guruhlar ilova ishga tushganda ham ketma-ketlik qoidasi bo‘yicha moslashtiriladi.
- Bulk import ham faqat navbatda haqli bo‘lgan birinchi guruhni 1-intervalga qo‘yadi; qolganlari navbatda qoladi.

## 3. Mashqlar faqat popup oynada
- Aralash (adaptive) sessiyani asosiy boshqaruv oynasidan bevosita boshlash bloklandi; Android popup oynasi orqali ochiladi.
- Guruh, xato/qiyin so‘zlar va boshqa mavjud mashq yo‘llarining popup guard’lari saqlandi.
- Asosiy ilova boshqaruv paneli bo‘lib qoladi; mashq interfeysi overlay rejimida ko‘rsatiladi.

## 4. Eski sessiyalar
- Ilova yangilanganda davom etayotgan eski review sessiyalaridagi avvalgi to‘g‘ri javoblar javoblar jurnalidan tiklanadi.
- Sessiya identifikatori va mavjud progress saqlanadi.

## 5. Tekshiruv
- JavaScript sintaksisi: Node.js `--check` — o‘tdi.
- SRS mantiqiy test: muvaffaqiyatsiz review intervalni o‘zgartirmaydi; 1-interval muvaffaqiyatli yakunlanganda faqat navbatdagi guruh ochiladi — o‘tdi.
- AndroidManifest XML — o‘tdi.
- APK kompilyatsiyasi: Gradle 8.9 distributivi `services.gradle.org` dan yuklanmadi (DNS/network cheklovi), shu sabab kompilyatsiya tasdiqlanmagan.
- Haqiqiy qurilmada test hali bajarilmagan.

### Review mezoni (aniqlik)
- Guruh intervali faqat sessiyadagi har bir noyob so‘z kamida bir marta to‘g‘ri javob bilan bajarilganda oshadi.
- Umumiy foiz ko‘rsatkichi endi barcha so‘zlar bajarilgan holatni bekor qilmaydi; hal qiluvchi mezon — har bir so‘zning bajarilganligi.
- Eski saqlangan review sessiyalarida avvalgi to‘g‘ri javoblar javoblar jurnalidan tiklanadi.

# So'zlar Orbit 2.20.6 — V1/V2/V3 modulini to'liq olib tashlash

## O'zgarishlar
- V1/V2/V3 fe'l shakllari mexanizmi va uning savol yaratish kodi olib tashlandi.
- V1/V2/V3 import oynasi va bosh sahifadagi mashq tugmasi olib tashlandi.
- V1/V2/V3 statistika va Word Battle integratsiyasi olib tashlandi.
- `so_verbsets` saqlash kaliti va unga tegishli API olib tashlandi.
- Eski versiyadan qolgan `so_verbsets` ma'lumoti ilova ishga tushganda tozalanadi.
- Sentence/Tense (gap va zamon) mashqi alohida saqlandi.
- Android versiyasi `2.20.6`, versionCode `30` qilib yangilandi.

## Tekshiruv
- JavaScript sintaksis tekshiruvi: PASS.
- Mavjud 7 ta test fayli: PASS.
- V1/V2/V3 modulini olib tashlash bo'yicha yangi regression testi: PASS.
- Android APK yig'ish: bajarilmadi. Gradle 8.9 distributivi internetdan yuklanishi kerak edi, lekin `services.gradle.org` tarmoq orqali ochilmadi.

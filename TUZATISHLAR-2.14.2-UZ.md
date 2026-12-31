# So‘zlar Orbit 2.14.2 — interval va pop-up vaqtini qo‘lda sozlash tuzatishi

## Tuzatilgan kamchilik

Avval interval jadvali qo‘lda o‘zgartirilganda faol guruhning keyingi vaqti eski `learnedAt` yoki `lastReviewedAt` sanasidan hisoblanardi. Agar bu sana allaqachon o‘tgan bo‘lsa, yangi interval saqlanganiga qaramay pop-up darhol chiqishi yoki kutilgan vaqtda chiqmasligi mumkin edi.

## Yangi xatti-harakat

- Umumiy interval jadvali saqlanganda, umumiy jadvaldan foydalanayotgan barcha faol guruhlarning joriy bosqichi saqlanadi, lekin keyingi takrorlash vaqti **Saqlash** bosilgan hozirgi vaqtdan qayta hisoblanadi.
- Alohida guruh intervali saqlanganda faqat shu faol guruhning keyingi takrorlash vaqti hozirgi vaqtdan qayta hisoblanadi.
- Guruh yana umumiy jadvalga qaytarilganda ham shu guruhning keyingi vaqti hozirgi vaqtdan qayta belgilanadi.
- `DB.saveGroups()` orqali yangilangan `nextReviewAt` Android eslatmalar navbatiga uzatiladi; Android `AlarmManager` eng yaqin yangi vaqtga budilnikni qayta rejalashtiradi.
- Boshqa guruhlarning mustaqil interval va pop-up vaqtlari o‘zgarmaydi.
- Hali o‘rganilmagan yoki qulflangan guruhga interval saqlash kelajakda qo‘llanadi; uning taymeri o‘rganish tugamaguncha boshlanmaydi.
- Sozlamalar sahifasidagi eski import haqidagi noto‘g‘ri izoh ketma-ket o‘rganish qoidasiga moslab yangilandi.

## Sinovlar

- Inline JavaScript sintaksisi — PASS.
- Android Manifest XML — PASS.
- VersionCode 18 / VersionName 2.14.2 — PASS.
- ZIP yaxlitligi — PASS.

## Muhit cheklovi

Gradle orqali APK yig‘ish va haqiqiy telefonda pop-up signalini tekshirish bu muhitda bajarilmadi. Oldingi sinovdagi kabi Gradle distributivini yuklash uchun tarmoq talab qilinadi. Shu sababli bu arxivni kod tuzatishi deb hisoblang; APK qurildi yoki telefonda sinovdan o‘tdi deb hisoblamang.

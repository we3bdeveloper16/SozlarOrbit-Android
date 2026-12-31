# 2.20.7 — kechikkan Freeze tuzatildi

Xato: navbat to'la paytda alarm kechiksa (Doze, ilova yopiq), ACTIVE guruh 5:00 da muzlamasdan, kamroq qoldiq bilan muzlardi yoki EXPIRED_WAITING bo'lib qolardi.

Tuzatish: qoldiq tekshiruv vaqtidan emas, max(due − 5 daqiqa, navbat to'lgan vaqt) nuqtasidan hisoblanadi (native va JS).

Tekshirilgan: JS testlari (node --test tests/*.test.js). Kotlin kompilyatsiya qilinmagan, qurilmada sinalmagan.

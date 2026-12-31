# So‘zlarOrbit 2.20.3 — test hisoboti

## O‘zgartirilgan oqim
- Xato va Difficult interval sozlamalari UI va scheduler'dan chiqarildi; eski sozlamalar migratsiyada o‘chiriladi.
- Legacy `difficult` status yagona `error` havzasiga ko‘chiriladi.
- Har bir noto‘g‘ri javobli noyob so‘z/gap bitta havzaga qo‘shiladi; bir xil so‘z qayta xato qilinsa dublikat emas, mavjud element yangilanadi.
- 15 ta element bo‘lganda `group-errors` vazifasi markaziy 3 o‘rinli navbatda ustuvor bo‘ladi.
- Xatolar guruhi navbatning bitta joyini egallaydi; oddiy guruhlar keyingi o‘rinlarda qoladi.
- Navbat boshidagi vazifa uchun faqat bitta Overlay ochiladi. `group-errors` uchun Android to‘g‘ridan-to‘g‘ri mashq ekraniga yo‘naltiradi.
- Eski 6 soniyalik “SMART WORD REMINDER → To‘liq mashqni bajarish” bosqichi olib tashlandi.
- Mashq to‘xtatilsa, `group-errors` session/task key saqlanadi; davom ettirishda 15 talik sessiya tiklanadi.
- Mashq to‘liq tugagandagina native task completion yuboriladi.
- Guruhlar monitoringida muzlatilgan guruh due sifatida ko‘rsatilmaydi; interval bosqichi va nomi ko‘rinadi.

## Avtomatik tekshiruv
- `queue-logic.test.js` — 7 ta PASS.
- `popup-flow.test.js` — 17 ta PASS.
- `native-architecture.test.js` — 26 ta PASS/statik kontrakt.
- `unified-error-group.test.js` — 7 ta tekshiruv PASS: 15 chegarasi, takroriy element dublikatsiyasiz, to‘g‘ri javobdan keyin havzadan chiqishi.
- `priority-queue.test.js` — 3 ta tekshiruv PASS: xatolar guruhi oddiy guruhlardan oldin va 3 o‘rinli navbat ichida.
- HTML ichidagi JavaScript `node --check` — PASS.
- AndroidManifest XML va web manifest JSON — PASS. Jami: 60 ta test/assertion PASS.

## Cheklov
`bash gradlew :app:compileDebugKotlin --offline` ishga tushirildi, ammo Gradle 8.9 distributivi mavjud emasligi sabab wrapper `services.gradle.org` ga ulanishga urindi va DNS/network xatosi bilan to‘xtadi. Shu sabab Kotlin compile, APK build va real Android qurilma (overlay, boot, Doze, exact alarm, full-screen intent) sinovlari TASDIQLANMAGAN.

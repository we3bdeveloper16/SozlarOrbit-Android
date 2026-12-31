# So‘zlarOrbit 2.20.2 — test hisoboti

## Avtomatik tekshiruvlar
| Tekshiruv | Natija |
|---|---|
| Navbat/interval invariantlari | 7/7 PASS |
| Pop-up va mashq oqimi | 12/12 PASS |
| Native arxitektura statik kontraktlari | 20/20 PASS |
| JavaScript sintaksisi (`node --check`) | PASS |
| AndroidManifest XML parse | PASS |
| Web manifest JSON parse | PASS |

Jami: 39 ta test/assertion PASS va 2 ta format/sintaksis parse PASS. Bu Kotlin build yoki real qurilma integratsiya testi o‘rnini bosmaydi.

## Tekshirilgan pop-up qoidalari
- Faqat native Queue Manager tasdiqlagan navbat boshidagi guruh ochiladi.
- Ikkinchi/uchinchi guruh navbat boshidagi guruh snooze qilinganda uning o‘rniga chiqmaydi.
- Mashq yakunlanmagan bo‘lsa, task tugallangan deb belgilanmaydi.
- Qisqa eslatma ko‘rishning o‘zi `PRACTICE_COMPLETED` bermaydi.
- To‘liq mashq tugagach overlay yopiladi; keyingi guruhni faqat native Queue Manager tanlaydi.
- Keyinga qoldirish SQLite'dagi 15/30/60/90/120 bosqichini ishlatadi.

## Build va qurilma holati
`./gradlew assembleDebug` urinib ko‘rildi, lekin wrapper Gradle 8.9 ni `services.gradle.org` dan yuklay olmadi (`UnknownHostException`). Android SDK ham mavjud emas. Shuning uchun:
- Kotlin compilation: NOT RUN
- APK build: NOT RUN
- Redmi/Xiaomi real-device overlay test: NOT RUN
- Boot/Doze/exact alarm/full-screen intent test: NOT RUN
- Qurilma soati/timezone amaliy testi: NOT RUN

Qurilma sinovlari uchun to‘liq qadamlar: `ANDROID-QURILMA-SINOVI-2.20.2-UZ.md`.

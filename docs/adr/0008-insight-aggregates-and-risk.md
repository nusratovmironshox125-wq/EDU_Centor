# ADR 0008: Agregatlar, xavf radari va jonli yangilanish

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

insight-service boshqa servislar voqealaridan dashboard va xavf radarini quradi (FR-19..21, FR-23, BR-07, BR-10). DoD: bir voqea ikki marta kelsa agregat buzilmasligi kerak. TZ ba'zi tafsilotlarni ochiq qoldiradi.

## Qaror

- **Faktlar va agregatlar.** Har voqea avval fakt jadvaliga yoziladi (`attendance_records`, `grade_records`, `assignment_refs`, `submission_records`, `video_completions`, `payment_status_view`), keyin o'quvchi va guruh bo'yicha agregat shu faktlardan qayta hisoblanadi (`attendance_stats`, `grade_stats`, `video_engagement`). Shuning uchun takroriy voqea (`processed_events` orqali o'tkazib yuboriladi) ham, boshqa `eventId` bilan qayta yuborilgan fakt ham hisobni ikki marta oshirmaydi. Davomat va to'lov holati voqea vaqti (`occurredAt`) bo'yicha: kechikib kelgan eski voqea yangisini bosib ketmaydi.
- **Yangi voqea `submission.created`.** "Topshirilmagan vazifa" qoidasi uchun learning-service endi har topshiriqda `submission.created` yuboradi (`edu.learning`). Test (`QUIZ`) vazifalari bu qoidada hisobga olinmaydi; baho qo'yilgan vazifa topshirilgan deb hisoblanadi. O'quvchi guruhga qo'shilishidan oldin muddati o'tgan vazifalar sanalmaydi.
- **Baho tendensiyasi.** "So'nggi 3 baho oldingi 3 tadan 10% / 20% past" foiz punktlarida o'qiladi (baholar 0–100% shkalada): so'nggi 3 tasining o'rtachasi oldingi 3 tasinikidan kamida 10 / 20 punkt past bo'lsa. 6 tadan kam baho bo'lsa qoida jim.
- **Video faolligi.** Guruhda hech kim video ko'rmagan bo'lsa (videolari yo'q bo'lishi mumkin), qoida jim. Aks holda 14 kun yoki undan ko'p ko'rmagan o'quvchiga ball qo'shiladi.
- **Qarz.** Shu guruhdagi `OVERDUE` hisoblarning eng katta kechikish kunlari olinadi.
- **Hafta va daraja o'zgarishi.** Hafta — dushanba sanasi (`Asia/Tashkent`). Bir hafta ichida qayta hisoblash o'sha hafta yozuvini yangilaydi. `risk.level-changed` faqat daraja oldingi hisobdagidan farq qilsa yuboriladi (birinchi hisobda oldingi daraja `GREEN` deb olinadi). Shunday qilib `RED` haqida xabar bir marta ketadi. Haftalik `weekly-report.ready` faqat dushanba 06:00 dagi rejali hisobda yuboriladi; admin `POST /risk/recalculate` bilan hisobni qo'lda ishga tushirishi mumkin (hisobot yuborilmaydi).
- **Kesh.** Dashboardlar Redis'da (`insight:dashboard-*`, standart 5 daqiqa) saqlanadi. Har qanday agregat o'zgarganda tranzaksiya tugagach barcha dashboard keshlari tozalanadi, shuning uchun eskirgan ma'lumot ko'rinmaydi.
- **WebSocket.** STOMP `/ws` da. Brauzer WebSocket ochishda sarlavha yubora olmaydi, shuning uchun gateway `/ws` ni tokensiz o'tkazadi va token STOMP `CONNECT` kadridagi `Authorization` sarlavhasidan tekshiriladi. Mijoz faqat `/user/queue/**` ga obuna bo'la oladi. O'zgarish bo'lganda adminlar, guruh ustozi, o'quvchi va uning ota-onalari `/user/queue/updates` ga `{kind, studentId, groupId, at}` oladi va kerakli ma'lumotni qayta so'raydi.
- **BR-15.** Ustozga to'lov holati belgisi ko'rsatiladi, summa (`debt`) esa `null`.

## Oqibatlar

- Dashboard so'rovi tayyor agregatlardan va keshdan o'qiladi (NFR-12).
- Yangi xavf signali — yangi `RiskRule` klassi va `RiskConfig` dagi bitta bean; `RiskScoreCalculator` o'zgarmaydi (OCP).

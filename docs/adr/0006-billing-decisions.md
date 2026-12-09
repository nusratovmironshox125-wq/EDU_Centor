# ADR 0006: To'lovlar bo'yicha qarorlar

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

TZ (FR-17, BR-02..06) tarif, chegirma va muzlatishni talab qiladi, lekin ba'zi tafsilotlarni ochiq qoldiradi.

## Qaror

- **Ro'yxatga olish nusxasi.** TZ dagi `enrollment_refs` jadvali o'rniga umumiy guruh replikasi (`group_refs`, `group_students`, ADR 0005) ishlatiladi: unda `enrollment_id`, `student_id`, holat, `joined_at` va oylik narx bor.
- **Tarif.** Narx avval akademik kursdan olinadi. Admin `POST /tariffs` bilan guruh uchun boshqa narxni `validFrom` (YYYY-MM) davridan boshlab qo'yishi mumkin. Hisob yaratilganda shu davr uchun eng oxirgi tarif, bo'lmasa kurs narxi olinadi.
- **Chegirma.** Bir vaqtda bir nechta chegirma amal qilsa, eng kattasi olinadi (qo'shilmaydi). Chegirma faqat yangi hisoblarga ta'sir qiladi.
- **Oy o'rtasida qo'shilish.** Summa qolgan kunlarga proporsional (qo'shilgan kun ham hisobga kiradi). Agar o'quvchi to'lov kunidan (10-sana) keyin qo'shilsa, muddat qo'shilgan kundan boshlab shuncha kun (10 kun) qilib beriladi, shunda u darhol qarzdor bo'lib qolmaydi.
- **Muzlatish.** O'quvchi `FROZEN` bo'lganda joriy oy hisobi hali to'lanmagan bo'lsa, u `FROZEN` qilinadi (qarz 0). Muzlatilgan o'quvchiga keyingi oylar uchun hisob yaratilmaydi. Qayta faollashtirilganda joriy oy uchun hisob shu kundan boshlab proporsional yaratiladi (agar u oy uchun hisob bo'lmasa).
- **Ortiqcha to'lov.** Ochiq hisoblardan ortgan pul to'lovning `unallocated` qismida qoladi va yangi hisob yaratilganda FIFO bo'yicha unga yoziladi.
- **Idempotentlik.** `Idempotency-Key` bilan birga so'rov tanasining SHA-256 xeshi saqlanadi. O'sha kalit boshqa so'rov bilan kelsa `409`. Takroriy so'rov `200` va `Idempotent-Replayed: true` sarlavhasi bilan avvalgi to'lovni qaytaradi.
- **Vaqt zonasi.** Davrlar, muddatlar va scheduler'lar `educentor.billing.zone` (standart `Asia/Tashkent`) bo'yicha.

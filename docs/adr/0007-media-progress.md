# ADR 0007: Video progressi va media fayllari

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

BR-11 pleyer har 10 soniyada pozitsiya yuborishini, ma'lumot Redis'da yig'ilib har daqiqada bazaga yozilishini va ≥90% ko'rilgan video `completed` bo'lishini talab qiladi. TZ "ko'rilgan foiz" qanday hisoblanishini, `video.watched` qachon yuborilishini va daqiqa statistikasida takroriy ko'rish qanday sanalishini aniq aytmaydi.

## Qaror

- **Redis buferi.** `PUT /videos/{id}/progress` faqat Redis'ga yozadi (Lua skript, atomar): `media:progress:{video}:{student}` hash'i (oxirgi pozitsiya, eng uzoq pozitsiya, uzunlik, vaqt; 7 kun saqlanadi), shu daqiqalar to'plami va "flush kutayotganlar" to'plami. Har daqiqada `ProgressFlushScheduler` to'plamdan yozuvlarni `SPOP` bilan oladi, shuning uchun bir nechta nusxa bir yozuvni ikki marta yozmaydi. Xato bo'lsa yozuv va daqiqalar to'plamga qaytariladi.
- **Ko'rilgan foiz** = eng uzoq yetilgan pozitsiya / video uzunligi (eng oddiy yo'l). Pozitsiya uzunlikdan oshmaydi. Uzunlik videoda saqlangan bo'lsa o'sha, bo'lmasa pleyer yuborgan qiymat olinadi. 90% (`educentor.media.completion-percent`) birinchi marta yetilganda `completed = true` va bitta `video.completed` yuboriladi.
- **Davom ettirish.** `GET /videos/{id}/stream-url` o'quvchiga oxirgi pozitsiyani qaytaradi: avval Redis'dan (eng yangi), bo'lmasa bazadagi `video_progress` dan.
- **`video.watched`** o'quvchi va video bo'yicha kuniga ko'pi bilan bitta: flush paytida `video_progress.last_event_date` (markaz zonasi, `Asia/Tashkent`) bilan solishtiriladi. Voqealar outbox orqali, progress bilan bitta tranzaksiyada.
- **Daqiqa statistikasi.** `video_watch_buckets.viewers` — shu daqiqani ko'rgan turli o'quvchilar soni. Qayta ko'rish ikki marta sanalmasligi uchun TZ'dagi jadvallarga qo'shimcha `video_minute_views (video_id, student_id, minute_index)` jadvali qo'shildi.
- **Imzolangan havola.** 10 daqiqa (`educentor.media.stream-url-ttl`). Docker ichida servislar MinIO'ga `minio:9000` orqali ulanadi, brauzer esa bu nomni bilmaydi, shuning uchun havola `MINIO_PUBLIC_ENDPOINT` (standart `http://localhost:9000`) bilan imzolanadi. Region oldindan berilgani uchun imzolash MinIO'ga so'rov yubormaydi.
- **Fayllar.** Material 50 MB, video 500 MB, MIME ro'yxati `application.yml` da (NFR-09). Fayl DB yozuvi saqlanmasa o'chiriladi, yozuv o'chirilganda fayl tranzaksiya tugagandan keyin o'chiriladi. Tashqi video faqat `https` YouTube yoki Vimeo havolasi.

## Oqibatlar

- Bazadagi progress va analitika ko'pi bilan 1 daqiqa orqada.
- O'quvchi videoni oxiriga sakratsa ham 90% hisoblanadi. Kerak bo'lsa keyinroq ko'rilgan daqiqalar ulushiga o'tish mumkin (`video_minute_views` bunga tayyor).

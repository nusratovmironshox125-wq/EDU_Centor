# ADR 0012: Kafka o'rniga PostgreSQL outbox + OpenFeign orqali yetkazish

- Holat: qabul qilingan
- Sana: 2026-12-09
- O'rnini egallaydi: ADR 0002 dagi Kafka qismi (outbox va idempotent consumer o'z kuchida)

## Kontekst

Loyiha egasining kompyuterida Docker yo'q, Kafka'ni esa Docker'siz ishga tushirish noqulay. Servislar IntelliJ'dan ishga tushganda voqealar `outbox_events` da qolib ketar edi: replikalar to'lmas, dashboard va bildirishnomalar ishlamas edi. Platforma kichik (7 servis, bitta instansiyadan), Kafka'ning partitsiya va consumer group imkoniyatlari bu yerda kerak emas. Kafka bilan ishlaydigan versiya `v1.0.0` tegi va `kafka-version` branchida saqlanadi.

## Qaror

- **Outbox qoladi.** `EventPublisher.publish` voqeani biznes yozuvi bilan bitta tranzaksiyada `outbox_events` ga yozadi va voqea topic'ini oladigan har servis uchun `outbox_deliveries` qatorini qo'shadi (`event_id`, `target_service`, `status` PENDING/SENT/FAILED, `attempts`, `next_attempt_at`, `last_error`). Kim nimani olishi `EventRoutes` da (`docs/events.md` dagi jadval bilan bir xil).
- **Yetkazish.** `OutboxRelay` (`@Scheduled`, 1 s) PENDING qatorlarni `FOR UPDATE SKIP LOCKED` bilan oladi (har qabul qiluvchidan eng eskisi 100 tagacha) va OpenFeign (`EventDeliveryClient`) orqali qabul qiluvchining `POST /internal/events` endpointiga yuboradi. Sarlavhalar: `X-Event-Topic`, `X-Internal-Token`, `traceparent`.
- **Tartib.** Bitta qabul qiluvchi voqealarni yozilgan tartibda oladi: biror voqea yetmasa, shu qabul qiluvchining keyingi voqealari kutadi, boshqa servislar to'xtamaydi.
- **Qayta urinish.** Backoff `1s, 5s, 30s, 2m, 5m`, so'ng har 5 daqiqada (`educentor.outbox.retry-backoff`).
  - Qabul qiluvchi o'chiq yoki javob bermayapti (ulanish xatosi, 404, 502-504): cheksiz qayta urinadi, voqea yo'qolmaydi.
  - Qabul qiluvchi 500 qaytardi (handler xatosi): `max-attempts` (8) martadan keyin FAILED.
  - 400 yoki 422 (voqeani hech qachon qayta ishlab bo'lmaydi): darhol FAILED, keyingi voqealar davom etadi. FAILED qatorlar DLT o'rnini bosadi: jadvalda qoladi, `status='PENDING'` qilib qayta yuborish mumkin.
- **Qabul qilish.** `common-lib` dagi `InternalEventsController` tokenni tekshiradi va voqeani topic'ga obuna `EventSubscriber` larga `IdempotentConsumer` orqali beradi (`processed_events` bilan bitta tranzaksiyada). Takroriy voqea 204 bilan tasdiqlanadi, qayta ishlanmaydi.
- **Xavfsizlik.** `/internal/events` gateway orqali ochilmaydi (gateway faqat `/api/v1/**` ni yo'naltiradi, Docker'da faqat gateway porti ochiq). Token `JWT_SECRET` dan HMAC-SHA256 bilan hosil qilinadi, shuning uchun `.env` ga yangi qiymat kerak emas va sirning o'zi tarmoqda yurmaydi. Kerak bo'lsa `educentor.events.token` bilan alohida token beriladi.
- **Manzillar.** Lokal: `http://localhost:{port}`; Docker: `http://{service}:{port}` (`educentor.events.url-template`). Alohida manzil: `educentor.events.services.<servis>`.
- **Migratsiya.** Yangi `V*__replace_kafka_with_outbox_deliveries.sql` jadvalni yaratadi, Kafka'ga yetib bormagan eski voqealar uchun deliveries qo'shadi (ular endi yetkaziladi) va `outbox_events.published_at` ustunini olib tashlaydi.
- Kafka, Kafka UI, `spring-kafka` va Testcontainers Kafka olib tashlandi.

## Oqibatlar

- Docker'siz ishlaydi: faqat PostgreSQL kerak (Redis va MinIO kerak bo'lgan servislar uchun alohida).
- Yuboruvchi qabul qiluvchilarni biladi (`EventRoutes`): yangi qabul qiluvchi qo'shilganda shu jadval va `docs/events.md` o'zgaradi.
- Har servisdan bitta instansiya ishlaydi deb hisoblanadi; bir nechta relay instansiyasi bitta qabul qiluvchi tartibini buzishi mumkin.
- `outbox_deliveries` va `outbox_events` jadvallari o'sadi; eski SENT qatorlarni tozalash keyinroq ko'rib chiqiladi.
- TZ NFR-08 yangilandi (TZ 1.2).

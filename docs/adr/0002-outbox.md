# ADR 0002: Transactional outbox va idempotent consumer

- Holat: qabul qilingan; Kafka qismi [ADR 0012](0012-outbox-delivery-over-openfeign.md) bilan almashtirilgan (outbox va idempotent consumer o'z kuchida)
- Sana: 2026-12-09

## Kontekst

Biznes o'zgarishi bazaga yozilib, voqea Kafka'ga yetmasa (yoki aksincha), servislarning lokal nusxalari buziladi. Kafka bir voqeani bir necha marta yetkazishi mumkin (at-least-once).

## Qaror

- `EventPublisher.publish` voqeani `outbox_events` jadvaliga chaqiruvchi tranzaksiyasi ichida yozadi (`Propagation.MANDATORY`: tranzaksiyasiz chaqirilsa xato).
- `OutboxRelay` (`@Scheduled`, 1 s) yuborilmagan yozuvlarni `FOR UPDATE SKIP LOCKED` bilan oladi, Kafka'ga yuboradi va `published_at` ni belgilaydi. Yuborish muvaffaqiyatsiz bo'lsa, partiya to'xtaydi va keyingi safar qayta uriniladi.
- Kafka kaliti `studentId` yoki `aggregateId`, shunda bitta kalit voqealari tartibi saqlanadi.
- Qabul qiluvchi `IdempotentConsumer.process` orqali ishlaydi: `processed_events(event_id PK)` yozuvi handler bilan bitta tranzaksiyada.
- Listener xatosida 3 marta exponential backoff bilan qayta urinish, so'ng `<topic>.DLT`.
- Voqea konverti: `eventId`, `eventType`, `version`, `occurredAt`, `producer`, `aggregateId`, `payload`.

## Oqibatlar

- Voqea yo'qolmaydi, lekin bir necha marta kelishi mumkin; consumer'lar albatta `IdempotentConsumer` dan foydalanadi.
- Voqea biznes yozuvidan taxminan 1 soniya kechikib yetadi.
- `outbox_events` jadvali o'sadi; eski yuborilgan yozuvlarni tozalash 8-bosqichda ko'rib chiqiladi.

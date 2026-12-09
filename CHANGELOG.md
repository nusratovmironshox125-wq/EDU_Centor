# O'zgarishlar tarixi

Format [Keep a Changelog](https://keepachangelog.com/) asosida, versiyalash [SemVer](https://semver.org/) bo'yicha.

## [Unreleased]

### Added
- Frontend: admin uchun "Foydalanuvchilar" sahifasi (`/users`): qidiruv, rol va holat bo'yicha filtr, foydalanuvchi yaratish va tahrirlash (Admin, Ustoz, O'quvchi, Ota-ona), bloklash/faollashtirish, ota-onaga farzand biriktirish va ajratish. Telefonda ro'yxat kartochka ko'rinishida.

### Fixed
- Frontend: telefonda keng jadvallar sahifani kengaytirmaydi, karta ichida suriladi.

### Changed
- Kafka o'rniga PostgreSQL outbox + OpenFeign ([ADR 0012](docs/adr/0012-outbox-delivery-over-openfeign.md)): voqea va har qabul qiluvchi uchun `outbox_deliveries` qatori bitta tranzaksiyada yoziladi, `OutboxRelay` ularni OpenFeign bilan `POST /internal/events` ga yuboradi. Qabul qiluvchi tartibi saqlanadi, qayta urinish backoff bilan (1 s, 5 s, 30 s, 2 daqiqa, 5 daqiqa), qabul qiluvchi o'chiq bo'lsa voqea kutadi.
- Listener'lar `EventSubscriber` ga aylandi; `/internal/events` `JWT_SECRET` dan hosil qilingan ichki token bilan himoyalangan (`.env` ga yangi qiymat kerak emas).
- TZ 1.2: NFR-08 va tegishli bo'limlar yangilandi.

### Removed
- Kafka, Kafka UI (`docker-compose.yml`), `spring-kafka`, Testcontainers Kafka, `<topic>.DLT` (o'rniga `outbox_deliveries.status = FAILED`), `outbox_events.published_at`.

### Migration
- Har servisda yangi Flyway migratsiyasi `outbox_deliveries` jadvalini yaratadi va Kafka'ga yetib bormagan eski voqealarni navbatga qo'yadi: servislar yoqilgach ular yetkaziladi.
- Kafka bilan ishlaydigan versiya `v1.0.0` tegi va `kafka-version` branchida.

## [1.0.0] - 2026-12-09

### Added
- `frontend/`: React 19 + Vite + TypeScript veb-ilova, o'zbek tilida, telefonda ham qulay (moslashuvchan menyu).
  - Admin: bosh sahifa statistikasi, yo'nalish va kurslar, guruhlar (o'quvchi qo'shish), to'lov qabul qilish (Idempotency-Key bilan) va PDF kvitansiya, qarzdorlar (filtrlar, Excel eksport), xavf radari (qayta hisoblash), oylik hisob-kitobni qo'lda ishga tushirish.
  - Ustoz: guruhlar, davomat jadvali, vazifa yaratish, javoblarni ko'rish va baholash, test tuzish, baholar jurnali va imtihon bahosi, video yuklash yoki havola qo'shish, video statistikasi (har daqiqada tomoshabinlar).
  - O'quvchi: vazifaga javob yuborish (fayl, matn, havola) va versiyalar, onlayn test (taymer, avtomatik saqlash, vaqt tugasa avtomatik topshirish), video (YouTube, Vimeo yoki fayl) to'xtagan joydan davom etadi, baholar, to'lov kalendari va kvitansiyalar.
  - Ota-ona: farzand(lar) bo'yicha bosh sahifa, baholar, to'lovlar, Telegram'ni ulash kodi.
  - Xabarlar sahifasi va o'qilmaganlar soni; WebSocket (STOMP) orqali jonli yangilanish.
  - Tiplangan API mijozlar gateway'ning OpenAPI hujjatlaridan yaratiladi (`npm run api:generate`).
  - Vitest testlari (formatlash, token yangilash, kirish, test tuzish).
- `frontend/Dockerfile` (Node build + nginx) va compose'da `frontend` servisi (http://localhost:3000); nginx `/api` va `/ws` ni gateway'ga uzatadi.
- `learning-service`: `GET /api/v1/assignments/{assignmentId}/quiz` (o'quvchi vazifadan testni topadi) va `GET /api/v1/assignments/{assignmentId}/submissions/mine` (o'quvchining o'z javoblari).
- CI: `frontend` job (build va testlar).
- ADR 0011.

### Changed
- Swagger: sahifalash parametrlari `page`, `size`, `sort` bo'lib ko'rinadi; javoblar `application/json`.
- Mavjud bo'lmagan maydon bo'yicha saralash (`?sort=...`) endi `500` emas, `400` qaytaradi.
- Backend Dockerfile'lari Maven image'idan yig'iladi (Maven Wrapper yuklab olinmaydi).

## [0.8.0] - 2026-12-09

### Added
- OpenTelemetry tracing (Micrometer) va Zipkin eksporti barcha servislar va gateway'da. Trace outbox orqali Kafka consumer'larigacha davom etadi (`outbox_events.trace_parent`, `traceparent` sarlavhasi).
- `api-gateway`: har servis uchun Resilience4j circuit breaker va vaqt chegarasi, `503` fallback javobi.
- `notification-service`: Telegram Bot API uchun retry va circuit breaker, vaqt chegaralari; xato matnida token bo'lmaydi.
- `billing-service`: `POST /api/v1/billing/charges?period=` va `POST /api/v1/billing/statuses/recalculate` (ADMIN).
- `dev-seeder` moduli: 3 yo'nalish, 27 o'quvchi, ota-onalar, darslar, davomat, vazifalar, baholar, test, video, to'lovlar va qarzdorlar; compose'da `--profile seed`.
- To'liq `docker-compose.yml`: 8 ta servis va seeder, faqat gateway porti ochiq, healthcheck'lar; `.dockerignore`.
- JaCoCo: service va domain qatlamlari uchun 70% qamrov tekshiruvi.
- Testlar: Kafka bilan DLT testi, gateway fallback, Telegram retry, outbox `traceparent`.
- ADR 0010.

### Changed
- Dockerfile'lar umumiy build bosqichi bilan (BuildKit bir marta yig'adi).
- CI: Maven kesh `restore-keys` bilan, Maven Central uchun qayta urinish, Docker image'larni yig'ish.
- Dashboardlardagi xavf ro'yxatida o'quvchi va guruh nomlari.

## [0.7.0] - 2026-12-09

### Added
- `notification-service`: ilova ichidagi xabarlar (ro'yxat, o'qilmaganlar soni, o'qildi belgisi), Telegram bot bilan bog'lash (bir martalik kod, webhook secret token bilan), email (MailHog dev'da).
- 6 ta `EventReaction`: darsga kelmaslik, yangi vazifa, qarz eslatmasi, to'lov tasdig'i, xavf radari qizil, haftalik hisobot. Matnlar o'zbek tilida.
- `NotificationSender` (ilova, Telegram, email) va `SenderRegistry`; foydalanuvchiga yetib bo'lmaydigan kanal tashlab ketiladi; yuborish `@Async`, natija `SENT`/`SKIPPED`/`FAILED`.
- Telegram token yoki pochta serveri bo'lmasa xabar logga yoziladi, servis to'xtamaydi.
- `api-gateway`: notification-service marshrutlari, `/api/v1/telegram/webhook` tokensiz, Swagger hujjati.
- `.env.example`: `TELEGRAM_BOT_USERNAME`.
- ADR 0009.

## [0.6.0] - 2026-12-09

### Added
- `insight-service`: davomat, baho, vazifa, to'lov va video voqealari consumer'lari; agregat jadvallar (`attendance_stats`, `grade_stats`, `payment_status_view`, `video_engagement`, `risk_scores`); 4 ta dashboard (admin, ustoz, o'quvchi, ota-ona); guruh va o'quvchi statistikasi; davomat hisoboti.
- Xavf radari: 6 ta `RiskRule` (ketma-ket qoldirish, 30 kunlik davomat, baho tendensiyasi, qarz, video faolligi, topshirilmagan vazifalar), `RiskScoreCalculator`, dushanba 06:00 scheduler, `risk.level-changed` va `weekly-report.ready` voqealari.
- Jonli yangilanish: STOMP over WebSocket (`/ws`, `/user/queue/updates`), JWT `CONNECT` kadrida.
- Dashboardlar uchun Redis kesh, o'zgarishda tozalanadi.
- `learning-service`: `submission.created` voqeasi.
- `common-lib`: `UserDirectory.activeIdsWithRole`.
- `api-gateway`: insight-service marshrutlari, `/ws` va Swagger hujjati.
- ADR 0008.

## [0.5.0] - 2026-12-09

### Added
- `media-service`: dars materiallari (yuklash, ro'yxat, yuklab olish, o'chirish), video (fayl yoki YouTube/Vimeo havolasi), 10 daqiqalik imzolangan havola, davom ettirish pozitsiyasi, Redis'da progress buferi va daqiqalik flush, `video_watch_buckets` (daqiqa bo'yicha ko'ruvchilar), video analitikasi.
- Domen klasslari: `UploadPolicy` (hajm va MIME), `ExternalVideoLink`, `WatchProgress` (90% chegarasi), Spring'siz, unit testlar bilan.
- `video.watched` (kuniga ko'pi bilan 1 ta) va `video.completed` voqealari outbox orqali.
- `common-lib`: MinIO imzolangan havolalari uchun ixtiyoriy `public-endpoint` va `region`.
- `api-gateway`: media-service marshrutlari (academic'dan oldin) va Swagger hujjati.
- `.env.example`: `MINIO_PUBLIC_ENDPOINT`.
- ADR 0007.

## [0.4.0] - 2026-12-09

### Added
- `billing-service`: tariflar, chegirmalar, oylik hisoblar (`MonthlyChargeScheduler`, har oyning 1-kuni 00:05), proporsional summa, muzlatish, idempotent to'lov (`Idempotency-Key`), FIFO taqsimot, ortiqcha to'lovni keyingi oylarga o'tkazish, kunlik holat yangilanishi (00:30), qarzdorlar ro'yxati, Excel eksport (Apache POI), PDF kvitansiya (OpenPDF), o'quvchi to'lov kalendari va qarzi.
- Domen klasslari: `ChargeCalculator`, `PaymentAllocator`, `PaymentStatusResolver` (Spring'siz, unit testlar bilan).
- `payment.received` va `payment-status.changed` voqealari outbox orqali.
- `common-lib`: `EnrollmentReplicaChanged` ilova voqeasi (replika o'zgarganda servis o'z ishini bir tranzaksiyada qiladi).
- `api-gateway`: billing-service marshrutlari va Swagger hujjati.
- ADR 0006.

## [0.3.0] - 2026-12-09

### Added
- `learning-service`: vazifalar (`FILE`, `TEXT`, `LINK`, `QUIZ`; muddat, maksimal ball, komponent), topshirish (MinIO, versiyalar, "kech" belgisi, hajm va MIME tekshiruvi), ustoz baholashi, imtihon bahosi, baho tarixi, guruh jurnali (gradebook) va o'quvchi baholari yakuniy baho bilan.
- Testlar: savol va variantlar, server taymeri, javoblarni avtomatik saqlash, vaqt tugaganda avtomatik topshirish (scheduler, `SKIP LOCKED`), idempotent topshirish, urinishlar chegarasi. O'quvchiga to'g'ri javoblar yuborilmaydi.
- Baholash strategiyalari: `GradingScheme` (`Points100Scheme`, `FiveScaleScheme`, `CefrScheme`, `PassFailScheme`), `GradingSchemeRegistry`, `FinalGradeCalculator` (BR-08, BR-09).
- `assignment.created` va `grade.assigned` voqealari outbox orqali.
- `common-lib`: guruh replikasi (`group_refs`, `group_students`, `edu.group` / `edu.enrollment` tinglovchisi, `educentor.replica.groups=true`), `GroupAccessGuard`, testlar uchun `InMemoryFileStorage`.
- `api-gateway`: learning-service marshrutlari (academic'dan oldin) va Swagger hujjati.
- ADR 0005: umumiy replikalar va test bahosi.

## [0.2.0] - 2026-12-09

### Added
- `academic-service`: fanlar, baholash sxemalari (100 ball, 5 ballik, CEFR, o'tdi/o'tmadi; chegaralar sozlanadi), kurslar (komponent vaznlari yig'indisi 100, oylik narx), guruhlar (sig'im, holat, haftalik jadval), o'quvchini guruhga yozish / muzlatish / chiqarish, darslar, butun guruh uchun bitta so'rovda davomat, o'quvchi davomat foizi.
- Guruh sig'imi atomar `UPDATE` bilan himoyalangan (BR-01); 50 ta parallel so'rov testi.
- Egalik qoidalari: o'qituvchi faqat o'z guruhlari bilan ishlaydi, o'quvchi va ota-ona faqat o'z ma'lumotini ko'radi.
- `group.*`, `enrollment.*`, `attendance.marked` voqealari outbox orqali.
- `common-lib`: foydalanuvchi replikasi (`user_profiles`, `parent_children`) va `edu.user` tinglovchisi (`educentor.replica.users=true` bilan yoqiladi), `EventEnvelopeReader`; `DataIntegrityViolationException` va optimistik lock xatolari endi `409`.
- `api-gateway`: academic-service marshrutlari va Swagger hujjati.

## [0.1.0] - 2026-12-09

### Added
- `auth-service`: foydalanuvchilar (yaratish, tahrirlash, faolsizlantirish, filtr va pagination bilan qidiruv), login (telefon yoki email), refresh token rotation (qayta ishlatishni aniqlash bilan), logout, ota-onani o'quvchilarga bog'lash (M:N), PARENT tokenida `children` claim, `user.*` va `parent.*` voqealari outbox orqali, `dev`/`docker` profilida birinchi admin (`SEED_ADMIN_PASSWORD`).
- `api-gateway`: auth-service marshrutlari, JWT tekshiruvi (401 JSON), Redis rate limit (login IP bo'yicha 5/daq, qolganlari foydalanuvchi bo'yicha 100/daq), CORS (`FRONTEND_ORIGIN`), `X-Correlation-Id`, umumiy Swagger UI.
- `common-lib`: `UnauthorizedException`, `CurrentUserProvider`, JWT "Authorize" tugmali umumiy OpenAPI sozlamasi.
- Testlar: login/refresh/logout integratsion testlari, refresh rotation va reuse testlari, rol (403) va egalik testlari, gateway testlari (401, 429, CORS).

### Fixed
- Umumiy `SecurityFilterChain` actuator'ning standart zanjiridan oldin ro'yxatdan o'tadi; avval servislar Spring'ning standart xavfsizlik sozlamasi bilan ishlayotgan edi.

## [0.0.0] - 2026-12-09

### Added
- Maven multi-module loyiha: parent POM (Java 21, Spring Boot 3.5.16, Spring Cloud 2025.0.3, Testcontainers, MapStruct, Lombok, JaCoCo) va Maven Wrapper.
- 9 ta modul skeleti: `common-lib`, `api-gateway` va 7 ta servis; har birida `Application` klassi va kontekst testi.
- `common-lib`: `ApiResponse`, `PageResponse`, `ResponseFactory`, xatolik klasslari va `GlobalExceptionHandler`, `BaseEntity` / `AuditableEntity` (JPA Auditing, `Clock` orqali), `CorrelationIdFilter`, `JwtTokenService`, `JwtAuthenticationFilter`, `JwtProperties`, umumiy stateless `SecurityFilterChain`, `EventEnvelope`, `EventPublisher`, `OutboxEvent`, `OutboxEventPublisher`, `OutboxRelay`, `IdempotentConsumer`, DLT'li Kafka xatolik handleri, `FileStorage`, `PresignedUrlProvider`, `MinioFileStorage`.
- Ma'lumotlar bazasi: kompyuterdagi PostgreSQL, bitta `edu_Center` bazasi, har servisning o'z schema'si (ADR 0004). Ulanish ma'lumotlari `.env` dagi `DB_*` o'zgaruvchilaridan.
- Har servis schema'sida `outbox_events` va `processed_events` jadvallari uchun Flyway migratsiyasi.
- `docker-compose.yml`: Redis, Kafka (KRaft), Kafka UI, MinIO, Zipkin, MailHog — healthcheck'lar bilan.
- `.env.example`, GitHub Actions CI (`./mvnw -B verify`), IntelliJ run konfiguratsiyalari, README, arxitektura hujjati, ADR 0001–0004.

### Changed
- TZ 1.1: "har servisga alohida baza" o'rniga "bitta baza, servislar bo'yicha schema"; Docker Compose'dan PostgreSQL konteyneri olib tashlandi.

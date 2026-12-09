# Arxitektura

```
Frontend (React)        Telegram (ota-ona)
        \                    /
         API Gateway :8080  (JWT, rate limit, umumiy Swagger, /ws)
                 |
  auth :8081 · academic :8082 · learning :8083 · media :8084
  billing :8085 · insight :8086 · notification :8087
                 |
       Outbox → OpenFeign (voqealar) · Redis · MinIO · Zipkin
```

## Tamoyillar

- **Bitta baza, servislar bo'yicha schema** ([ADR 0004](adr/0004-single-database-schema-per-service.md)). Kompyuterdagi PostgreSQL, `edu_Center` bazasi, har servisning o'z schema'si (`auth`, `academic`, `learning`, `media`, `billing`, `insight`, `notification`). Servis faqat o'z schema'siga yozadi va boshqa schema'ga murojaat qilmaydi; bog'lanish faqat UUID orqali.
- **Voqealar orqali aloqa.** Boshqa servis ma'lumoti kerak bo'lsa, voqealardan to'ldirilgan lokal nusxa (replica jadvali) o'qiladi. Sinxron chaqiruv faqat zarur joyda (OpenFeign + Resilience4j).
- **Outbox.** Voqea biznes yozuvi bilan bitta tranzaksiyada `outbox_events` jadvaliga yoziladi. Shu tranzaksiyada har qabul qiluvchi servis uchun `outbox_deliveries` qatori yoziladi. `OutboxRelay` har soniyada PENDING qatorlarni `FOR UPDATE SKIP LOCKED` bilan oladi va OpenFeign orqali qabul qiluvchining `POST /internal/events` endpointiga yuboradi ([ADR 0012](adr/0012-outbox-delivery-over-openfeign.md)).
- **Idempotent consumer.** `IdempotentConsumer` voqeani qayta ishlash va `processed_events` yozuvini bitta tranzaksiyada bajaradi; takroriy voqea o'tkazib yuboriladi.
- **Xatoliklar.** Yetkazilmagan voqea backoff bilan qayta yuboriladi (1 s, 5 s, 30 s, 2 daqiqa, 5 daqiqa ...); shu qabul qiluvchining keyingi voqealari tartib saqlanishi uchun kutadi. Qabul qiluvchi o'chiq bo'lsa cheksiz kutadi; voqeani qayta ishlab bo'lmasa (400/422) yoki handler 8 marta xato bersa, qator FAILED bo'ladi.
- **Zero trust.** Gateway JWT'ni tekshiradi, har servis ham `common-lib` dagi `JwtAuthenticationFilter` orqali qayta tekshiradi.

## common-lib

| Paket | Tarkibi |
|---|---|
| `api` | `ApiResponse`, `PageResponse`, `ResponseFactory`, `FieldErrorDetail` |
| `exception` | `BusinessException` (400), `ResourceNotFoundException` (404), `ConflictException` (409), `GlobalExceptionHandler` |
| `web` | `CorrelationIdFilter` (`X-Correlation-Id`, loglarda `correlationId`) |
| `security` | `Role`, `AuthenticatedUser`, `JwtProperties`, `JwtTokenService`, `JwtAuthenticationFilter`, `JsonSecurityErrorHandler` |
| `persistence` | `BaseEntity` (UUID, `created_at`, `updated_at`), `AuditableEntity` (`created_by`, `@Version`) |
| `messaging` | `EventEnvelope`, `OutboundEvent`, `EventPublisher`, `OutboxEventPublisher`, `OutboxRelay`, `IdempotentConsumer`, `Topics` |
| `storage` | `FileStorage`, `PresignedUrlProvider`, `MinioFileStorage` |
| `config` | Spring Boot auto-configuration: servis faqat `common-lib` ni qo'shadi, qolgani avtomatik ulanadi |

`api-gateway` reaktiv (WebFlux) bo'lgani uchun servlet asosidagi `common-lib` ni ishlatmaydi.

## Profillar

| Profil | Qachon | Sozlamalar manbai |
|---|---|---|
| `dev` | IntelliJ'dan; baza kompyuterda, qolgan infratuzilma `docker compose` da | `localhost` portlari, `DB_*` va boshqa maxfiy qiymatlar `.env` dan |
| `docker` | servis konteyner ichida (8-bosqich) | konteyner nomlari, baza `host.docker.internal` orqali, qiymatlar `.env` dan |
| `test` | `mvnw verify` | Testcontainers PostgreSQL (haqiqiy `edu_Center` ga tegmaydi), test JWT secret |

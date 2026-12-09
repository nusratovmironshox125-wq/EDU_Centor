# O'zgarishlar tarixi

Format [Keep a Changelog](https://keepachangelog.com/) asosida, versiyalash [SemVer](https://semver.org/) bo'yicha.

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

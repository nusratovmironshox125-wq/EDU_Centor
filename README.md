# EDU_Centor

O'quv markazini boshqarish platformasi: ingliz tili, matematika, IT va boshqa yo'nalishlar uchun guruhlar, davomat, vazifalar, testlar, baholar, video darslar, to'lovlar va statistika. Tizim o'quvchining kursni tashlab ketish xavfini oldindan ko'rsatadi (xavf radari), ota-onaga xabarlar Telegram orqali boradi.

To'liq texnik topshiriq: [TZ.md](TZ.md).

> **Holat:** 0-bosqich (`v0.0.0`) — poydevor. Biznes funksiyalari 1-bosqichdan boshlab qo'shiladi.

## Arxitektura

Spring Boot mikroservislari. Ma'lumotlar kompyuterdagi PostgreSQL'da: bitta `edu_Center` bazasi, har servisning o'z schema'si ([ADR 0004](docs/adr/0004-single-database-schema-per-service.md)). Servislar Kafka voqealari (outbox + idempotent consumer) orqali bog'lanadi. Batafsil: [docs/architecture.md](docs/architecture.md).

| Modul | Port | Vazifasi |
|---|---|---|
| `common-lib` | — | umumiy kod: `ApiResponse`, xatoliklar, JWT, `BaseEntity`, outbox, `FileStorage` |
| `api-gateway` | 8080 | yagona kirish nuqtasi, JWT, rate limit, umumiy Swagger |
| `auth-service` | 8081 | foydalanuvchilar, tokenlar, ota-ona bog'lanishi |
| `academic-service` | 8082 | yo'nalish, kurs, guruh, enrollment, dars, davomat |
| `learning-service` | 8083 | vazifa, topshirish, test, baho |
| `media-service` | 8084 | material, video, ko'rish progressi |
| `billing-service` | 8085 | tarif, hisob, to'lov, qarz |
| `insight-service` | 8086 | dashboardlar, hisobotlar, xavf radari |
| `notification-service` | 8087 | Telegram, email, ilova ichidagi xabarlar |

## Texnologiyalar

Java 21 · Spring Boot 3.5 · Spring Cloud 2025.0 · Spring Security + JWT · Spring Data JPA · Flyway · PostgreSQL 17 · Kafka 4 (KRaft) · Redis · MinIO · springdoc-openapi · MapStruct · Lombok · JUnit 5 · Testcontainers · JaCoCo · Docker Compose · GitHub Actions

## Talablar

- JDK 21
- PostgreSQL (kompyuterda o'rnatilgan, `localhost:5432`)
- Docker Desktop (Docker Compose v2) — testlar ham Testcontainers orqali Docker'dan foydalanadi
- Git, IntelliJ IDEA
- Maven o'rnatish shart emas: loyihada Maven Wrapper (`mvnw.cmd`) bor

## Ishga tushirish

1. Bazani yarating (bir marta; baza bor bo'lsa, bu qadamni o'tkazib yuboring):

   ```bat
   set PGPASSWORD=<parolingiz>
   psql -h localhost -U postgres -d postgres -c "CREATE DATABASE \"edu_Center\";"
   ```

   Nom aynan `edu_Center`; qo'shtirnoqsiz yozilsa, PostgreSQL uni kichik harfga aylantiradi. Schema'larni servislar birinchi ishga tushganda Flyway orqali o'zi yaratadi.

2. Sozlamalar va infratuzilma:

   ```bat
   cd D:\PROJECT\EDU_Centor
   copy .env.example .env
   rem .env ichida DB_USERNAME, DB_PASSWORD, JWT_SECRET va MinIO parolini to'ldiring
   docker compose up -d
   docker compose ps
   ```

   Barcha konteynerlar `healthy` holatiga o'tishi kerak.

| Xizmat | Manzil |
|---|---|
| PostgreSQL (kompyuterda) | `localhost:5432`, baza `edu_Center`, 7 ta schema |
| Redis | `localhost:6379` |
| Kafka | `localhost:9092` |
| Kafka UI | http://localhost:8090 |
| MinIO API / konsol | http://localhost:9000 / http://localhost:9001 |
| Zipkin | http://localhost:9411 |
| MailHog | http://localhost:8025 |

Servislarni IntelliJ'dan ishga tushirish: `pom.xml` → *Open as Project*, so'ng yuqoridagi ro'yxatdan `auth-service` kabi konfiguratsiyani yoki hammasini birga — **All services** ni tanlang. Konfiguratsiyalar `dev` profili bilan va loyiha ildizida ishlaydi; maxfiy qiymatlar `.env` faylidan o'qiladi.

## Testlar

```bat
mvnw.cmd -B verify
```

Integratsion testlar uchun Docker Desktop yoqilgan bo'lishi kerak. Testlar haqiqiy `edu_Center` bazasiga tegmaydi, vaqtinchalik Testcontainers PostgreSQL'da ishlaydi. Qamrov hisobotlari: `<modul>\target\site\jacoco\index.html`.

## Tuzilma

```
pom.xml              parent POM
common-lib/          umumiy kutubxona
api-gateway/ …       servislar (har birida Dockerfile, application*.yml, db/migration)
docs/                arxitektura, voqealar, ADR
.run/                IntelliJ run konfiguratsiyalari
```

## Demo akkauntlar va Swagger

1-bosqichdan keyin qo'shiladi. Swagger UI: `http://localhost:8080/swagger-ui.html`.

## Xavfsizlik

Baza logini va paroli, JWT secret va Telegram token faqat `.env` faylida saqlanadi. `.env` repozitoriyaga qo'shilmaydi, namunasi — `.env.example`.

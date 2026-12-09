# EDU_Centor

O'quv markazini boshqarish platformasi: ingliz tili, matematika, IT va boshqa yo'nalishlar uchun guruhlar, davomat, vazifalar, testlar, baholar, video darslar, to'lovlar va statistika. Tizim o'quvchining kursni tashlab ketish xavfini oldindan ko'rsatadi (xavf radari), ota-onaga xabarlar Telegram orqali boradi.

To'liq texnik topshiriq: [TZ.md](TZ.md).

> **Holat:** `v1.0.0` — barcha 9 bosqich tayyor: backend servislari, React veb-ilova, to'liq Docker Compose, Zipkin kuzatuvi va demo ma'lumotlar.

## Arxitektura

Spring Boot mikroservislari. Ma'lumotlar kompyuterdagi PostgreSQL'da: bitta `edu_Center` bazasi, har servisning o'z schema'si ([ADR 0004](docs/adr/0004-single-database-schema-per-service.md)). Servislar voqealar orqali bog'lanadi: PostgreSQL outbox, relay voqeani OpenFeign bilan qabul qiluvchi servisga yetkazadi, u yerda idempotent consumer ([ADR 0012](docs/adr/0012-outbox-delivery-over-openfeign.md)). Message broker (Kafka) kerak emas. Kafka bilan ishlaydigan versiya: `v1.0.0` tegi va `kafka-version` branchi. Batafsil: [docs/architecture.md](docs/architecture.md).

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

Java 21 · Spring Boot 3.5 · React 19 + Vite + TypeScript · Spring Cloud 2025.0 · Spring Security + JWT · Spring Data JPA · Flyway · PostgreSQL 17 · OpenFeign (outbox yetkazish) · Redis · MinIO · springdoc-openapi · MapStruct · Lombok · JUnit 5 · Testcontainers · JaCoCo · Docker Compose · GitHub Actions

## Talablar

- JDK 21
- PostgreSQL (kompyuterda o'rnatilgan, `localhost:5432`)
- Docker Desktop (Docker Compose v2) — testlar ham Testcontainers orqali Docker'dan foydalanadi
- Node.js 22 (faqat veb-ilovani Docker'siz ishga tushirish uchun)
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
| MinIO API / konsol | http://localhost:9000 / http://localhost:9001 |
| Zipkin | http://localhost:9411 |
| MailHog | http://localhost:8025 |

### Hammasini Docker'da ishga tushirish

```bat
cd D:\PROJECT\EDU_Centor
copy .env.example .env
rem .env: DB_USERNAME, DB_PASSWORD, JWT_SECRET, MinIO paroli, SEED_ADMIN_PASSWORD va DEMO_PASSWORD
docker compose up -d --build
docker compose ps
docker compose --profile seed run --rm dev-seeder
```

- Birinchi `--build` loyihani Docker ichida bir marta yig'adi (bir necha daqiqa). Servislar kompyuterdagi PostgreSQL'ga `host.docker.internal` orqali ulanadi.
- Veb-ilova: **http://localhost:3000** (demo akkauntlar pastdagi jadvalda). Gateway: http://localhost:8080 (Swagger: http://localhost:8080/swagger-ui.html). Infratuzilma portlari faqat `127.0.0.1` da.
- `dev-seeder` demo ma'lumotlarni servislarning API'lari orqali yuklaydi (pastdagi jadval). Qayta ishga tushirilsa hech narsa qo'shmaydi.
- Faqat infratuzilma kerak bo'lsa (servislar IntelliJ'dan): `docker compose up -d redis minio zipkin mailhog`.

Servislarni IntelliJ'dan ishga tushirish: `pom.xml` → *Open as Project*, so'ng yuqoridagi ro'yxatdan `auth-service` kabi konfiguratsiyani yoki hammasini birga — **All services** ni tanlang. Konfiguratsiyalar `dev` profili bilan va loyiha ildizida ishlaydi; maxfiy qiymatlar `.env` faylidan o'qiladi.

## Veb-ilova (9-bosqich)

`frontend/` papkasida. Backend (kamida gateway va kerakli servislar) `localhost:8080` da ishlab turgan bo'lsa:

```bat
cd D:\PROJECT\EDU_Centor\frontend
npm ci
npm run dev
```

http://localhost:3000 ni oching. Vite `/api` va `/ws` so'rovlarini gateway'ga uzatadi (boshqa manzil: `set GATEWAY_URL=http://host:8080`).

| Buyruq | Vazifasi |
|---|---|
| `npm run dev` | ishlab chiqish serveri (3000-port) |
| `npm run build` | tip tekshiruvi va `dist/` ga production build |
| `npm test` | Vitest testlari |
| `npm run api:generate` | `src/api/schema/*.ts` ni gateway'ning `/v3/api-docs/<servis>` hujjatlaridan qayta yaratish (backend API o'zgarganda) |

Rollar bo'yicha sahifalar:

- **Admin:** bosh sahifa, yo'nalish va kurslar, guruhlar (o'quvchi qo'shish, davomat, vazifalar, baholar, videolar), to'lov qabul qilish va PDF kvitansiya, qarzdorlar (Excel), xavf radari, xabarlar.
- **Ustoz:** o'z guruhlari, davomat, vazifa va test tuzish, javoblarni baholash, baholar jurnali, video yuklash va ko'rish statistikasi, xavf radari.
- **O'quvchi:** guruhlar, vazifaga javob yuborish, onlayn test, video darslar (to'xtagan joydan davom etadi), baholar, to'lovlar.
- **Ota-ona:** farzand holati, baholar, to'lovlar, Telegram'ni ulash.

Access token faqat xotirada, refresh token `localStorage` da saqlanadi; token muddati tugasa ilova uni o'zi yangilaydi (ADR 0011). Docker'da ilova nginx orqali beriladi va `/api`, `/ws` so'rovlarini `api-gateway` ga uzatadi.

## Testlar

```bat
mvnw.cmd -B verify
```

Veb-ilova testlari: `cd frontend && npm test`.

Integratsion testlar uchun Docker Desktop yoqilgan bo'lishi kerak. Testlar haqiqiy `edu_Center` bazasiga tegmaydi, vaqtinchalik Testcontainers PostgreSQL'da ishlaydi. Qamrov hisobotlari: `<modul>\target\site\jacoco\index.html`.

## Tuzilma

```
pom.xml              parent POM
common-lib/          umumiy kutubxona
api-gateway/ …       servislar (har birida Dockerfile, application*.yml, db/migration)
dev-seeder/          demo ma'lumotlarni API orqali yuklovchi dastur
frontend/            React veb-ilova (Vite, TypeScript), Dockerfile + nginx
docs/                arxitektura, voqealar, ADR
.run/                IntelliJ run konfiguratsiyalari
```

## Swagger va kirish

1. Redis kerak (rate limit uchun): `docker compose up -d redis`.
2. `auth-service` va `api-gateway` ni `dev` profilida ishga tushiring.
3. Swagger UI: http://localhost:8080/swagger-ui.html — yuqoridan `auth` ni tanlang.
4. `POST /api/v1/auth/login` → `{"login": "+998900000001", "password": "<.env dagi SEED_ADMIN_PASSWORD>"}`.
5. Javobdagi `accessToken` ni **Authorize** tugmasiga qo'ying va `GET /api/v1/users/me` ni chaqiring.

| Akkaunt | Login | Parol |
|---|---|---|
| Admin (dev/docker profilida avtomatik yaratiladi) | `+998900000001` | `.env` dagi `SEED_ADMIN_PASSWORD` |

### Demo ma'lumotlar (`dev-seeder`)

Uchta yo'nalish, har birida bitta guruh: o'quvchilar ikki oy oldin qo'shilgan, so'nggi 4 haftadagi darslar va davomat, 3 ta o'tgan va 1 ta keyingi vazifa (topshirish va baholar bilan), oraliq imtihon, YouTube video, Java guruhida test. To'lovlar: ko'pchilik to'liq to'lagan, ikkitasi faqat birinchi oyni to'lagan (qarzdor), har guruhning birinchi o'quvchisi umuman to'lamagan va so'nggi 3 darsni qoldirgan (xavf radarida `RED`).

Barcha demo akkauntlarning paroli: `.env` dagi `DEMO_PASSWORD`. Email manzillar `@demo.educentor.uz` (xatlar MailHog'da).

| Guruh (sxema) | Ustoz | O'quvchilar | `RED` o'quvchi | Qarzdorlar |
|---|---|---|---|---|
| IELTS-B1-01 (CEFR) | `+998901000001` | `+998902000001` … `+998902000009` | `+998902000001` | `+998902000002`, `+998902000003` |
| MATH-01 (100 ball) | `+998901000002` | `+998902000010` … `+998902000019` | `+998902000010` | `+998902000011`, `+998902000012` |
| JAVA-01 (o'tdi/o'tmadi) | `+998901000003` | `+998902000020` … `+998902000027` | `+998902000020` | `+998902000021`, `+998902000022` |

Ota-ona raqami o'quvchinikidagi `2` o'rniga `3` bilan: o'quvchi `+998902000005` → ota-onasi `+998903000005`. IELTS guruhida bitta bo'sh o'rin qoldirilgan (demo senariysining 2-qadami uchun).

Token muddatlari: access 15 daqiqa, refresh 7 kun. Refresh token har ishlatilganda almashtiriladi; eski token qayta ishlatilsa, foydalanuvchining barcha refresh tokenlari bekor qilinadi.

Rate limit (gateway, Redis): login — IP bo'yicha daqiqasiga 5 ta, qolgan so'rovlar — foydalanuvchi bo'yicha daqiqasiga 100 ta. Oshib ketsa `429`.

## API

### auth-service (1-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| POST | `/api/v1/auth/login`, `/api/v1/auth/refresh` | ochiq |
| POST | `/api/v1/auth/logout` | barcha |
| GET | `/api/v1/users/me` | barcha |
| GET, POST | `/api/v1/users` (filtr: `role`, `active`, `q`; `page`, `size`, `sort`) | ADMIN |
| GET, PUT | `/api/v1/users/{id}` | ADMIN |
| PATCH | `/api/v1/users/{id}/active` | ADMIN |
| POST, DELETE | `/api/v1/users/{parentId}/children/{studentId}` | ADMIN |
| GET | `/api/v1/users/{parentId}/children` | ADMIN, PARENT (o'zi) |

### academic-service (2-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| GET | `/api/v1/subjects`, `/api/v1/grading-schemes`, `/api/v1/courses` (filtr: `subjectId`, `q`) | barcha |
| POST, PUT, DELETE | `/api/v1/subjects/{id}`, `/api/v1/courses/{id}` | ADMIN |
| POST | `/api/v1/grading-schemes` (chegaralar `config` da) | ADMIN |
| GET | `/api/v1/groups` (filtr: `courseId`, `teacherId`, `status`, `q`; o'qituvchi faqat o'z guruhlarini ko'radi) | ADMIN, TEACHER |
| GET | `/api/v1/groups/{id}` | ADMIN, TEACHER (o'z guruhi) |
| POST, PUT | `/api/v1/groups`, `/api/v1/groups/{id}`, `/api/v1/groups/{id}/schedule` | ADMIN |
| POST, DELETE | `/api/v1/groups/{groupId}/enrollments[/{studentId}]` | ADMIN |
| PATCH | `/api/v1/enrollments/{id}/status` (`ACTIVE`, `FROZEN`, `LEFT`) | ADMIN |
| GET | `/api/v1/groups/{groupId}/students` | ADMIN, TEACHER (o'z guruhi) |
| GET, POST | `/api/v1/groups/{groupId}/lessons` (filtr: `from`, `to`) | ADMIN, TEACHER (o'z guruhi) |
| PUT | `/api/v1/lessons/{id}` | TEACHER (o'z guruhi) |
| GET, PUT | `/api/v1/lessons/{id}/attendance` (bir so'rovda butun guruh) | ADMIN, TEACHER (o'z guruhi) |
| GET | `/api/v1/students/{id}/attendance` (foiz va yozuvlar) | ADMIN, o'qituvchisi, o'quvchining o'zi, ota-onasi |

Guruh sig'imi (BR-01) bitta atomar `UPDATE` bilan band qilinadi: oxirgi bitta joyga 50 ta parallel so'rov kelsa ham faqat bittasi o'tadi, qolganlari `409` oladi. Muzlatilgan (`FROZEN`) yoki chiqib ketgan (`LEFT`) o'quvchi joyni bo'shatadi.

Davomat foizi (BR-07): `(PRESENT + 0.5 × LATE) / darslar × 100`, 2 xonagacha yaxlitlanadi. `LATE` vazni `educentor.attendance.late-weight` sozlamasida.

O'qituvchi, o'quvchi va ota-ona ma'lumotlari academic-service'ga `edu.user` voqealari orqali keladi (`user_profiles` replikasi), shuning uchun avval auth-service'da foydalanuvchi yaratilgan bo'lishi kerak. Voqea bir necha soniyada yetadi; academic-service o'chiq bo'lsa, auth-service uni yoqilguncha qayta yuborib turadi.

### learning-service (3-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| GET | `/api/v1/groups/{id}/assignments` | guruh a'zolari (ustoz, o'quvchi, ota-ona, admin) |
| POST | `/api/v1/groups/{id}/assignments` (`FILE`, `TEXT`, `LINK`, `QUIZ`) | TEACHER (o'z guruhi) |
| GET, PUT, DELETE | `/api/v1/assignments/{id}` | guruh a'zolari / TEACHER |
| POST | `/api/v1/assignments/{id}/submissions` (multipart: `file`, `text` yoki `link`) | STUDENT |
| GET | `/api/v1/assignments/{id}/submissions` (filtr: `late`, `graded`) | TEACHER, ADMIN |
| GET | `/api/v1/assignments/{id}/submissions/mine` (barcha versiyalar, baho bilan) | STUDENT |
| GET | `/api/v1/submissions/{id}/file` | TEACHER, STUDENT (o'zi) |
| PUT | `/api/v1/submissions/{id}/grade` (`score`: 0 dan `maxScore` gacha) | TEACHER |
| POST | `/api/v1/groups/{id}/grades` (imtihon bahosi, foizda) | TEACHER |
| GET | `/api/v1/groups/{id}/gradebook` | TEACHER, ADMIN |
| GET | `/api/v1/students/{id}/grades` (filtr: `groupId`) | ADMIN, ustozi, o'zi, ota-onasi |
| GET | `/api/v1/grades/{id}/history` | TEACHER, ADMIN |
| POST | `/api/v1/assignments/{id}/quiz` | TEACHER |
| GET | `/api/v1/quizzes/{id}`, `/api/v1/assignments/{id}/quiz` (o'quvchiga to'g'ri javoblarsiz) | TEACHER, STUDENT |
| POST | `/api/v1/quizzes/{id}/attempts` | STUDENT |
| PUT | `/api/v1/attempts/{id}/answers` (avtomatik saqlash) | STUDENT |
| POST | `/api/v1/attempts/{id}/submit` (takroriy chaqiruv o'sha natijani qaytaradi) | STUDENT |
| GET | `/api/v1/attempts/{id}/result` | STUDENT (o'zi), TEACHER |

- Har yangi topshirish yangi versiya bo'ladi, eskilari saqlanadi. Muddatdan keyin topshirilsa `late = true`.
- Fayl: 20 MB gacha, ruxsat etilgan turlar `educentor.learning.allowed-content-types` da (PDF, Word, Excel, PowerPoint, ZIP, TXT, PNG, JPEG). Fayllar MinIO'dagi `learning` bucket'ida.
- Test taymeri serverda: `deadlineAt = startedAt + vaqt chegarasi`. Vaqt tugagach javob saqlanmaydi, scheduler (har 30 soniyada) urinishni saqlangan javoblar bilan o'zi topshiradi. Test bahosi eng yaxshi urinish natijasi (ADR 0005).
- Yakuniy baho (BR-08): komponentlar (ASSIGNMENT, EXAM, QUIZ) o'rtachasi vaznlar bo'yicha qo'shiladi, baho yo'q komponent hisobga olinmaydi. Natija kurs sxemasiga o'tkaziladi (BR-09): `POINTS_100`, `FIVE_SCALE` (86/71/56), `CEFR` (chegaralar sxema `config` ida), `PASS_FAIL` (60).
- Guruh, o'quvchi va ota-ona ma'lumotlari learning-service'ga academic va auth voqealari orqali keladi.

### billing-service (4-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| POST | `/api/v1/payments` (`Idempotency-Key` sarlavhasi majburiy) | ADMIN |
| GET | `/api/v1/payments` (filtr: `studentId`, `from`, `to`, `method`) | ADMIN |
| GET | `/api/v1/payments/{id}/receipt` (PDF) | ADMIN, STUDENT (o'zi), PARENT |
| GET | `/api/v1/payments/status` (filtr: `groupId`, `period`) | ADMIN, TEACHER (summasiz, faqat o'z guruhi) |
| GET | `/api/v1/payments/debtors` (filtr: `groupId`, `period`, `minDays`) | ADMIN |
| GET | `/api/v1/payments/debtors/export` (Excel) | ADMIN |
| GET | `/api/v1/students/{id}/payments`, `/payment-calendar`, `/debt` | ADMIN, STUDENT (o'zi), PARENT |
| GET, POST | `/api/v1/tariffs` | ADMIN |
| GET, POST, DELETE | `/api/v1/discounts` | ADMIN |

- Har oyning 1-kuni 00:05 da (Toshkent vaqti) har faol o'quvchi uchun oylik hisob yaratiladi. Scheduler ikki marta ishlasa ham hisob takrorlanmaydi (`unique(enrollment_id, period)`).
- Summa = oylik narx × (1 − chegirma %). Oy o'rtasida qo'shilgan o'quvchi qolgan kunlar uchun to'laydi. To'lov muddati oyning 10-kuni (`educentor.billing.due-day`).
- To'lov eng eski to'lanmagan hisobdan boshlab yopiladi (FIFO), ortgani keyingi oylarga qoladi.
- Holatlar: `FROZEN` → `PAID` → `OVERDUE` → `PARTIAL` → `PENDING`. Har kuni 00:30 da qayta hisoblanadi, o'zgarganlari uchun `payment-status.changed` yuboriladi.
- Ustoz summalarni ko'rmaydi, faqat holat belgisini ko'radi.
- Batafsil qarorlar: ADR 0006.

### media-service (5-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| GET | `/api/v1/groups/{id}/materials` | guruh a'zolari |
| POST | `/api/v1/groups/{id}/materials` (multipart: `file`, `title`, `lessonId`) | TEACHER (o'z guruhi), ADMIN |
| GET | `/api/v1/materials/{id}/download` | guruh a'zolari |
| DELETE | `/api/v1/materials/{id}` | TEACHER (o'z guruhi), ADMIN |
| GET | `/api/v1/groups/{id}/videos` | guruh a'zolari |
| POST | `/api/v1/groups/{id}/videos` (multipart fayl yoki JSON `{title, url}` YouTube/Vimeo) | TEACHER (o'z guruhi), ADMIN |
| GET | `/api/v1/videos/{id}/stream-url` | guruh a'zolari |
| PUT | `/api/v1/videos/{id}/progress` (`{positionSec, durationSec}`) | STUDENT (faol) |
| GET | `/api/v1/videos/{id}/analytics` | TEACHER (o'z guruhi), ADMIN |
| DELETE | `/api/v1/videos/{id}` | TEACHER (o'z guruhi), ADMIN |

- Guruh a'zolari: admin, guruh ustozi, guruhning faol o'quvchilari va ularning ota-onalari. Boshqalar `403` oladi.
- Hajm chegarasi: material 50 MB, video 500 MB. MIME turi tekshiriladi (NFR-09).
- `stream-url` yuklangan video uchun 10 daqiqalik imzolangan havola va `resumePositionSec` (qaerdan davom etish) qaytaradi.
- Pleyer har 10 soniyada `progress` yuboradi. Ma'lumot Redis'da yig'iladi va har daqiqada bazaga yoziladi. 90% ko'rilgan video `completed` bo'ladi.
- Analitika: ko'rganlar soni, tugatganlar, har daqiqa nechta o'quvchi ko'rgani (tashlab ketish grafigi) va har o'quvchining progressi.
- Docker'da ishlaganda brauzer ochadigan havola manzili: `.env` dagi `MINIO_PUBLIC_ENDPOINT`.
- Batafsil qarorlar: ADR 0007.

### insight-service (6-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| GET | `/api/v1/dashboard/admin` | ADMIN |
| GET | `/api/v1/dashboard/teacher` | TEACHER |
| GET | `/api/v1/dashboard/student` | STUDENT |
| GET | `/api/v1/dashboard/parent/{studentId}` | PARENT (bog'langan farzand) |
| GET | `/api/v1/groups/{id}/stats` | ADMIN, TEACHER (o'z guruhi) |
| GET | `/api/v1/students/{id}/stats` | ADMIN, TEACHER (o'z guruhlari), STUDENT (o'zi), PARENT |
| GET | `/api/v1/reports/attendance` (filtr: `groupId`, `from`, `to`) | ADMIN, TEACHER (o'z guruhi) |
| GET | `/api/v1/risk/students` (filtr: `level`, `groupId`) | ADMIN, TEACHER (o'z guruhlari) |
| GET | `/api/v1/students/{id}/risk` | ADMIN, TEACHER (o'z guruhlari) |
| POST | `/api/v1/risk/recalculate` | ADMIN |
| WS | `/ws` (STOMP, `CONNECT` da `Authorization: Bearer ...`, obuna `/user/queue/updates`) | barcha |

- Dashboardlar tayyor agregatlardan o'qiladi va Redis'da keshlanadi. Davomat, baho, to'lov yoki video voqeasi kelganda kesh tozalanadi va tegishli foydalanuvchilarga WebSocket orqali `{kind, studentId, groupId}` xabari boradi.
- Davomat % (BR-07) = (PRESENT + 0,5 × LATE) / belgilangan darslar × 100. LATE koeffitsienti: `educentor.insight.late-weight`.
- Xavf radari (BR-10) har dushanba 06:00 da (Toshkent vaqti) hisoblanadi. Qoidalar va ballar `application.yml` dagi `educentor.insight.risk` bo'limida. 0–29 `GREEN`, 30–59 `YELLOW`, ≥60 `RED`. Daraja o'zgarganda `risk.level-changed` bir marta yuboriladi.
- Ustoz to'lov summalarini ko'rmaydi, faqat holat belgisini ko'radi (BR-15).
- Batafsil qarorlar: ADR 0008.

### notification-service (7-bosqich)

| Metod | Yo'l | Rol |
|---|---|---|
| GET | `/api/v1/notifications` (`unread`, `page`, `size`) | barcha (o'z xabarlari) |
| GET | `/api/v1/notifications/unread-count` | barcha |
| PATCH | `/api/v1/notifications/{id}/read` | barcha (faqat o'ziniki, aks holda 404) |
| POST | `/api/v1/telegram/link-code` | PARENT |
| POST | `/api/v1/telegram/webhook` (sarlavha `X-Telegram-Bot-Api-Secret-Token`) | Telegram (tokensiz) |

| Voqea | Kimga | Kanallar |
|---|---|---|
| Darsga kelmadi (`attendance.marked`, `ABSENT`) | ota-ona | Telegram, ilova |
| Yangi vazifa (`assignment.created`) | guruhdagi faol o'quvchilar | ilova, email |
| Qarz muddati o'tdi (`payment-status.changed` → `OVERDUE`) | ota-ona; o'quvchi | Telegram, email, ilova; ilova |
| To'lov qabul qilindi (`payment.received`) | ota-ona; o'quvchi | Telegram, email, ilova; ilova |
| Xavf radari qizil (`risk.level-changed` → `RED`) | ustoz; ota-ona | ilova, email; Telegram, ilova |
| Haftalik hisobot (`weekly-report.ready`) | ota-ona | Telegram, email, ilova |

- Telegram'ni ulash: ota-ona ilovada kod oladi (15 daqiqa amal qiladi) va botga `/start KOD` yuboradi (yoki `https://t.me/<bot>?start=KOD` havolasini ochadi). Bitta chat bitta foydalanuvchiga tegishli.
- Webhook'ni yoqish: `.env` da `TELEGRAM_BOT_TOKEN`, `TELEGRAM_BOT_USERNAME` va `TELEGRAM_WEBHOOK_SECRET` ni to'ldiring, keyin Telegram'da `setWebhook` ni `url=https://<domen>/api/v1/telegram/webhook` va `secret_token=<TELEGRAM_WEBHOOK_SECRET>` bilan chaqiring. Secret bo'sh bo'lsa webhook 403 qaytaradi.
- Token bo'lmasa servis ishlayveradi: Telegram xabarlari faqat logga yoziladi (holat `SKIPPED`). Email ham shunday: dev'da MailHog (`localhost:1025`, veb `localhost:8025`) ushlaydi, pochta serveri bo'lmasa xabar logga yoziladi.
- Yuborish asinxron (`notificationExecutor`), natija har xabarda saqlanadi: `SENT`, `SKIPPED` yoki `FAILED` (xato matni bilan). Bir voqea ikki marta kelsa xabar bir marta ketadi.
- Batafsil qarorlar: ADR 0009.

## Kuzatuv va barqarorlik (8-bosqich)

- **Zipkin** (http://localhost:9411): so'rov gateway'dan servisgacha, so'ng voqealar orqali boshqa servislargacha bitta trace bo'lib ko'rinadi. Outbox yozuvi so'rovning `traceparent` qiymatini saqlaydi va relay uni `/internal/events` so'rovi sarlavhasiga qo'yadi, shuning uchun keyinroq yuborilgan voqea ham o'sha trace'ga ulanadi. Masalan, davomat belgilash: `api-gateway → academic-service → insight-service, notification-service`. Ulush: `.env` dagi `TRACING_SAMPLING`.
- **Resilience4j:** gateway har servis uchun circuit breaker va vaqt chegarasi qo'yadi (odatda 15 s; fayl yuklash uchun learning 2 daqiqa, media 15 daqiqa). Servis ishlamasa yoki circuit ochiq bo'lsa, mijoz darhol `503` va umumiy JSON javob oladi. Telegram Bot API chaqiruvlari tarmoq xatosi va 5xx/429 da 3 marta qayta urinadi, ko'p xatoda bir daqiqaga to'xtatiladi; 4xx (bot bloklangan) qayta urinilmaydi.
- **Voqealarni yetkazish:** har servisning `outbox_deliveries` jadvalida har voqea va qabul qiluvchi uchun bitta qator (PENDING, SENT, FAILED). Yetmasa 1 s, 5 s, 30 s, 2 daqiqa, 5 daqiqa ... dan keyin qayta yuboriladi; qabul qiluvchi o'chiq bo'lsa voqea yo'qolmaydi. Qayta ishlab bo'lmaydigan voqea FAILED bo'ladi (DLT o'rnida) va keyingilarini to'sib qo'ymaydi. Qayta yuborish: `UPDATE <schema>.outbox_deliveries SET status = 'PENDING', next_attempt_at = now() WHERE status = 'FAILED';`
- **JaCoCo:** `mvnw.cmd verify` har modulda service va domain qatlamlarining qatorlar qamrovini tekshiradi, 70% dan past bo'lsa build yiqiladi.
- **Billing ishlarini qo'lda ishga tushirish** (ADMIN): `POST /api/v1/billing/charges?period=YYYY-MM` (o'tgan yoki joriy oy) va `POST /api/v1/billing/statuses/recalculate`. Ikkalasini qayta chaqirish xavfsiz.
- Batafsil qarorlar: ADR 0010.

## Xavfsizlik

Baza logini va paroli, JWT secret va Telegram token faqat `.env` faylida saqlanadi. `.env` repozitoriyaga qo'shilmaydi, namunasi — `.env.example`.

# EDU_Centor — AI agent uchun texnik topshiriq (TZ)

Versiya: 1.2 · Sana: 2026-12-09 (1.1: bitta baza, servislar bo'yicha schema — ADR 0004; 1.2: Kafka o'rniga PostgreSQL outbox + OpenFeign — ADR 0012)
Loyiha nomi: **EDU_Centor** · Joylashuv: `D:\PROJECT\EDU_Centor` · IDE: IntelliJ IDEA · Repozitoriya: GitHub (`EDU_Centor`, ochiq)

Bu hujjat AI agent (Claude Code) uchun yozilgan. Agent loyihani shu TZ asosida noldan quradi, bosqichma-bosqich GitHub'ga joylaydi. TZ SDLC bosqichlari bo'yicha tuzilgan:
Rejalashtirish → Talablar → Loyihalash → Amalga oshirish → Test → Joylashtirish → Qo'llab-quvvatlash.

---

## 0. AI agent uchun ish qoidalari (avval shuni o'qi)

1. **Ishni boshlashdan oldin butun TZ'ni o'qi.** Keyin 4.4-bo'limdagi bosqichlar tartibida ishla. Bosqichni tashlab ketma.
2. **Har bosqich tsikli:**
   1. bosqich rejasini 5–10 qatorda yoz (qaysi fayllar, qaysi klasslar);
   2. kodni yoz;
   3. testlarni yoz va ishga tushir: `mvnw.cmd -B verify`;
   4. kerak bo'lsa `docker compose up -d` bilan tekshir;
   5. `README.md`, `CHANGELOG.md` va kerakli `docs/` fayllarini yangila;
   6. commit qil, push qil, `v0.N.0` tegini qo'y;
   7. foydalanuvchiga qisqa hisobot ber: nima qilindi, qanday tekshirildi, nima qoldi.
3. **Bosqichni "Tayyorlik mezoni" (DoD) bajarilmaguncha yopma.** Testni o'chirib yoki `@Disabled` qilib "yashil" qilish taqiqlanadi.
4. **TZ'da yo'q talabni o'ylab topma.** Biror joy noaniq bo'lsa, TZ'ga mos eng sodda yechimni tanla va uni `docs/adr/` ichida qisqa ADR (Architecture Decision Record) sifatida yoz.
5. **TZ'ni jimgina o'zgartirma.** O'zgartirish kerak bo'lsa, foydalanuvchiga ayt.
6. **Foydalanuvchidan so'rash shart bo'lgan holatlar:** fayl yoki papkani o'chirish, `git push --force`, tarixni qayta yozish, repozitoriya ko'rinishini o'zgartirish, yangi pullik xizmat qo'shish.
7. **Maxfiy ma'lumotlar** (parol, JWT secret, Telegram token) faqat `.env` faylida turadi va hech qachon commit qilinmaydi. Repozitoriyaga faqat `.env.example` qo'shiladi.
8. **Muhit Windows.** `mvnw.cmd` ishlatiladi, yo'llar `D:\PROJECT\EDU_Centor`. Testcontainers ishlashi uchun Docker Desktop yoqilgan bo'lishi kerak.
9. **Kod tili:** klass, metod, o'zgaruvchi, commit xabarlari va kod izohlari ingliz tilida. Hujjatlar (`README`, `docs/`) o'zbek tilida.

---

## 1. Rejalashtirish (SDLC: Planning)

### 1.1 Maqsad

EDU_Centor — istalgan fan bo'yicha o'quv markazini boshqaradigan web platforma: ingliz tili, matematika, IT va boshqalar. Guruhlar, davomat, vazifalar, testlar, baholar, video darslar, to'lovlar va statistika bitta tizimda yuritiladi. Tizim o'quvchining kursni tashlab ketish xavfini oldindan ko'rsatadi (**xavf radari**). Ota-onaga xabarlar Telegram orqali boradi.

### 1.2 Loyiha doirasi

**Kiradi:** backend (Spring Boot mikroservislar), REST API, Swagger, Telegram bot, email, web frontend (React), Docker Compose, CI.

**Kirmaydi:** QR davomat, Payme/Click integratsiyasi (to'lovni admin qo'lda kiritadi), mobil ilova, Kubernetes, ko'p filial (multi-tenant) rejimi, kod tekshiruvchi (code judge).

### 1.3 Rollar

| Rol | Kod | Asosiy maqsadi |
|---|---|---|
| Admin | `ADMIN` | markaz, yo'nalish, kurs, guruh, to'lovlar, hisobotlar |
| Ustoz | `TEACHER` | o'z guruhlari: dars, davomat, vazifa, test, baho, video va material |
| O'quvchi | `STUDENT` | darslar, vazifalar, testlar, video, natija, to'lov holati |
| Ota-ona | `PARENT` | farzandining davomati, bahosi va qarzi (kabinet va Telegram) |

### 1.4 Muhit va vositalar

| Vosita | Talab |
|---|---|
| JDK | 21 |
| Build | Maven (Maven Wrapper `mvnw.cmd` loyihaga qo'shiladi) |
| IDE | IntelliJ IDEA: `D:\PROJECT\EDU_Centor\pom.xml` → *Open as Project* |
| Konteynerlar | Docker Desktop (Docker Compose v2) |
| Git | Git for Windows, GitHub CLI (`gh`), `gh auth login` bajarilgan |
| Node.js | LTS (faqat 9-bosqichda, frontend uchun) |

### 1.5 Muvaffaqiyat mezonlari

- `docker compose up -d --build` toza kompyuterda butun tizimni ko'taradi
- Gateway'dagi bitta Swagger UI'da hamma endpoint ko'rinadi, JWT "Authorize" tugmasi ishlaydi
- `mvnw.cmd -B verify` yashil, GitHub Actions yashil
- 11.1-bo'limdagi demo senariysi boshidan oxirigacha ishlaydi
- PDP bitiruv loyihasi talablarining hammasi bajarilgan (8-bo'lim)

---

## 2. Talablar (SDLC: Requirements)

### 2.1 Funksional talablar

| ID | Talab | Servis |
|---|---|---|
| FR-01 | Login, refresh, logout. JWT: access 15 daqiqa, refresh 7 kun. Parollar BCrypt bilan | auth |
| FR-02 | Admin foydalanuvchi yaratadi, tahrirlaydi, faolsizlantiradi. Rollar: ADMIN, TEACHER, STUDENT, PARENT | auth |
| FR-03 | Ota-onani bir yoki bir nechta o'quvchiga bog'lash (M:N) | auth |
| FR-04 | Yo'nalishlar (Subject) CRUD. Admin istalgan yo'nalishni qo'sha oladi | academic |
| FR-05 | Baholash sxemalari: `POINTS_100`, `FIVE_SCALE`, `CEFR`, `PASS_FAIL`. Kursda komponent og'irliklari bor (masalan, uy vazifasi 30%, imtihon 70%) | academic |
| FR-06 | Kurs CRUD: yo'nalish, baholash sxemasi, og'irliklar, oylik narx | academic |
| FR-07 | Guruh: kurs, ustoz, haftalik jadval, xona, sig'im (maksimal o'quvchi soni), holat | academic |
| FR-08 | Enrollment: o'quvchini guruhga yozish, chiqarish, muzlatish va qayta faollashtirish. Sig'imdan oshib bo'lmaydi | academic |
| FR-09 | Darslar (Lesson): sana, mavzu | academic |
| FR-10 | Davomat: ustoz har dars uchun qo'lda belgilaydi (`PRESENT`, `ABSENT`, `LATE`). Ommaviy saqlash mumkin | academic |
| FR-11 | Vazifa turlari: `FILE`, `TEXT`, `LINK`, `QUIZ`. Muddat va maksimal ball bor | learning |
| FR-12 | Topshirish: fayl, matn yoki havola. Muddatdan keyin topshirilsa "kech" belgisi qo'yiladi, qayta topshirish versiyalanadi | learning |
| FR-13 | Test: ustoz savol va variantlarni yaratadi, vaqt chegarasi va urinishlar sonini belgilaydi. O'quvchi topshiradi, tizim avtomatik baholaydi | learning |
| FR-14 | Baholar: vazifa, imtihon va test uchun. Yakuniy baho avtomatik hisoblanadi. O'zgarishlar jurnali yuritiladi | learning |
| FR-15 | Dars materiallari: yuklash, ro'yxat, yuklab olish, o'chirish | media |
| FR-16 | Video: fayl yuklash yoki YouTube/Vimeo havolasi. Faqat guruh a'zolari ko'radi (imzolangan havola). Ko'rish progressi va analitika saqlanadi | media |
| FR-17 | To'lovlar: tarif, oylik hisob (`Charge`), admin qo'lda kiritadigan to'lov, taqsimlash, chegirma, muzlatish, holatlar, kvitansiya PDF, qarzdorlar ro'yxati, Excel eksport | billing |
| FR-18 | To'lov holati ko'rinishi: admin hammasini ko'radi, ustoz faqat rangli belgini (summasiz), o'quvchi va ota-ona faqat o'zinikini | billing, insight |
| FR-19 | Rolga mos dashboardlar: admin, ustoz, o'quvchi, ota-ona | insight |
| FR-20 | Hisobotlar: davomat foizi, o'rtacha baho, guruh statistikasi | insight |
| FR-21 | Xavf radari: haftalik xavf bali, darajasi (yashil, sariq yoki qizil) va sabablari | insight |
| FR-22 | Bildirishnomalar: Telegram bot (ota-ona kod orqali ulanadi), email, ilova ichidagi ro'yxat | notification |
| FR-23 | Jonli yangilanish: to'lov holati va dashboard WebSocket orqali yangilanadi | insight |

### 2.2 Biznes qoidalari

| ID | Qoida |
|---|---|
| BR-01 | **Guruh sig'imi** atomar band qilinadi: `UPDATE groups SET enrolled_count = enrolled_count + 1 WHERE id = :id AND enrolled_count < capacity`. 0 qator o'zgarsa, javob `409 Conflict`. `unique(group_id, student_id)`. Chiqarish yoki muzlatishda hisoblagich kamayadi |
| BR-02 | **Oylik hisob:** scheduler har oyning 1-kuni 00:05 da ishga tushib, har faol enrollment uchun `Charge` yaratadi. `unique(enrollment_id, period)` tufayli qayta ishga tushsa ham hisob takrorlanmaydi |
| BR-03 | **Hisob summasi** = oylik narx × (1 − chegirma %). Oy o'rtasida qo'shilgan o'quvchiga summa qolgan kunlarga proporsional hisoblanadi. Muzlatilgan oy uchun hisob yaratilmaydi. To'lov muddati — oyning 10-kuni (sozlanadi) |
| BR-04 | **To'lov taqsimoti:** to'lov eng eski to'lanmagan hisobdan boshlab yopiladi (FIFO). Taqsimot `payment_allocations` jadvalida saqlanadi |
| BR-05 | **Qarz** = hisoblangan summa − taqsimlangan to'lovlar. **Holat** quyidagi tartibda aniqlanadi: `FROZEN` → `PAID` (qarz 0) → `OVERDUE` (muddat o'tgan, qarz > 0) → `PARTIAL` (to'langan > 0) → `PENDING`. Muddat o'tgan kunlar = bugun − `due_date` |
| BR-06 | **To'lov idempotentligi:** `POST /payments` so'rovida `Idempotency-Key` sarlavhasi majburiy. Bir xil kalit bilan kelgan takroriy so'rov yangi to'lov yaratmaydi, avvalgi javobni qaytaradi |
| BR-07 | **Davomat %** = (PRESENT + 0,5 × LATE) / o'tgan darslar × 100. LATE koeffitsienti sozlanadi |
| BR-08 | **Yakuniy baho:** komponentlar (ASSIGNMENT, EXAM, QUIZ) foizda o'rtachalanadi, so'ng og'irliklar bo'yicha qo'shiladi. Baho qo'yilmagan komponent hisobga olinmaydi va og'irliklar qayta normallashtiriladi. Natija kurs sxemasiga o'tkaziladi (BR-09) |
| BR-09 | **Sxemaga o'tkazish (0–100% dan):** `POINTS_100` → shu son; `FIVE_SCALE` → ≥86: 5, ≥71: 4, ≥56: 3, aks holda 2; `CEFR` → oraliqlar sxemaning `config` maydonidan olinadi; `PASS_FAIL` → ≥60: o'tdi. Chegaralar `config` (jsonb) maydonida saqlanadi |
| BR-10 | **Xavf radari:** har dushanba 06:00 da hisoblanadi. Qoidalar 2.2.1 jadvalida |
| BR-11 | **Video:** pleyer har 10 soniyada joriy pozitsiyani yuboradi. Ma'lumot Redis'da yig'iladi va har daqiqada ommaviy saqlanadi. ≥90% ko'rilgan video `completed` hisoblanadi |
| BR-12 | **Vaqtli test:** taymer serverda ishlaydi (`started_at` + chegara). Javoblar avtomatik saqlanadi. Vaqt tugasa, scheduler urinishni o'zi topshiradi. Topshirish idempotent. O'quvchiga to'g'ri javoblar yuborilmaydi |
| BR-13 | **Pul:** hamma joyda `BigDecimal`, bazada `NUMERIC(14,2)`, yaxlitlash `HALF_UP`, 2 xona. `double` va `float` taqiqlanadi |
| BR-14 | **Egalik:** ustoz faqat o'z guruhlari bilan ishlaydi, o'quvchi faqat o'zi bilan, ota-ona faqat bog'langan farzandlari bilan. Begona resursga murojaatda `403` qaytadi |
| BR-15 | Ustoz to'lov summalarini ko'rmaydi, faqat holat belgisini ko'radi |

#### 2.2.1 Xavf radari qoidalari

Ballar boshlang'ich qiymatlar bo'lib, `application.yml` orqali o'zgartiriladi.

| Signal | Shart | Ball |
|---|---|---|
| Ketma-ket qoldirilgan darslar | 2 ta / 3 va undan ko'p | 15 / 30 |
| So'nggi 30 kunda davomat | <80% / <60% | 10 / 20 |
| Baho tendensiyasi | so'nggi 3 baho oldingi 3 tadan 10% / 20% past | 15 / 25 |
| Qarz muddati | >7 kun / >30 kun | 10 / 20 |
| Video faolligi | 14 kun davomida ko'rilmagan | 10 |
| Topshirilmagan vazifa | muddati o'tgan ≥2 ta | 15 |

Ballar yig'indisi 100 bilan cheklanadi. Darajalar: 0–29 `GREEN`, 30–59 `YELLOW`, ≥60 `RED`. `RED` ga o'tilganda ustozga va ota-onaga **bir marta** xabar ketadi. Daraja o'zgarmasa, xabar takrorlanmaydi.

### 2.3 Nofunksional talablar

| ID | Talab |
|---|---|
| NFR-01 | Java 21, Spring Boot 3.x (eng so'nggi barqaror versiya), unga mos Spring Cloud release train |
| NFR-02 | Har servisda qatlamlar `Controller → Service → Repository`. Entity tashqariga qaytarilmaydi, faqat DTO |
| NFR-03 | Javob formati hamma servisda bir xil: `ApiResponse`. Status kodlari: 200, 201, 204, 400, 401, 403, 404, 409 |
| NFR-04 | Jakarta Validation barcha kiruvchi DTOlarda. Xatolar `@RestControllerAdvice` orqali bir xil formatda qaytadi |
| NFR-05 | Ro'yxat endpointlari `Pageable` (page, size, sort) va kamida 2–3 filtr parametrini qo'llab-quvvatlaydi |
| NFR-06 | Swagger (springdoc-openapi): hamma endpoint hujjatlangan, gateway'da bitta umumiy UI va JWT Authorize |
| NFR-07 | Bitta PostgreSQL bazasi (`edu_Center`), har servisning o'z schema'si, Flyway migratsiyalari, `ddl-auto=validate`, audit maydonlari |
| NFR-08 | Servislar orasidagi asosiy aloqa voqealar orqali: PostgreSQL outbox (`outbox_events` + `outbox_deliveries`), relay ularni OpenFeign bilan qabul qiluvchining ichki endpointiga yetkazadi (qayta urinish backoff bilan), qabul qiluvchida idempotent consumer. Message broker (Kafka) ishlatilmaydi (ADR 0012) |
| NFR-09 | Fayllar MinIO'da. Hajm chegaralari: topshirish 20 MB, material 50 MB, video 500 MB. MIME turi tekshiriladi |
| NFR-10 | Kuzatuv: Actuator health, OpenTelemetry + Zipkin, loglarda `correlationId` |
| NFR-11 | Testlar: unit (JUnit 5, Mockito) va integratsion (Testcontainers). Service va domain qatlamlarida qamrov ≥70% (JaCoCo) |
| NFR-12 | Lokal muhitda oddiy GET so'rovlar 300 ms dan tez ishlaydi. Dashboardlar tayyor agregatlardan o'qiladi |
| NFR-13 | Tashqariga faqat gateway porti ochiq. Servislar Docker ichki tarmog'ida |

---

## 3. Loyihalash (SDLC: Design)

### 3.1 Arxitektura

```
Frontend (React)        Telegram (ota-ona)
        \                    /
         API Gateway :8080  (JWT, rate limit, umumiy Swagger, /ws)
                 |
  ┌──────────┬───────────┬───────────┬─────────┬──────────┬─────────┬──────────────┐
  auth     academic    learning     media    billing   insight   notification
  :8081    :8082       :8083        :8084    :8085     :8086     :8087
  ── PostgreSQL (kompyuterda) · baza edu_Center · schema: auth, academic, learning, media, billing, insight, notification
                 |
       Outbox → OpenFeign (voqealar) · Redis · MinIO · Zipkin
```

| Modul | Port | Schema | Vazifasi |
|---|---|---|---|
| `common-lib` | — | — | umumiy kod: `ApiResponse`, xatoliklar, JWT filtri, `BaseEntity`, outbox, consumer bazasi, `FileStorage` |
| `api-gateway` | 8080 | — | Spring Cloud Gateway: marshrutlar, JWT tekshiruvi, rate limit (Redis), Swagger agregatsiyasi |
| `auth-service` | 8081 | auth | foydalanuvchilar, tokenlar, ota-ona bog'lanishi |
| `academic-service` | 8082 | academic | yo'nalish, baholash sxemasi, kurs, guruh, jadval, enrollment, dars, davomat |
| `learning-service` | 8083 | learning | vazifa, topshirish, test, baho, baho tarixi |
| `media-service` | 8084 | media | material, video, ko'rish progressi, analitika |
| `billing-service` | 8085 | billing | tarif, hisob, to'lov, chegirma, qarz, kvitansiya |
| `insight-service` | 8086 | insight | agregatlar, dashboardlar, hisobotlar, xavf radari, WebSocket |
| `notification-service` | 8087 | notification | Telegram bot, email, ilova ichidagi bildirishnomalar |

Ma'lumotlar bazasi: foydalanuvchi kompyuteridagi PostgreSQL (`localhost:5432`), bitta `edu_Center` bazasi, har servis uchun alohida schema (ADR 0004). Ulanish ma'lumotlari faqat `.env` da (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`). Docker ichidagi servislar bazaga `DB_HOST=host.docker.internal` orqali ulanadi.

Infratuzilma (Docker Compose): Redis 6379, MinIO 9000/9001, Zipkin 9411, MailHog 8025 (dev uchun email). Message broker yo'q: voqealar servislar orasida HTTP orqali yetkaziladi (ADR 0012).

### 3.2 Servislar aloqasi va voqealar

**Qoidalar:**

- Servis faqat o'z schema'siga yozadi va boshqa servis schema'siga murojaat qilmaydi. Schema'lar orasida foreign key yo'q, bog'lanish faqat UUID orqali.
- Boshqa servisga tegishli ma'lumot kerak bo'lsa, voqealardan olingan **lokal nusxa** (replica jadvali) o'qiladi.
- **Outbox:** voqea biznes yozuvi bilan bitta tranzaksiyada `outbox_events` jadvaliga yoziladi. Shu tranzaksiyada voqeani oladigan har servis uchun `outbox_deliveries` qatori yoziladi. `OutboxRelay` (`@Scheduled`, 1 soniya) PENDING qatorlarni OpenFeign orqali qabul qiluvchining `POST /internal/events` endpointiga yuboradi va SENT deb belgilaydi.
- **Idempotent consumer:** `processed_events(event_id PK)` jadvali voqeani qayta ishlash bilan bitta tranzaksiyada yoziladi. Takroriy voqea o'tkazib yuboriladi.
- **Xatolik:** qayta urinish backoff bilan (1 s, 5 s, 30 s, 2 daqiqa, 5 daqiqa ...). Qabul qiluvchi o'chiq bo'lsa voqea kutadi va yo'qolmaydi; voqeani qayta ishlab bo'lmasa (400/422) yoki handler 8 marta xato bersa, qator FAILED bo'ladi (DLT o'rnida).
- Har qabul qiluvchi voqealarni yozilgan tartibda oladi, shuning uchun bitta o'quvchi voqealarining tartibi saqlanadi.

**Voqea konverti (`EventEnvelope`):** `eventId (UUID)`, `eventType`, `version`, `occurredAt`, `producer`, `aggregateId`, `payload`.

| Topic | Voqea | Yuboradi | Tinglaydi |
|---|---|---|---|
| `edu.user` | `user.created`, `user.updated`, `parent.linked`, `parent.unlinked` | auth | barcha servislar (`user_profiles`, `parent_children`) |
| `edu.group` | `group.created`, `group.updated` | academic | learning, media, billing, insight |
| `edu.enrollment` | `enrollment.created`, `enrollment.status-changed` | academic | learning, media, billing, insight |
| `edu.attendance` | `attendance.marked` | academic | insight, notification |
| `edu.learning` | `assignment.created`, `grade.assigned` | learning | insight, notification |
| `edu.billing` | `payment.received`, `payment-status.changed` | billing | insight, notification |
| `edu.video` | `video.watched` (o'quvchi va video bo'yicha kuniga ko'pi bilan 1 ta), `video.completed` | media | insight |
| `edu.insight` | `risk.level-changed`, `weekly-report.ready` | insight | notification |

Har voqeaning `payload` maydonlari `docs/events.md` faylida yoziladi. Bu hujjat servislar orasidagi shartnoma hisoblanadi.

### 3.3 SOLID qoidalari (majburiy)

| Tamoyil | EduTrack'da qanday qo'llanadi |
|---|---|
| **S — Single Responsibility** | Controller faqat HTTP bilan ishlaydi (validatsiya, DTO, status). Service — biznes jarayoni. Repository — ma'lumotga kirish. Murakkab hisob-kitoblar alohida klasslarda: `ChargeCalculator`, `PaymentAllocator`, `PaymentStatusResolver`, `AttendanceRateCalculator`, `FinalGradeCalculator`, `RiskScoreCalculator`. Bitta klass — bitta o'zgarish sababi |
| **O — Open/Closed** | Kengaytirish yangi klass qo'shish orqali, mavjud kodni o'zgartirmasdan. `GradingScheme` interfeysi: `Points100Scheme`, `FiveScaleScheme`, `CefrScheme`, `PassFailScheme` (Strategy, `GradingSchemeRegistry` orqali tanlanadi). `RiskRule` interfeysi: har signal alohida klass, kalkulyator `List<RiskRule>` ni oladi. `NotificationSender` interfeysi: `TelegramSender`, `EmailSender`, `InAppSender`. `switch`/`if` zanjiri bilan tur tanlash taqiqlanadi |
| **L — Liskov Substitution** | Har `GradingScheme` implementatsiyasi bir xil shartnomaga amal qiladi: 0–100 oralig'idagi `BigDecimal` qabul qiladi, `GradeResult` qaytaradi va `UnsupportedOperationException` tashlamaydi. Bu umumiy parametrlangan test (contract test) bilan tekshiriladi. `FileStorage` implementatsiyalari ham shunday |
| **I — Interface Segregation** | Kichik interfeyslar: `FileStorage` (`upload`, `download`, `delete`) va `PresignedUrlProvider` (`presignedGetUrl`) alohida. `EventPublisher` faqat `publish` metodiga ega. Bir servis interfeysiga hamma narsani yig'ish taqiqlanadi, masalan `EnrollmentService` va `GroupService` alohida |
| **D — Dependency Inversion** | Yuqori darajali kod abstraksiyaga bog'liq: `FileStorage` → `MinioFileStorage`, `EventPublisher` → `OutboxEventPublisher`, `NotificationSender` → konkret yuboruvchilar, vaqt uchun `java.time.Clock` bean (testda `Clock.fixed`). Faqat konstruktor orqali injection (`@RequiredArgsConstructor`). `@Autowired` maydon ustida taqiqlanadi |

**Qo'shimcha dizayn qoidalari:**

- Service qatlami: `XService` interfeysi va `XServiceImpl`. Controller faqat interfeysni biladi.
- Feature boshqa feature'ning repository'siga murojaat qilmaydi, faqat uning service interfeysi orqali ishlaydi. Masalan, `EnrollmentServiceImpl` guruhga `GroupCapacityService` orqali murojaat qiladi.
- Domen hisob-kitoblari (`*Calculator`, `*Resolver`, `GradingScheme`) Spring va JPA'ga bog'liq emas, shuning uchun ularni oddiy unit test bilan tekshirish mumkin.
- Kesishuvchi masalalar (xavfsizlik, xatoliklar, audit, correlation id) `common-lib` da, servislarda takrorlanmaydi.

### 3.4 Servis ichki tuzilmasi (andoza)

```
uz.educentor.academic
├── AcademicServiceApplication.java
├── config/              SecurityConfig, OpenApiConfig, RedisConfig, ClockConfig
├── group/
│   ├── controller/      GroupController
│   ├── dto/             GroupCreateRequest, GroupUpdateRequest, GroupResponse   (Java record)
│   ├── entity/          Group, GroupSchedule
│   ├── repository/      GroupRepository
│   ├── mapper/          GroupMapper   (MapStruct)
│   ├── specification/   GroupSpecifications
│   └── service/
│       ├── GroupService.java
│       └── impl/GroupServiceImpl.java
├── enrollment/ …        (xuddi shu andoza)
├── lesson/ …
├── attendance/ …
├── replica/             UserProfile (voqealardan olingan nusxa)
└── messaging/           consumer'lar, voqea DTOlari
```

Paket asosi: `uz.educentor.<servis>`. Maven `groupId`: `uz.educentor`.

### 3.5 Ma'lumotlar bazasi

Bitta `edu_Center` bazasi, har servisning o'z schema'si: `auth`, `academic`, `learning`, `media`, `billing`, `insight`, `notification`. Servis sozlamalari: `spring.flyway.schemas=<servis>`, `spring.flyway.default-schema=<servis>`, `spring.jpa.properties.hibernate.default_schema=<servis>`, `ddl-auto=validate`. JDBC URL: `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:edu_Center}`.

Umumiy qoidalar: PK `UUID`, har jadvalda `created_at`, `updated_at` (`BaseEntity`, JPA Auditing). Muhim joylarda `created_by` va `@Version`. Migratsiyalar `V{n}__{tavsif}.sql` ko'rinishida. Har servisda `outbox_events` va `processed_events` jadvallari bor. Voqealarni qabul qiluvchi servislarda `user_profiles(id, full_name, role, active)` jadvali ham bo'ladi.

| Schema | Jadval | Asosiy maydonlar |
|---|---|---|
| auth | users | full_name, phone (unique), email (unique), password_hash, role, active |
| auth | refresh_tokens | user_id, token_hash, expires_at, revoked |
| auth | parent_student (M:N) | parent_id, student_id; PK(parent_id, student_id) |
| academic | subjects | name (unique), description |
| academic | grading_schemes | code, name, config (jsonb) |
| academic | courses | subject_id, name, grading_scheme_id, weights (jsonb), monthly_price |
| academic | groups | course_id, teacher_id, name, room, capacity, enrolled_count, status, version |
| academic | group_schedules | group_id, weekday, start_time, end_time |
| academic | enrollments (M:N) | group_id, student_id, status (ACTIVE, FROZEN, LEFT), joined_at, left_at; unique(group_id, student_id) |
| academic | lessons | group_id, lesson_date, topic |
| academic | attendances | lesson_id, student_id, status (PRESENT, ABSENT, LATE), marked_by; unique(lesson_id, student_id) |
| learning | group_refs, group_students | voqealardan olingan nusxa: group_id, teacher_id, scheme_code, weights; group_id, student_id, status |
| learning | assignments | group_id, title, description, type, deadline, max_score, component (ASSIGNMENT, EXAM) |
| learning | submissions | assignment_id, student_id, version, text_content, link, file_key, submitted_at, is_late |
| learning | quizzes, questions, question_options | assignment_id, time_limit_min, max_attempts; quiz_id, text, order; question_id, text, is_correct |
| learning | quiz_attempts, attempt_answers | quiz_id, student_id, started_at, deadline_at, finished_at, score, status; attempt_id, question_id, option_id |
| learning | grades | student_id, group_id, component, source_type, source_id, value_percent, graded_by |
| learning | grade_history | grade_id, old_value, new_value, changed_by, changed_at |
| media | group_refs, group_students | voqealardan olingan nusxa |
| media | materials | group_id, lesson_id, title, file_key, content_type, size_bytes, uploaded_by |
| media | videos | group_id, lesson_id, title, source (UPLOAD, EXTERNAL_URL), file_key, external_url, duration_sec, status |
| media | video_progress | video_id, student_id, last_position_sec, max_watched_percent, completed; unique(video_id, student_id) |
| media | video_watch_buckets | video_id, minute_index, viewers |
| billing | enrollment_refs | enrollment_id, group_id, student_id, monthly_price, status, joined_at |
| billing | charges | enrollment_id, student_id, period (YYYY-MM), amount, discount_amount, due_date, status; unique(enrollment_id, period) |
| billing | payments | student_id, amount, method (CASH, CARD, TRANSFER), paid_at, received_by, idempotency_key (unique), note |
| billing | payment_allocations | payment_id, charge_id, amount |
| billing | discounts | student_id, type, percent, valid_from, valid_until |
| insight | attendance_stats | student_id, group_id, total, present, late, absent, consecutive_absent, percent |
| insight | grade_stats | student_id, group_id, average, count, last_values (jsonb), trend |
| insight | payment_status_view | student_id, period, status, debt_amount, overdue_days |
| insight | video_engagement | student_id, group_id, last_watched_at, completed_count |
| insight | risk_scores | student_id, group_id, week, score, level, reasons (jsonb) |
| notification | telegram_links | user_id, chat_id, link_code, linked_at |
| notification | notifications | user_id, channel, type, title, body, status, sent_at, read_at |

### 3.6 API

Hamma yo'llar gateway orqali `/api/v1` prefiksi bilan ochiladi. Ro'yxatlar `page`, `size`, `sort` parametrlarini qabul qiladi.

**auth-service**

| Metod | Yo'l | Rol |
|---|---|---|
| POST | /auth/login, /auth/refresh | ochiq |
| POST | /auth/logout | barcha |
| GET | /users/me | barcha |
| GET, POST | /users (filtr: role, active, q) | ADMIN |
| GET, PUT | /users/{id} | ADMIN |
| PATCH | /users/{id}/active | ADMIN |
| POST, DELETE | /users/{parentId}/children/{studentId} | ADMIN |
| GET | /users/{parentId}/children | ADMIN, PARENT (o'zi) |

**academic-service**

| Metod | Yo'l | Rol |
|---|---|---|
| GET, POST | /subjects | barcha / ADMIN |
| PUT, DELETE | /subjects/{id} | ADMIN |
| GET, POST | /grading-schemes | barcha / ADMIN |
| GET, POST | /courses (filtr: subjectId, q) | barcha / ADMIN |
| GET, PUT, DELETE | /courses/{id} | barcha / ADMIN |
| GET, POST | /groups (filtr: courseId, teacherId, status, q) | ADMIN, TEACHER / ADMIN |
| GET, PUT | /groups/{id} | ADMIN, TEACHER / ADMIN |
| PUT | /groups/{id}/schedule | ADMIN |
| GET | /groups/{id}/students (to'lov belgisi bilan) | ADMIN, TEACHER |
| POST | /groups/{id}/enrollments | ADMIN |
| DELETE | /groups/{id}/enrollments/{studentId} | ADMIN |
| PATCH | /enrollments/{id}/status | ADMIN |
| GET, POST | /groups/{id}/lessons | ADMIN, TEACHER |
| PUT | /lessons/{id} | TEACHER |
| GET, PUT | /lessons/{id}/attendance | TEACHER, ADMIN |
| GET | /students/{id}/attendance (filtr: groupId, from, to) | ADMIN, TEACHER, STUDENT, PARENT |

**learning-service**

| Metod | Yo'l | Rol |
|---|---|---|
| GET, POST | /groups/{id}/assignments | guruh a'zolari / TEACHER |
| GET, PUT, DELETE | /assignments/{id} | guruh a'zolari / TEACHER |
| POST | /assignments/{id}/submissions (multipart) | STUDENT |
| GET | /assignments/{id}/submissions (filtr: late, graded) | TEACHER |
| GET | /submissions/{id}/file | TEACHER, STUDENT (o'zi) |
| PUT | /submissions/{id}/grade | TEACHER |
| POST | /groups/{id}/grades (imtihon bahosi) | TEACHER |
| GET | /groups/{id}/gradebook | TEACHER, ADMIN |
| GET | /students/{id}/grades | ADMIN, TEACHER, STUDENT, PARENT |
| GET | /grades/{id}/history | ADMIN, TEACHER |
| POST | /assignments/{id}/quiz | TEACHER |
| GET | /quizzes/{id} (o'quvchiga to'g'ri javoblarsiz) | TEACHER, STUDENT |
| POST | /quizzes/{id}/attempts | STUDENT |
| PUT | /attempts/{id}/answers | STUDENT |
| POST | /attempts/{id}/submit | STUDENT |
| GET | /attempts/{id}/result | STUDENT, TEACHER |

**media-service**

| Metod | Yo'l | Rol |
|---|---|---|
| GET, POST | /groups/{id}/materials | guruh a'zolari / TEACHER, ADMIN |
| GET | /materials/{id}/download | guruh a'zolari |
| DELETE | /materials/{id} | TEACHER, ADMIN |
| GET, POST | /groups/{id}/videos | guruh a'zolari / TEACHER, ADMIN |
| GET | /videos/{id}/stream-url | guruh a'zolari |
| PUT | /videos/{id}/progress | STUDENT |
| GET | /videos/{id}/analytics | TEACHER, ADMIN |
| DELETE | /videos/{id} | TEACHER, ADMIN |

**billing-service**

| Metod | Yo'l | Rol |
|---|---|---|
| POST | /payments (`Idempotency-Key` sarlavhasi) | ADMIN |
| GET | /payments (filtr: studentId, from, to, method) | ADMIN |
| GET | /payments/{id}/receipt (PDF) | ADMIN, STUDENT (o'zi), PARENT |
| GET | /payments/status (filtr: groupId, period) | ADMIN, TEACHER (summasiz) |
| GET | /payments/debtors (filtr: groupId, period, minDays) | ADMIN |
| GET | /payments/debtors/export (Excel) | ADMIN |
| GET | /students/{id}/payments, /students/{id}/payment-calendar, /students/{id}/debt | ADMIN, STUDENT, PARENT |
| GET, POST | /tariffs | ADMIN |
| POST, DELETE | /discounts | ADMIN |

**insight-service va notification-service**

| Metod | Yo'l | Rol |
|---|---|---|
| GET | /dashboard/admin, /dashboard/teacher, /dashboard/student | mos rol |
| GET | /dashboard/parent/{studentId} | PARENT |
| GET | /groups/{id}/stats | ADMIN, TEACHER |
| GET | /students/{id}/stats | ADMIN, TEACHER, STUDENT, PARENT |
| GET | /reports/attendance (filtr: groupId, from, to) | ADMIN, TEACHER |
| GET | /risk/students (filtr: level, groupId) | ADMIN, TEACHER |
| GET | /students/{id}/risk | ADMIN, TEACHER |
| WS | /ws (STOMP, `/user/queue/updates`) | barcha |
| POST | /telegram/link-code | PARENT |
| POST | /telegram/webhook | Telegram (secret token sarlavhasi bilan) |
| GET | /notifications | barcha |
| PATCH | /notifications/{id}/read | barcha |

### 3.7 Xavfsizlik dizayni

- `auth-service` JWT (HS256) chiqaradi. Secret `.env` faylidagi `JWT_SECRET` dan olinadi. Claim'lar: `sub` (userId), `role`, PARENT uchun `children`.
- Gateway tokenni tekshiradi. Servislar ham `common-lib` dagi `JwtAuthenticationFilter` orqali tokenni qayta tekshiradi (zero trust).
- Rol tekshiruvi `@PreAuthorize`, egalik tekshiruvi esa alohida `AccessPolicy` klasslarida bajariladi (SRP), masalan `GroupAccessPolicy.assertTeacherOwns(groupId)`.
- Refresh token bazada hash ko'rinishida saqlanadi va har ishlatilganda almashtiriladi (rotation).
- Rate limit gateway'da (Redis): login uchun 5 so'rov/daqiqa (IP bo'yicha), qolganlari 100 so'rov/daqiqa (foydalanuvchi bo'yicha).
- CORS faqat frontend manzili uchun ochiq.

### 3.8 Javob va xatolik formati

```json
{ "success": true, "message": "OK", "data": { }, "errors": null, "timestamp": "2026-12-09T10:00:00Z" }
{ "success": false, "message": "Validation failed", "data": null,
  "errors": [ { "field": "capacity", "message": "must be greater than 0" } ], "timestamp": "..." }
```

Istisnolar va HTTP kodlar: `ResourceNotFoundException` → 404, `ConflictException` → 409, `BusinessException` → 400, `AccessDeniedException` → 403, validatsiya xatosi → 400, token yo'q yoki eskirgan → 401.

---

## 4. Amalga oshirish (SDLC: Implementation)

### 4.1 Repozitoriya tuzilmasi

```
D:\PROJECT\EDU_Centor\
├── pom.xml                       parent (packaging pom, modullar, dependencyManagement)
├── mvnw, mvnw.cmd, .mvn/
├── docker-compose.yml            infratuzilma va servislar
├── .env.example
├── .gitignore  .gitattributes  .editorconfig
├── README.md  CHANGELOG.md  TZ.md
├── .github/workflows/ci.yml
├── .run/                         IntelliJ run konfiguratsiyalari (har servis + "All services")
├── docs/
│   ├── architecture.md           sxema va qisqa tavsif
│   ├── events.md                 voqea shartnomalari
│   └── adr/                      0001-microservices.md, 0002-outbox.md, ...
├── common-lib/
├── api-gateway/
├── auth-service/
├── academic-service/
├── learning-service/
├── media-service/
├── billing-service/
├── insight-service/
├── notification-service/
└── frontend/                     React + Vite + TypeScript (9-bosqich)
```

Har servisda: `pom.xml`, `Dockerfile` (multi-stage, `eclipse-temurin:21`), `src/main/resources/application.yml`, `application-dev.yml`, `application-docker.yml`, `db/migration/`, `src/test/`.

### 4.2 Kodlash standartlari

- DTOlar Java `record`. Entity'larda `@Getter` va `@Setter`, `@Data` taqiqlanadi. `equals`/`hashCode` faqat `id` bo'yicha.
- `@Transactional` service qatlamida qo'yiladi, o'qish metodlari `readOnly = true`.
- Loglash SLF4J orqali, `System.out` taqiqlanadi. Parol, token va to'liq telefon raqami loglarga yozilmaydi.
- Magic number taqiqlanadi: konstantalar yoki `@ConfigurationProperties` ishlatiladi.
- Vaqt faqat `Clock` orqali olinadi (`LocalDate.now(clock)`).
- N+1 muammosining oldini olish uchun ro'yxatlarda `@EntityGraph` yoki fetch join ishlatiladi.
- Metod uzunligi taxminan 30 qatorgacha. Undan uzun bo'lsa, alohida klass yoki metodga ajratiladi.
- Har public API metodida Swagger annotatsiyalari bor: `@Operation`, `@ApiResponses`.

### 4.3 Git va GitHub ish tartibi

- Asosiy branch `main`. Har bosqich `feature/phase-N-<nom>` branch'ida bajariladi, CI yashil bo'lgach `main` ga merge qilinadi.
- Commit xabarlari Conventional Commits uslubida: `feat(academic): add atomic group capacity`, `test(billing): ...`, `docs: ...`, `chore: ...`, `fix: ...`, `refactor: ...`.
- Kichik va mantiqiy commitlar qilinadi. Har bosqich oxirida push va `v0.N.0` teg qo'yiladi.
- `.gitignore` ga quyidagilar kiradi: `target/`, `.idea/` (`.run/` kirmaydi), `*.iml`, `.env`, `node_modules/`, `dist/`, `*.log`.
- `.gitattributes`: `* text=auto eol=lf`, `*.cmd text eol=crlf`, `*.bat text eol=crlf`.

### 4.4 Bosqichlar

Har bosqich oxirida 0-bo'limdagi tsikl bajariladi.

**0-bosqich. Muhit va poydevor (`v0.0.0`)**

1. Muhitni tekshir: `java -version` (21), `git --version`, `gh auth status`, `docker version`. Biror narsa yetishmasa, foydalanuvchiga nima o'rnatish kerakligini ayt va kut.
2. `D:\PROJECT\EDU_Centor` papkasi yo'q bo'lsa, uni yarat. Bor bo'lsa, ichidagi `TZ.md` ni saqlab qol.
3. `git init`, `.gitignore`, `.gitattributes`, `.editorconfig`.
4. Parent `pom.xml` (groupId `uz.educentor`, artifactId `edu-centor`, Java 21, Spring Boot parent, Spring Cloud BOM, Testcontainers BOM, MapStruct, Lombok, JaCoCo) va Maven Wrapper.
5. Barcha modullarning skeleti: har birida bo'sh `Application` klassi va `contextLoads` testi.
6. `common-lib`: `ApiResponse`, `PageResponse`, xatolik klasslari, `GlobalExceptionHandler`, `BaseEntity`, `CorrelationIdFilter`, JWT filtri va `JwtProperties`, `EventEnvelope`, `EventPublisher`, `OutboxEvent`, `OutboxEventPublisher`, `OutboxRelay`, `IdempotentConsumer` bazasi, `FileStorage` va `PresignedUrlProvider` interfeyslari, `MinioFileStorage`.
7. `docker-compose.yml` (infratuzilma, PostgreSQL'siz), `.env.example`. Baza foydalanuvchi kompyuteridagi PostgreSQL'da: `edu_Center` yo'q bo'lsa `CREATE DATABASE "edu_Center";` bilan yaratiladi, bor bo'lsa tegilmaydi; schema'larni servislar Flyway orqali yaratadi.
8. `.github/workflows/ci.yml`: ubuntu, JDK 21, `./mvnw -B verify`.
9. `README.md` skeleti, `CHANGELOG.md`, `docs/architecture.md`, `docs/adr/0001-microservices.md`.
10. GitHub: `gh repo create EDU_Centor --public --source=. --remote=origin --push`.
11. `.run/` ichida IntelliJ run konfiguratsiyalari: har servis `dev` profili bilan va compound "All services".

*DoD:* `mvnw.cmd -B verify` yashil, `docker compose up -d` infratuzilmani ko'taradi (barcha konteynerlar healthy), repozitoriya GitHub'da, CI yashil, loyiha IntelliJ'da `pom.xml` orqali xatosiz ochiladi.

**1-bosqich. Auth va Gateway (`v0.1.0`)** — FR-01..03

- `auth-service`: foydalanuvchilar, login, refresh (rotation bilan), logout, ota-ona bog'lanishi, `user.*` va `parent.*` voqealari (outbox orqali), dev profilida seed admin.
- `api-gateway`: marshrutlar, JWT tekshiruvi, rate limit, umumiy Swagger (`springdoc` + har servisning `/v3/api-docs`), CORS.

*DoD:* Swagger'da login → Authorize → `/users/me` ishlaydi. Noto'g'ri rol bilan so'rov 403 qaytaradi. Testlar: login/refresh integratsion testi, refresh rotation testi, rol testlari.

**2-bosqich. academic-service (`v0.2.0`)** — FR-04..10, BR-01, BR-07

- Yo'nalish, baholash sxemasi, kurs, guruh, jadval, enrollment (atomar sig'im), dars, davomat.
- `user_profiles` replica jadvali. Voqealar: `group.*`, `enrollment.*`, `attendance.marked`.

*DoD:* **1 ta bo'sh o'ringa 50 ta parallel yozilish so'rovi testi** (`GroupCapacityConcurrencyTest`): aniq 1 ta muvaffaqiyat va 49 ta 409. Davomat ommaviy saqlanadi. Filtr va pagination ishlaydi.

**3-bosqich. learning-service (`v0.3.0`)** — FR-11..14, BR-08, BR-09, BR-12

- Vazifa, topshirish (MinIO, versiyalar, kechikish belgisi), test va urinishlar (server taymeri, avtomatik saqlash, avtomatik topshirish), baholar, baho tarixi, yakuniy baho.
- `GradingScheme` strategiyalari va `GradingSchemeRegistry`.

*DoD:* har sxema uchun parametrlangan contract test. Yakuniy baho testi. Takroriy topshirish testi. O'quvchi javobida to'g'ri variant yo'qligi testi.

**4-bosqich. billing-service (`v0.4.0`)** — FR-17, FR-18, BR-02..06, BR-13, BR-15

- Tarif, `MonthlyChargeScheduler`, `ChargeCalculator`, `PaymentAllocator`, `PaymentStatusResolver`, idempotent to'lov, chegirma, muzlatish, kvitansiya PDF (OpenPDF), Excel eksport (Apache POI). Har kuni 00:30 da holatlar qayta hisoblanadi va o'zgarganlari uchun `payment-status.changed` yuboriladi.

*DoD:* scheduler ikki marta ishlaganda bitta hisob yaratilishi testi. Bir xil `Idempotency-Key` bilan 2 ta so'rov yuborilganda 1 ta to'lov yozilishi testi. FIFO taqsimot testi. Proporsional summa testi. Har holat uchun `PaymentStatusResolver` testi.

**5-bosqich. media-service (`v0.5.0`)** — FR-15, FR-16, BR-11

- Material, video (yuklash yoki havola), imzolangan havola (10 daqiqa), Redis'da progress buferi va daqiqalik flush, `video_watch_buckets`, analitika, `video.watched` va `video.completed` voqealari.

*DoD:* guruhdan tashqaridagi foydalanuvchi 403 oladi. Davom ettirish pozitsiyasi to'g'ri qaytadi. 90% chegarasi testi. Hajm va MIME tekshiruvi testi.

**6-bosqich. insight-service (`v0.6.0`)** — FR-18..21, BR-07, BR-10

- Barcha voqealar consumer'lari, agregat jadvallar, 4 ta dashboard, hisobotlar, `RiskRule` implementatsiyalari va `RiskScoreCalculator`, haftalik scheduler, `risk.level-changed`, WebSocket (STOMP), Redis keshi.

*DoD:* bir voqea ikki marta kelganda agregat buzilmasligi testi. Har `RiskRule` uchun unit test. Davomat belgilangach dashboard bir necha soniyada yangilanadi (Testcontainers + ichki voqea endpointi orqali integratsion test).

**7-bosqich. notification-service (`v0.7.0`)** — FR-22

- Telegram bot (webhook, `link-code` orqali ota-onani ulash), `EmailSender` (dev'da MailHog), ilova ichidagi bildirishnomalar, voqealarga reaksiya: yangi vazifa, darsga kelmadi, qarz eslatmasi, to'lov tasdig'i, xavf `RED`, haftalik xulosa. Har `NotificationSender` `@Async` bilan ishlaydi, sozlangan `ThreadPoolTaskExecutor` va xatolar handler'i bilan.

*DoD:* `TELEGRAM_BOT_TOKEN` berilganda ota-ona Telegram'da xabar oladi. Token berilmagan bo'lsa, servis yiqilmaydi va xabarni faqat logga yozadi. Testlar soxta (mock) sender bilan.

**8-bosqich. Mustahkamlash (`v0.8.0`)**

- OpenTelemetry + Zipkin, Resilience4j (sinxron chaqiruvlar uchun), DLT tekshiruvi, JaCoCo ≥70%, barcha servislar Docker image'lari, to'liq `docker-compose.yml`.
- Dev seed ma'lumotlari: 3 ta yo'nalish (ingliz tili — CEFR, matematika — POINTS_100, Java — PASS_FAIL), har birida guruh, ustoz, 8–10 o'quvchi, ota-onalar, davomat, baholar, to'lovlar va qarzdorlar. Demo akkauntlar README'da.
- `docs/events.md`, ADR'lar va README yakunlanadi.

*DoD:* `docker compose up -d --build` bilan hamma narsa ko'tariladi. Zipkin'da bitta so'rovning servislar bo'ylab yo'li ko'rinadi. 11.1-demo senariysi backend + Swagger orqali o'tadi.

**9-bosqich. Frontend (`v1.0.0`)**

- `frontend/`: React + Vite + TypeScript, router, gateway OpenAPI'dan typed klient, JWT va refresh oqimi, responsive UI.
- Ekranlar: login, 4 rol uchun dashboardlar, guruhlar va o'quvchilar (to'lov belgisi bilan), davomat jadvali, vazifalar va topshirish, test topshirish (taymer bilan), baholar jadvali, video pleyer (progress bilan), to'lovlar va qarzdorlar, xavf radari, bildirishnomalar.
- `docker-compose.yml` ga frontend (nginx) qo'shiladi.

*DoD:* demo senariysi brauzerda to'liq o'tadi. Ekranlar telefon o'lchamida ham to'g'ri ko'rinadi.

---

## 5. Test (SDLC: Testing)

| Daraja | Vosita | Nima tekshiriladi |
|---|---|---|
| Unit | JUnit 5, Mockito, AssertJ | `*Calculator`, `*Resolver`, `GradingScheme`, `RiskRule`, service mantig'i (`Clock.fixed` bilan) |
| Contract | parametrlangan testlar | barcha `GradingScheme` va `FileStorage` implementatsiyalari bir xil shartnomaga amal qilishi (LSP) |
| Integratsion | Spring Boot Test, Testcontainers (PostgreSQL, Redis, MinIO) | repository'lar, migratsiyalar, controller'lar (MockMvc), outbox → relay → `/internal/events` → consumer zanjiri |
| Parallellik | `ExecutorService` + `CountDownLatch` | guruh sig'imi (BR-01), to'lov idempotentligi (BR-06) |
| Xavfsizlik | MockMvc + `@WithMockUser` yoki haqiqiy JWT | har rol va egalik qoidasi uchun 401 va 403 |
| Qabul (E2E) | 11.1-senariy bo'yicha qo'lda tekshiruv | butun tizim Docker Compose'da |

Test nomlash: `methodName_condition_expectedResult`. Har bosqich DoD'idagi testlar majburiy.

---

## 6. Joylashtirish (SDLC: Deployment)

- **Ma'lumotlar bazasi:** kompyuterdagi PostgreSQL, `edu_Center` bazasi, servislar bo'yicha schema'lar (ADR 0004). Ulanish ma'lumotlari faqat `.env` da. Integratsion testlar haqiqiy bazaga tegmaydi, Testcontainers PostgreSQL'da ishlaydi.
- **Lokal ishlab chiqish:** `docker compose up -d redis minio zipkin mailhog`, servislar IntelliJ'dan `.run/` konfiguratsiyalari orqali (`dev` profili) ishga tushadi.
- **To'liq ishga tushirish:** `copy .env.example .env` (DB_* qiymatlarini to'ldirish) → `docker compose up -d --build` → Swagger: `http://localhost:8080/swagger-ui.html`, frontend: `http://localhost:3000`.
- Healthcheck'lar va `depends_on: condition: service_healthy` sozlanadi.
- **CI:** har push va PR da `./mvnw -B verify` ishga tushadi. 9-bosqichdan keyin frontend uchun `npm ci && npm run build` ham qo'shiladi.
- Versiyalash: SemVer. Teglar `v0.N.0`, yakuniy versiya `v1.0.0`.

---

## 7. Qo'llab-quvvatlash (SDLC: Maintenance)

- `README.md`: loyiha haqida, arxitektura, texnologiyalar, ishga tushirish, demo akkauntlar, Swagger havolasi, tuzilma, testlarni ishga tushirish.
- `CHANGELOG.md`: har versiya uchun Added, Changed, Fixed bo'limlari.
- `docs/adr/`: har muhim qaror uchun ADR (kontekst, qaror, oqibatlar).
- `docs/events.md`: voqealar shartnomasi. Voqea o'zgarsa, `version` maydoni oshiriladi.
- Kuzatuv: `/actuator/health` va `/actuator/info`, Zipkin, `outbox_deliveries` jadvali (PENDING/FAILED), strukturali loglar.
- Yangi baholash sxemasi, xavf qoidasi yoki bildirishnoma kanali mavjud kodni o'zgartirmasdan, yangi klass sifatida qo'shiladi (OCP).

---

## 8. PDP talablariga moslik

| PDP talabi | Qayerda bajariladi |
|---|---|
| JWT login, rollar | FR-01..03, 3.7 |
| Kurslar va guruhlar, Enrollment (M:N), sig'im | FR-04..08, BR-01 |
| Davomat, avtomatik foiz | FR-10, BR-07 |
| Vazifa va topshirish, fayl upload | FR-11, FR-12, NFR-09 |
| Baholar, avtomatik o'rtacha | FR-13, FR-14, BR-08 |
| Dars materiallari | FR-15, FR-16 |
| To'lovlar va qarzdorlik | FR-17, FR-18, BR-02..06 |
| Hisobotlar, ko'p rolli dashboard | FR-19, FR-20 |
| O'quvchi va ota-ona kabineti | FR-19, FR-22 |
| Controller → Service → Repository, DTO, bir xil javob | NFR-02, NFR-03, 3.8 |
| Spring Security, BCrypt, rol ruxsati | 3.7 |
| Validatsiya va global xatoliklar | NFR-04 |
| Pagination, sorting, filtr | NFR-05, 3.6 |
| Swagger va JWT Authorize | NFR-06 |
| Audit, M:N, One-to-Many, Flyway | 3.5 |
| ≥3 rol, ≥7 entity, 25–30 endpoint, statistika endpoint, murakkab mantiq | 4 rol, 30+ jadval, 80+ endpoint, 4 dashboard, BR-01..15 |
| GitHub, README, Swagger, frontend | 4.3, 6, 7, 9-bosqich |

---

## 9. Atamalar

| Atama | Ma'nosi |
|---|---|
| Outbox | voqeani biznes ma'lumoti bilan bitta tranzaksiyada saqlab, keyin brokerga yuborish usuli. Voqea yo'qolmasligini kafolatlaydi |
| Idempotent | bir xil so'rov yoki voqea necha marta kelsa ham natija bir xil bo'ladi |
| Replica jadvali | boshqa servis ma'lumotining voqealar orqali to'ldiriladigan lokal nusxasi |
| DLT | Dead Letter Topic: qayta ishlab bo'lmagan xabarlar navbati |
| ADR | Architecture Decision Record: arxitektura qarorining qisqa yozuvi |
| DoD | Definition of Done: bosqich tayyorligining tekshiriladigan mezoni |

---

## 10. Tartib va cheklovlar xulosasi

1. Bosqichlar 0 dan 9 gacha ketma-ket bajariladi. Har birining oxirida test, commit, push va teg.
2. SOLID qoidalari (3.3) va qatlamlar (3.4) har bosqichda tekshiriladi. Kodni ko'rib chiqishda birinchi navbatda shular baholanadi.
3. QR davomat, Payme/Click, mobil ilova va Kubernetes qilinmaydi.

## 11. Qabul qilish

### 11.1 Demo senariysi

1. Admin uchta yo'nalishni ko'rsatadi: ingliz tili (CEFR), matematika (100 ball), Java (o'tdi/o'tmadi). Hammasi bir xil kodda, faqat sozlamalari farq qiladi.
2. Oxirgi bo'sh o'ringa ikki so'rov bir vaqtda yuboriladi: biri o'tadi, ikkinchisi 409 oladi.
3. Ustoz davomatni belgilaydi, dashboard yangilanadi.
4. Ustoz video yuklaydi. O'quvchi uni ko'radi, to'xtatadi va qayta ochganda shu joydan davom etadi. Ustoz tashlab ketish grafigini ko'radi.
5. O'quvchi vazifa yuklaydi va test topshiradi. Yakuniy baho kurs sxemasida chiqadi.
6. Qarzdor o'quvchida qizil belgi turadi, ota-onaga Telegram xabari keladi. Admin to'lovni kiritadi (takroriy so'rov bir marta yoziladi), holat jonli ravishda yashilga o'tadi.
7. Ketma-ket 3 dars qoldirgan va qarzi bor o'quvchi xavf radarida `RED` ga o'tadi, ustoz va ota-onaga xabar ketadi.
8. Zipkin'da bitta so'rovning servislar bo'ylab yo'li ko'rsatiladi.

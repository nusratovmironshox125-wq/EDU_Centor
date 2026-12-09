# ADR 0010: Kuzatuv, barqarorlik, Docker va demo ma'lumotlar

- Holat: qabul qilingan; Kafka'ga oid qismlar (trace Kafka sarlavhasi orqali, DLT, "OpenFeign qo'shilmadi") [ADR 0012](0012-outbox-delivery-over-openfeign.md) bilan o'zgargan: endi `traceparent` relay'ning HTTP so'roviga qo'yiladi, DLT o'rnida `outbox_deliveries.status = FAILED`
- Sana: 2026-12-09

## Kontekst

8-bosqich (NFR-08, NFR-10, NFR-11, NFR-13): OpenTelemetry + Zipkin, sinxron chaqiruvlar uchun Resilience4j, DLT tekshiruvi, JaCoCo ≥70%, barcha servislar Docker'da va dev seed ma'lumotlari. DoD: Zipkin'da bitta so'rovning servislar bo'ylab yo'li ko'rinishi kerak. TZ bir nechta tafsilotni ochiq qoldiradi.

## Qaror

- **Tracing.** Micrometer Tracing + OpenTelemetry bridge, eksport Zipkin'ga (`ZIPKIN_ENDPOINT`, docker'da `http://zipkin:9411`). Gateway trace'ni servislarga HTTP sarlavhasi orqali uzatadi. Servislar orasidagi asosiy yo'l Kafka, lekin voqea outbox relay orqali keyinroq yuboriladi va so'rovning trace'i o'sha paytda yo'q. Shuning uchun `outbox_events.trace_parent` ustuni qo'shildi: voqea saqlanayotganda joriy W3C `traceparent` yoziladi, relay uni Kafka xabariga `traceparent` sarlavhasi bilan qo'yadi, consumer'larda `spring.kafka.listener.observation-enabled` trace'ni davom ettiradi. Natijada davomat belgilash bitta trace'da `api-gateway → academic-service → insight-service, notification-service` bo'lib ko'rinadi. Producer observation yoqilmagan, aks holda relay o'z (bo'sh) kontekstini yozib yuborardi. Loglarda Spring Boot'ning standart `traceId-spanId` maydoni bor, `correlationId` ham qoladi.
- **Sinxron chaqiruvlar.** Servislar bir-birini to'g'ridan-to'g'ri chaqirmaydi (hammasi Kafka orqali), shuning uchun OpenFeign qo'shilmadi. Sinxron chaqiruvlar ikkita: gateway → servis va notification → Telegram Bot API. Gateway'da har servis uchun Spring Cloud CircuitBreaker (Resilience4j) va vaqt chegarasi; xatoda `forward:/fallback/{service}` umumiy JSON formatida `503` qaytaradi. Fayl yuklaydigan marshrutlarga uzunroq chegara (learning 2 daqiqa, media 15 daqiqa). Telegram'da `@Retry` (3 urinish, eksponensial kutish, faqat tarmoq xatosi va 5xx/429) va `@CircuitBreaker` (4xx hisobga olinmaydi). Telegram xatosi URL'siz qayta tashlanadi, chunki URL ichida bot tokeni bor.
- **DLT.** `DefaultErrorHandler` (1-bosqichdan) 3 marta qayta urinib `<topic>.DLT` ga yozadi. Haqiqiy Kafka bilan integratsion test qo'shildi: buzuq xabar DLT'ga tushadi va keyingi xabar ishlanadi.
- **JaCoCo.** Har modulda `**/service/**` va `**/domain/**` klasslarining qatorlar qamrovi ≥70% (`jacoco.minimum-line-coverage`), `verify` da tekshiriladi. Controller, konfiguratsiya va DTO'lar hisobga kirmaydi (ular integratsion testlarda ishlaydi, lekin talab qatlamlarga qo'yilgan).
- **Docker.** Har servis Dockerfile'ining build bosqichi bir xil (`COPY . .` va butun loyihani yig'ish), shuning uchun BuildKit loyihani bir marta yig'adi; Maven keshi `--mount=type=cache`. `.dockerignore` `.env` ni build kontekstiga kiritmaydi. Compose'da tashqariga faqat gateway porti (8080) ochiq; infratuzilma portlari faqat `127.0.0.1` da (IntelliJ'dan ishlash uchun). Servislar kompyuterdagi PostgreSQL'ga `host.docker.internal` orqali ulanadi (ADR 0004). Healthcheck: `/actuator/health/readiness`.
- **Demo ma'lumotlar.** Alohida `dev-seeder` moduli ma'lumotlarni servislarning REST API'lari orqali yuklaydi (gateway'ni chetlab, rate limit tufayli). SQL skript ishlatilmadi: har servis o'z ma'lumotini oddiy yo'l bilan oladi (Kafka voqealari, replikalar, outbox), shuning uchun demo boshqa servislardagi bog'liqliklarni ham to'g'ri to'ldiradi. Kafka orqali kelishi kerak bo'lgan ma'lumotni kutish uchun chaqiruvlar `patience` (120 s) davomida qayta uriniladi. Seeder `+998901000001` mavjud bo'lsa hech narsa qilmaydi. Barcha demo parollar `.env` dagi `DEMO_PASSWORD` dan olinadi, repozitoriyada parol yo'q.
- **Billing ishlarini qo'lda ishga tushirish.** O'tgan oylar uchun hisob (qarzdorlarni ko'rsatish uchun) faqat oylik scheduler orqali yaratilardi. ADMIN uchun `POST /api/v1/billing/charges?period=` (kelajakdagi oy rad etiladi) va `POST /api/v1/billing/statuses/recalculate` qo'shildi; ikkalasi idempotent va server to'xtab qolgandan keyin ham foydali.
- **CI.** Maven Central `429` xatolari uchun `.mvn/maven.config` da qayta urinish sozlamalari va `actions/cache` `restore-keys` bilan (versiya o'zgarganda kesh yo'qolmaydi). CI'da Docker image'lar ham yig'iladi.

## Oqibatlar

- Zipkin'da so'rov va undan kelib chiqqan Kafka ishlovlari bitta trace'da.
- Servis ishlamay qolsa foydalanuvchi tez va tushunarli `503` oladi; Telegram nosozligi boshqa kanallarga ta'sir qilmaydi.
- Yangi demo ma'lumot qo'shish uchun `DemoData` ni o'zgartirish yetarli; u I/O'siz va unit test bilan.

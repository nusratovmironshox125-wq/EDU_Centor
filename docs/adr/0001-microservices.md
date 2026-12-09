# ADR 0001: Mikroservis arxitekturasi

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

TZ (3.1) platformani 7 ta biznes servis, API gateway va umumiy kutubxonaga bo'lishni talab qiladi. Har servis o'z bazasiga ega bo'lishi, servislar asosan Kafka voqealari orqali bog'lanishi kerak.

## Qaror

- Bitta Git repozitoriyasida Maven multi-module loyiha: parent POM, `common-lib`, `api-gateway` va 7 ta servis.
- Har servis alohida Spring Boot ilovasi, alohida Flyway migratsiyalari. Ma'lumotlar: bitta `edu_Center` bazasida har servisning o'z schema'si ([ADR 0004](0004-single-database-schema-per-service.md); dastlab har servisga alohida baza rejalashtirilgan edi).
- Kesishuvchi masalalar (javob formati, xatoliklar, JWT, audit, outbox, fayl saqlash) `common-lib` da Spring Boot auto-configuration sifatida beriladi. Servis faqat bog'liqlikni qo'shadi.
- Gateway reaktiv Spring Cloud Gateway; u servlet asosidagi `common-lib` ga bog'liq emas.
- Versiyalar: Spring Boot 3.5.x (3.x liniyasining eng so'nggi barqaror versiyasi, TZ NFR-01), unga mos Spring Cloud 2025.0.x.

## Oqibatlar

- Bitta `mvnw verify` hamma modulni quradi va tekshiradi; IntelliJ loyihani `pom.xml` orqali ochadi.
- `common-lib` o'zgarishi hamma servisga ta'sir qiladi, shuning uchun uning testlari majburiy.
- Servislar mustaqil Docker image sifatida quriladi (har modulda `Dockerfile`).

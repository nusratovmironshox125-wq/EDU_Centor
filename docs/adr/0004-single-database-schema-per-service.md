# ADR 0004: Bitta baza, servislar bo'yicha schema

- Holat: qabul qilingan
- Sana: 2026-12-09
- O'zgartiradi: ADR 0001 dagi "har servisga alohida baza" bandini

## Kontekst

Dastlabki TZ har servis uchun Docker'dagi PostgreSQL konteynerida alohida baza (`auth_db` … `notification_db`) ko'zda tutgan edi. Foydalanuvchi loyihani o'z kompyuteridagi PostgreSQL'ga, bitta `edu_Center` bazasiga ulashni so'radi.

## Qaror

- Baza: kompyuterdagi PostgreSQL, bitta `edu_Center` bazasi (nom aynan shu yozilishda; SQL'da qo'shtirnoq bilan: `CREATE DATABASE "edu_Center";`).
- Har servis o'z schema'sida ishlaydi:

  | Servis | Schema |
  |---|---|
  | auth-service | `auth` |
  | academic-service | `academic` |
  | learning-service | `learning` |
  | media-service | `media` |
  | billing-service | `billing` |
  | insight-service | `insight` |
  | notification-service | `notification` |

- Sozlamalar (`application.yml`): `spring.flyway.schemas`, `spring.flyway.default-schema`, `spring.jpa.properties.hibernate.default_schema` = servis schema'si; `ddl-auto=validate`. Qo'shimcha ravishda `spring.datasource.hikari.schema` ham shu schema'ga qo'yiladi, shunda native SQL ham o'z schema'sida ishlaydi. Native so'rovlarda jadval nomi oldidan `{h-schema}` yoziladi.
- Schema'ni servisning o'zi Flyway orqali yaratadi; `flyway_schema_history` ham shu schema ichida.
- JDBC URL: `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:edu_Center}`. Login va parol faqat `.env` da (`DB_USERNAME`, `DB_PASSWORD`); `dev` profili `.env` ni loyiha ildizidan o'qiydi.
- Docker Compose'da PostgreSQL konteyneri va `init-databases.sql` yo'q. Docker ichidagi servislar hostdagi bazaga `DB_HOST=host.docker.internal` orqali ulanadi (Linux'da `extra_hosts: host.docker.internal:host-gateway`).
- Integratsion testlar haqiqiy `edu_Center` bazasiga tegmaydi: avvalgidek Testcontainers PostgreSQL'da ishlaydi.

## Qoidalar

- Servis faqat o'z schema'siga yozadi va boshqa servis schema'sini o'qimaydi. Schema'lar orasida foreign key yo'q, bog'lanish faqat UUID va voqealar orqali (3.2).
- Boshqa servis ma'lumoti kerak bo'lsa, voqealardan to'ldirilgan replica jadvali o'z schema'sida saqlanadi.

## Oqibatlar

- Bitta PostgreSQL serveri va bitta baza boshqarish va zaxira nusxa olishni soddalashtiradi.
- Izolyatsiya texnik emas, kelishuvga asoslangan: hamma servis bir xil foydalanuvchi bilan ulanadi. Kelajakda kerak bo'lsa, har servisga faqat o'z schema'siga huquqli alohida PostgreSQL foydalanuvchisi beriladi — kod o'zgarmaydi, faqat `.env`.
- Servisni keyinchalik alohida bazaga ko'chirish oson: schema butunligicha boshqa bazaga o'tkaziladi.

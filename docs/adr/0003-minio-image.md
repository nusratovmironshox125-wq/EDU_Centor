# ADR 0003: MinIO Docker image

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

TZ fayllarni MinIO'da saqlashni talab qiladi (NFR-09). Rasmiy `minio/minio` image'lari Docker Hub'da endi chop etilmaydi va yuklab bo'lmaydi.

## Qaror

`docker-compose.yml` va Testcontainers testlarida MinIO'ning jamoa tomonidan qo'llab-quvvatlanadigan yig'masi — `pgsty/minio` ishlatiladi, aniq versiya tegi bilan (`RELEASE.2026-08-04T00-00-00Z`). U MinIO bilan bir xil S3 API, port va `mc` vositasiga ega.

Kod faqat `FileStorage` va `PresignedUrlProvider` interfeyslariga bog'liq, `MinioFileStorage` esa standart MinIO Java klientidan foydalanadi. Image almashtirilsa, kod o'zgarmaydi.

## Oqibatlar

- Image boshqa manbaga almashtirilishi kerak bo'lsa, faqat `docker-compose.yml` va `MinioFileStorageContractTest` dagi image nomi o'zgaradi.
- `FileStorage` contract testi har qanday S3 mos server bilan ishlashni tekshiradi.

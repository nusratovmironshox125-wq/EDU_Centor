# ADR 0011: React veb-ilova

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

9-bosqich: to'rt rol (admin, ustoz, o'quvchi, ota-ona) uchun veb-ilova, telefonda ham ishlashi kerak. TZ texnologiyani (React) va sahifalarni belgilaydi, lekin token saqlash, API mijoz, deploy va real vaqt yangilanishi tafsilotlarini ochiq qoldiradi.

## Qaror

- **Stek.** React 19, Vite, TypeScript (strict), React Router 7, TanStack Query (server holati, kesh va qayta yuklash). UI kutubxonasi ishlatilmadi: bitta `styles.css` va kichik komponentlar (`Card`, `Table`, `Tabs`, SVG `BarChart`) — bog'liqlik kam, build kichik (~120 KB gzip).
- **Tiplangan API.** `openapi-typescript` gateway'ning `/v3/api-docs/<servis>` hujjatlaridan `src/api/schema/*.ts` ni yaratadi, `openapi-fetch` ular bilan tiplangan mijoz beradi. Backend DTO o'zgarsa `npm run api:generate` va `tsc` xatoni darhol ko'rsatadi. Fayllar repozitoriyada saqlanadi, shuning uchun build backend'siz ishlaydi. Buning uchun backend'da sahifalash parametrlari `@ParameterObject` bilan, javob turi `application/json` qilib belgilandi.
- **Tokenlar.** Access token (15 daqiqa) faqat xotirada — XSS bo'lsa ham `localStorage` dan o'g'irlanmaydi. Refresh token `localStorage` da, sahifa yangilanganda sessiya tiklanishi uchun (refresh token har ishlatilganda almashadi va qayta ishlatilsa barcha tokenlar bekor bo'ladi, 1-bosqich). HttpOnly cookie varianti gateway va auth-service'da CSRF himoyasini talab qilardi; oddiyroq yo'l tanlandi. `401` kelsa ilova tokenni bir marta yangilab so'rovni takrorlaydi; parallel so'rovlar bitta yangilashni kutadi; refresh rad etilsa kirish sahifasiga qaytadi.
- **Bitta manzil.** Brauzer faqat ilova manzili bilan gaplashadi: dev'da Vite proxy, Docker'da nginx `/api` va `/ws` ni `api-gateway:8080` ga uzatadi. CORS kerak emas, WebSocket origin tekshiruvi `FRONTEND_ORIGIN` (standart `http://localhost:3000`) bilan mos. Nginx video yuklash uchun 520 MB gacha so'rovni qabul qiladi va buferlamaydi. Compose'da tashqariga veb-ilova (3000) va gateway (8080) ochiq.
- **Jonli yangilanish.** STOMP (`@stomp/stompjs`) `/ws` ga access token bilan ulanadi, `/user/queue/updates` dan kelgan voqea tegishli so'rovlarni qayta yuklaydi (davomat, baho, to'lov, xavf, xabarlar). Ulanish holati yuqori panelda nuqta bilan ko'rinadi.
- **Video.** Yuklangan video HTML5 pleerda (MinIO presigned URL), YouTube va Vimeo o'z player API'lari bilan — shunda joriy pozitsiya ma'lum. O'quvchi uchun pozitsiya har 10 soniyada va sahifadan chiqishda yuboriladi, keyingi safar `resumePositionSec` dan davom etadi.
- **To'lov.** Har to'ldirilgan forma uchun yangi `Idempotency-Key` (`crypto.randomUUID()`), muvaffaqiyatdan keyin almashadi: ikki marta bosish yoki tarmoq xatosidan keyingi qayta urinish ikkinchi to'lov yaratmaydi (BR-06).
- **Test.** Taymer serverda (`secondsLeft`), sahifa faqat ko'rsatadi va 0 bo'lganda topshiradi. Har javob darhol saqlanadi. Backend'ga o'quvchi vazifadan testni topishi (`GET /assignments/{id}/quiz`) va o'z javoblarini ko'rishi (`GET /assignments/{id}/submissions/mine`) uchun ikki endpoint qo'shildi.
- **Rollar.** Menyu va marshrutlar rolga qarab ko'rsatiladi, lekin bu faqat qulaylik: har so'rovni backend o'zi tekshiradi. Ustoz to'lov summalarini ko'rmaydi, faqat rangli belgi (BR-15).
- **Testlar.** Vitest + Testing Library: formatlash, token yangilash mantig'i, kirish oqimi va rol menyusi, test tuzish formasi. To'liq oqimlar (vazifa topshirish, baholash, test, to'lov) demo ma'lumotlar bilan brauzerda qo'lda tekshirildi.

## Oqibatlar

- Backend API o'zgarsa tiplarni qayta yaratish kerak; CI'dagi `npm run build` mos kelmaslikni ushlaydi.
- Refresh token `localStorage` da: XSS bo'lsa uzoq muddatli sessiya o'g'irlanishi mumkin; buning oldini olish uchun React avtomatik ekranlashi ishlatiladi, `dangerouslySetInnerHTML` yo'q.
- Risk sabablarining backend'dagi inglizcha `detail` matni ko'rsatilmaydi, faqat o'zbekcha sabab nomi va ball.

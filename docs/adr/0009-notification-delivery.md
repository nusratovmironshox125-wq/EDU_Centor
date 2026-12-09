# ADR 0009: Bildirishnomalarni yuborish

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

notification-service boshqa servislar voqealariga qarab ota-ona, o'quvchi va ustozga ilova ichida, Telegram va email orqali xabar yuboradi (FR-22). DoD: Telegram token bo'lmasa servis yiqilmasligi, bir voqea ikki marta kelsa xabar bir marta ketishi kerak. TZ Telegram bilan bog'lash usulini va xatolarni qayta urinishni aniq aytmaydi.

## Qaror

- **Voqea → xabar.** Har voqea turi uchun alohida `EventReaction` (OCP). `NotificationEventRouter` reaksiyalarni `eventType` bo'yicha guruhlaydi, `IdempotentConsumer` tranzaksiyasi ichida xabarlarni `PENDING` holatda saqlaydi. Takroriy voqea `processed_events` orqali o'tkazib yuboriladi.
- **Kanal.** Har kanal `NotificationSender` (`IN_APP`, `TELEGRAM`, `EMAIL`). `NotificationPlanner` foydalanuvchiga yetib bo'lmaydigan kanalni (Telegram ulanmagan, email yo'q) xabar yaratilishidan oldin olib tashlaydi. Har kanal uchun alohida qator saqlanadi, shuning uchun har birining natijasi ko'rinadi.
- **Asinxron yuborish.** Tranzaksiya tugagach (`AFTER_COMMIT`) `NotificationDispatcher` xabarni o'z kanaliga beradi; sender `notificationExecutor` da ishlaydi va natijani yangi tranzaksiyada yozadi: `SENT`, `SKIPPED` (token yoki pochta serveri yo'q) yoki `FAILED` (xato matni bilan). Kafka consumer tashqi API ni kutmaydi.
- **Qayta urinish.** Bu bosqichda avtomatik qayta urinish yo'q: `FAILED` xabar saqlanadi va logga yoziladi. Resilience4j bilan qayta urinish 8-bosqichda qo'shiladi.
- **Telegram bilan bog'lash.** Ota-ona ilovada 8 belgili bir martalik kod oladi (15 daqiqa, `0/O` va `1/I` siz) va botga `/start KOD` yuboradi. Webhook `X-Telegram-Bot-Api-Secret-Token` sarlavhasi bilan tekshiriladi (`MessageDigest.isEqual`); secret bo'sh bo'lsa webhook o'chiq (403). Bitta chat bitta foydalanuvchiga: boshqa ota-ona shu chatni ulasa, chat yangisiga o'tadi. Long polling ishlatilmaydi.
- **Token bo'lmasa.** `TelegramClient` bean'i token bo'lsa `HttpTelegramClient`, bo'lmasa `LoggingTelegramClient` (xabar logga yoziladi, holat `SKIPPED`). Email uchun `JavaMailSender` bo'lmasa ham shunday.
- **Matnlar** o'zbek tilida, summa `1 250 000` ko'rinishida, sana `dd.MM.yyyy`, vaqt `Asia/Tashkent`.
- **Ilova ichidagi xabarlar** faqat egasiga ko'rinadi; boshqa birovning xabari 404 qaytaradi (mavjudligi ham oshkor qilinmaydi).

## Oqibatlar

- Yangi voqea uchun xabar — yangi `EventReaction` klassi; yangi kanal — yangi `NotificationSender`. Mavjud kod o'zgarmaydi.
- Telegram yoki SMTP ishlamay qolsa boshqa kanallar va Kafka consumer to'xtamaydi.

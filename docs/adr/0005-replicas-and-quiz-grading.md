# ADR 0005: Umumiy replika jadvallari va test bahosi

- Holat: qabul qilingan
- Sana: 2026-12-09

## Kontekst

TZ (3.2, 3.5) bo'yicha learning, media, billing va insight servislari guruh va o'quvchi ma'lumotini o'zidagi nusxadan (replica) o'qiydi. Bu nusxani har servisda alohida yozish kodni takrorlaydi. Bundan tashqari TZ quyidagilarni aniq aytmaydi:

1. Test (QUIZ) bir nechta urinishga ruxsat bersa, qaysi urinish baho bo'ladi.
2. `assignments.component` faqat `ASSIGNMENT` va `EXAM` deb yozilgan, lekin yakuniy baho formulasida `QUIZ` komponenti ham bor (BR-08).

## Qaror

- `common-lib` da ikkita replika bor va ular sozlama bilan yoqiladi:
  - `educentor.replica.users=true`: `user_profiles`, `parent_children` (`edu.user` voqealaridan).
  - `educentor.replica.groups=true`: `group_refs`, `group_students` (`edu.group` va `edu.enrollment` voqealaridan). Guruh replikasida baholash sxemasi, uning `config` i, komponent vaznlari va oylik narx ham saqlanadi.
- Jadvallar har servisning o'z schema'sida, migratsiyasi servisning o'zida. Voqealar `IdempotentConsumer` orqali qayta ishlanadi.
- Egalik tekshiruvi (`GroupAccessGuard`) ham `common-lib` da: admin, guruh ustozi, guruhning faol o'quvchisi va uning ota-onasi.
- Test bahosi: o'quvchining yakunlangan urinishlari ichidagi **eng yuqori** natija. Baho `QUIZ` komponentiga yoziladi.
- `QUIZ` turidagi vazifa doim `QUIZ` komponentiga kiradi. Boshqa turdagi vazifalar `ASSIGNMENT` (standart) yoki `EXAM` bo'ladi.
- Testda har savolning aniq bitta to'g'ri varianti bor (bitta javobli test).

## Oqibatlar

- Yangi servis replikani bitta sozlama va bitta migratsiya bilan oladi.
- Replikaga kelgan ma'lumot biroz kechikishi mumkin (eventual consistency): guruh yaratilgandan keyin bir necha soniya ichida learning-service uni ko'radi.

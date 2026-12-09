# Voqealar shartnomasi

Bu hujjat servislar orasidagi shartnoma. Voqea `payload` tuzilmasi o'zgarsa, `version` oshiriladi.
Har voqeaning `payload` maydonlari tegishli bosqichda shu yerga yoziladi.

## Konvert (`EventEnvelope`)

```json
{
  "eventId": "UUID",
  "eventType": "user.created",
  "version": 1,
  "occurredAt": "2026-12-09T10:00:00Z",
  "producer": "auth-service",
  "aggregateId": "UUID",
  "payload": { }
}
```

Kafka kaliti: `studentId` yoki `aggregateId`. Qayta ishlab bo'lmagan xabarlar 3 urinishdan keyin `<topic>.DLT` ga tushadi. Xabar sarlavhasida `traceparent` (W3C) bo'lishi mumkin: u voqeani yaratgan so'rovning trace'i, consumer shu trace'ni davom ettiradi (ADR 0010).

## Topiclar

| Topic | Voqea | Yuboradi | Tinglaydi |
|---|---|---|---|
| `edu.user` | `user.created`, `user.updated`, `parent.linked`, `parent.unlinked` | auth | barcha servislar |
| `edu.group` | `group.created`, `group.updated` | academic | learning, media, billing, insight, notification |
| `edu.enrollment` | `enrollment.created`, `enrollment.status-changed` | academic | learning, media, billing, insight, notification |
| `edu.attendance` | `attendance.marked` | academic | insight, notification |
| `edu.learning` | `assignment.created`, `submission.created`, `grade.assigned` | learning | insight, notification |
| `edu.billing` | `payment.received`, `payment-status.changed` | billing | insight, notification |
| `edu.video` | `video.watched`, `video.completed` | media | insight |
| `edu.insight` | `risk.level-changed`, `weekly-report.ready` | insight | notification |

## Payload'lar

### `edu.user` (auth-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `user.created`, `user.updated` | `userId` | `userId` | `{ "userId": UUID, "fullName": string, "email": string\|null, "role": "ADMIN\|TEACHER\|STUDENT\|PARENT", "active": boolean }` |
| `parent.linked`, `parent.unlinked` | `studentId` | `parentId` | `{ "parentId": UUID, "studentId": UUID }` |

Telefon raqami voqealarga qo'shilmaydi (shaxsiy ma'lumot).

### `edu.group`, `edu.enrollment`, `edu.attendance` (academic-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `group.created`, `group.updated` | `groupId` | `groupId` | `{ "groupId", "courseId", "courseName", "subjectId", "teacherId", "name", "status": "FORMING\|ACTIVE\|CLOSED", "gradingSchemeCode": "POINTS_100\|FIVE_SCALE\|CEFR\|PASS_FAIL", "gradingConfig": object, "weights": { "ASSIGNMENT": number, "EXAM": number, "QUIZ": number }, "monthlyPrice": number }` |
| `enrollment.created`, `enrollment.status-changed` | `studentId` | `enrollmentId` | `{ "enrollmentId", "groupId", "studentId", "status": "ACTIVE\|FROZEN\|LEFT", "previousStatus": string\|null, "joinedAt": date, "leftAt": date\|null, "monthlyPrice": number }` |
| `attendance.marked` | `studentId` | `attendanceId` | `{ "attendanceId", "lessonId", "groupId", "studentId", "lessonDate": date, "status": "PRESENT\|ABSENT\|LATE", "previousStatus": string\|null }` |

Kurs o'zgarsa, uning har bir guruhi uchun `group.updated` yuboriladi (yangi vaznlar va narx bilan). Davomat qayta belgilansa, faqat holati o'zgargan o'quvchilar uchun voqea chiqadi.

### `edu.learning` (learning-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `assignment.created` | `groupId` | `assignmentId` | `{ "assignmentId", "groupId", "title", "type": "FILE\|TEXT\|LINK\|QUIZ", "component": "ASSIGNMENT\|EXAM\|QUIZ", "deadline": instant, "maxScore": number }` |
| `submission.created` | `studentId` | `submissionId` | `{ "submissionId", "assignmentId", "groupId", "studentId", "version": number, "submittedAt": instant, "late": boolean }` |
| `grade.assigned` | `studentId` | `gradeId` | `{ "gradeId", "studentId", "groupId", "component", "sourceType": "ASSIGNMENT\|QUIZ\|MANUAL", "sourceId", "title", "valuePercent": number, "previousPercent": number\|null }` |

`grade.assigned` faqat qiymat o'zgarganda yuboriladi (yangi baho yoki boshqa qiymat). Test bahosi o'quvchining eng yaxshi urinishi bo'yicha yangilanadi.

### `edu.billing` (billing-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `payment.received` | `studentId` | `paymentId` | `{ "paymentId", "studentId", "amount", "method": "CASH\|CARD\|TRANSFER", "paidAt", "unallocated", "allocations": [{ "chargeId", "period", "amount" }] }` |
| `payment-status.changed` | `studentId` | `chargeId` | `{ "chargeId", "studentId", "groupId", "enrollmentId", "period": "YYYY-MM", "status": "FROZEN\|PAID\|OVERDUE\|PARTIAL\|PENDING", "previousStatus": string\|null, "amount", "debt", "overdueDays", "dueDate" }` |

`payment-status.changed` yangi hisob yaratilganda (`previousStatus = null`), to'lov taqsimlanganda, muzlatishda va kunlik qayta hisoblashda holat o'zgarsa yuboriladi.

### `edu.video` (media-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `video.watched` | `studentId` | `progressId` | `{ "videoId", "groupId", "studentId", "watchedAt": instant, "positionSec": number, "maxWatchedPercent": number }` |
| `video.completed` | `studentId` | `progressId` | `{ "videoId", "groupId", "studentId", "completedAt": instant }` |

`video.watched` o'quvchi va video bo'yicha kuniga (Toshkent vaqti) ko'pi bilan bitta. `video.completed` o'quvchi videoning 90% ga birinchi marta yetganda bir marta yuboriladi. Ikkalasi ham daqiqalik flush paytida yoziladi.

### `edu.insight` (insight-service), version 1

| Voqea | Kalit | `aggregateId` | `payload` |
|---|---|---|---|
| `risk.level-changed` | `studentId` | `riskScoreId` | `{ "studentId", "groupId", "groupName", "teacherId", "week": date, "previousLevel": "GREEN\|YELLOW\|RED"\|null, "level", "score": number, "reasons": [{ "code", "points", "detail" }] }` |
| `weekly-report.ready` | `studentId` | `riskScoreId` | `{ "studentId", "groupId", "groupName", "week": date, "attendancePercent": number\|null, "averageGrade": number\|null, "paymentStatus": string\|null, "debt": number, "riskLevel", "riskScore": number }` |

`risk.level-changed` faqat daraja o'zgarganda yuboriladi (birinchi hisobda oldingi daraja `GREEN` deb olinadi, `previousLevel = null`). `weekly-report.ready` har dushanba 06:00 dagi hisobda har faol o'quvchi va guruh uchun bitta.

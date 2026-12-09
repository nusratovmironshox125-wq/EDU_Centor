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

Kafka kaliti: `studentId` yoki `aggregateId`. Qayta ishlab bo'lmagan xabarlar `<topic>.DLT` ga tushadi.

## Topiclar

| Topic | Voqea | Yuboradi | Tinglaydi |
|---|---|---|---|
| `edu.user` | `user.created`, `user.updated`, `parent.linked`, `parent.unlinked` | auth | barcha servislar |
| `edu.group` | `group.created`, `group.updated` | academic | learning, media, billing, insight |
| `edu.enrollment` | `enrollment.created`, `enrollment.status-changed` | academic | learning, media, billing, insight |
| `edu.attendance` | `attendance.marked` | academic | insight, notification |
| `edu.learning` | `assignment.created`, `grade.assigned` | learning | insight, notification |
| `edu.billing` | `payment.received`, `payment-status.changed` | billing | insight, notification |
| `edu.video` | `video.watched`, `video.completed` | media | insight |
| `edu.insight` | `risk.level-changed`, `weekly-report.ready` | insight | notification |

## Payload'lar

1-bosqichdan boshlab to'ldiriladi.

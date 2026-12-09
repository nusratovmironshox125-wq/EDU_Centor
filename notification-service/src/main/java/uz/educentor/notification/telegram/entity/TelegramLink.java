package uz.educentor.notification.telegram.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Telegram chat of a user. The one-time code is sent to the bot as {@code /start <code>}.
 */
@Getter
@Setter
@Entity
@Table(name = "telegram_links")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TelegramLink {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "chat_id")
    private Long chatId;

    @Column(name = "link_code", length = 16)
    private String linkCode;

    @Column(name = "code_expires_at")
    private Instant codeExpiresAt;

    @Column(name = "linked_at")
    private Instant linkedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public TelegramLink(UUID userId) {
        this.userId = userId;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof TelegramLink that && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(userId);
    }
}

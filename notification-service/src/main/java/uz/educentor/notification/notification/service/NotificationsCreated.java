package uz.educentor.notification.notification.service;

import java.util.List;
import java.util.UUID;

/**
 * Rows were stored; delivery starts after commit.
 */
public record NotificationsCreated(List<UUID> ids) {
}

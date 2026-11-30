package com.brandon.finance.notification.repository;

import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.brandon.finance.notification.enums.NotificationType;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class NotificationPreferenceRepository {
    private final JdbcTemplate jdbcTemplate;

    public Optional<Boolean> findEnabled(Long userId, NotificationType type) {
        return jdbcTemplate.query("""
            SELECT enabled FROM notification_preference
            WHERE user_id = ? AND notification_type = ?
            """, (row, index) -> row.getBoolean("enabled"), userId, type.name())
            .stream().findFirst();
    }

    public void save(Long userId, NotificationType type, boolean enabled) {
        jdbcTemplate.update("""
            INSERT INTO notification_preference (user_id, notification_type, enabled)
            VALUES (?, ?, ?)
            ON CONFLICT (user_id, notification_type)
            DO UPDATE SET enabled = EXCLUDED.enabled
            """, userId, type.name(), enabled);
    }
}

CREATE TABLE notification_preference (
    user_id BIGINT NOT NULL,
    notification_type VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL,
    PRIMARY KEY (user_id, notification_type),
    CONSTRAINT fk_notification_preference_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS inquiries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    admin_answer TEXT NULL,
    answered_by BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    answered_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_inquiries_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_inquiries_answered_by
        FOREIGN KEY (answered_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_inquiries_user_created_at (user_id, created_at),
    INDEX idx_inquiries_status_created_at (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

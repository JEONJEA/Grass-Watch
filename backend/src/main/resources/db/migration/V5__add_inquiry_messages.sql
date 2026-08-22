CREATE TABLE IF NOT EXISTS inquiry_messages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    inquiry_id BIGINT NOT NULL,
    sender_user_id BIGINT NOT NULL,
    sender_role VARCHAR(10) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_inquiry_messages_inquiry
        FOREIGN KEY (inquiry_id) REFERENCES inquiries (id) ON DELETE CASCADE,
    CONSTRAINT fk_inquiry_messages_sender
        FOREIGN KEY (sender_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_inquiry_messages_inquiry_created_at (inquiry_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO inquiry_messages (inquiry_id, sender_user_id, sender_role, content, created_at)
SELECT i.id, i.user_id, 'USER', i.content, i.created_at
FROM inquiries i
WHERE NOT EXISTS (
    SELECT 1
    FROM inquiry_messages m
    WHERE m.inquiry_id = i.id
);

INSERT INTO inquiry_messages (inquiry_id, sender_user_id, sender_role, content, created_at)
SELECT i.id,
       COALESCE(i.answered_by, i.user_id),
       'ADMIN',
       i.admin_answer,
       COALESCE(i.answered_at, i.updated_at)
FROM inquiries i
WHERE i.admin_answer IS NOT NULL
  AND TRIM(i.admin_answer) <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM inquiry_messages m
      WHERE m.inquiry_id = i.id
        AND m.sender_role = 'ADMIN'
        AND m.content = i.admin_answer
  );

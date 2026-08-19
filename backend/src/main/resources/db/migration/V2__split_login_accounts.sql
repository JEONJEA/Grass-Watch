ALTER TABLE users
    ADD COLUMN login_type VARCHAR(20) NULL,
    ADD COLUMN provider_user_id VARCHAR(255) NULL;

UPDATE users
SET login_type = 'LOCAL',
    provider_user_id = email
WHERE login_type IS NULL
   OR provider_user_id IS NULL;

SET @email_unique_index = (
    SELECT INDEX_NAME
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'users'
      AND COLUMN_NAME = 'email'
      AND NON_UNIQUE = 0
      AND INDEX_NAME <> 'PRIMARY'
    LIMIT 1
);

SET @drop_email_unique_index = IF(
    @email_unique_index IS NULL,
    'SELECT 1',
    CONCAT('ALTER TABLE users DROP INDEX `', REPLACE(@email_unique_index, '`', '``'), '`')
);

PREPARE drop_email_unique_index_statement FROM @drop_email_unique_index;
EXECUTE drop_email_unique_index_statement;
DEALLOCATE PREPARE drop_email_unique_index_statement;

ALTER TABLE users
    MODIFY email VARCHAR(255) NULL,
    MODIFY password VARCHAR(255) NULL,
    MODIFY login_type VARCHAR(20) NOT NULL,
    MODIFY provider_user_id VARCHAR(255) NOT NULL,
    ADD CONSTRAINT uk_users_login_type_provider_user_id
        UNIQUE (login_type, provider_user_id);

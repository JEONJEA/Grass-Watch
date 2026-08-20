CREATE TABLE IF NOT EXISTS target_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    CONSTRAINT uk_target_groups_name_user UNIQUE (name, user_id),
    CONSTRAINT fk_target_groups_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

SET @group_id_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'monitor_target'
      AND COLUMN_NAME = 'group_id'
);

SET @add_group_id_column = IF(
    @group_id_column_exists = 0,
    'ALTER TABLE monitor_target ADD COLUMN group_id BIGINT NULL',
    'SELECT 1'
);

PREPARE add_group_id_column_statement FROM @add_group_id_column;
EXECUTE add_group_id_column_statement;
DEALLOCATE PREPARE add_group_id_column_statement;

SET @group_fk_exists = (
    SELECT COUNT(*)
    FROM information_schema.REFERENTIAL_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'monitor_target'
      AND CONSTRAINT_NAME = 'fk_monitor_target_group'
);

SET @add_group_fk = IF(
    @group_fk_exists = 0,
    'ALTER TABLE monitor_target ADD CONSTRAINT fk_monitor_target_group FOREIGN KEY (group_id) REFERENCES target_groups (id)',
    'SELECT 1'
);

PREPARE add_group_fk_statement FROM @add_group_fk;
EXECUTE add_group_fk_statement;
DEALLOCATE PREPARE add_group_fk_statement;

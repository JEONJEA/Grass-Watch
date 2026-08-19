CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    password VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_authorities (
    user_id BIGINT NOT NULL,
    authority VARCHAR(100) NOT NULL,
    CONSTRAINT fk_user_authorities_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS target_groups (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_target_groups_name_owner UNIQUE (name, user_id),
    CONSTRAINT fk_target_groups_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS monitor_target (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    github_id VARCHAR(39) NULL,
    solved_id VARCHAR(50) NULL,
    user_id BIGINT NOT NULL,
    group_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_monitor_target_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_monitor_target_group
        FOREIGN KEY (group_id) REFERENCES target_groups (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

UPDATE monitor_target target
LEFT JOIN target_groups target_group ON target.group_id = target_group.id
SET target.group_id = NULL
WHERE target.group_id IS NOT NULL
  AND (target_group.id IS NULL OR target.user_id <> target_group.user_id);

ALTER TABLE target_groups
    ADD CONSTRAINT uk_target_groups_id_owner UNIQUE (id, user_id);

ALTER TABLE monitor_target
    ADD CONSTRAINT fk_monitor_target_group_owner
        FOREIGN KEY (group_id, user_id)
        REFERENCES target_groups (id, user_id)
        ON DELETE RESTRICT;

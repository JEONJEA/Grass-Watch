CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE user_authorities (
    user_id BIGINT NOT NULL,
    authority VARCHAR(255),
    PRIMARY KEY (user_id, authority),
    CONSTRAINT fk_user_authorities_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE target_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    CONSTRAINT uk_target_groups_name_user UNIQUE (name, user_id),
    CONSTRAINT fk_target_groups_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE monitor_target (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    github_id VARCHAR(255),
    solved_id VARCHAR(255),
    user_id BIGINT,
    group_id BIGINT,
    CONSTRAINT fk_monitor_target_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_monitor_target_group FOREIGN KEY (group_id) REFERENCES target_groups (id)
) ENGINE=InnoDB;

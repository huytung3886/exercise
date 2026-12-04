CREATE SEQUENCE app_user_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE app_user (
    id                 BIGINT       NOT NULL,
    username           VARCHAR(50)  NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,
    full_name          VARCHAR(255) NOT NULL,
    enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_by         VARCHAR(100) NULL,
    created_date       DATETIME(3)  NULL,
    last_modified_by   VARCHAR(100) NULL,
    last_modified_date DATETIME(3)  NULL,
    deleted            BIGINT       NOT NULL DEFAULT 0,
    deleted_at         DATETIME(3)  NULL,
    deleted_by         VARCHAR(100) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_user_username UNIQUE (username, deleted)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

CREATE TABLE user_role (
    user_id BIGINT      NOT NULL,
    role    VARCHAR(30) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

-- 1-1 với app_user: user_id vừa là khoá chính vừa là khoá ngoại
CREATE TABLE user_profile (
    user_id            BIGINT       NOT NULL,
    email              VARCHAR(255) NULL,
    phone              VARCHAR(20)  NULL,
    birth_date         DATE         NULL,
    address            VARCHAR(500) NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_by         VARCHAR(100) NULL,
    created_date       DATETIME(3)  NULL,
    last_modified_by   VARCHAR(100) NULL,
    last_modified_date DATETIME(3)  NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

CREATE SEQUENCE refresh_token_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE refresh_token (
    id                 BIGINT       NOT NULL,
    user_id            BIGINT       NOT NULL,
    token_hash         VARCHAR(64)  NOT NULL,
    expires_at         DATETIME(3)  NOT NULL,
    revoked_at         DATETIME(3)  NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_by         VARCHAR(100) NULL,
    created_date       DATETIME(3)  NULL,
    last_modified_by   VARCHAR(100) NULL,
    last_modified_date DATETIME(3)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

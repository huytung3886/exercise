CREATE SEQUENCE project_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE project (
    id                 BIGINT        NOT NULL,
    code               VARCHAR(50)   NOT NULL,
    name               VARCHAR(255)  NOT NULL,
    description        VARCHAR(2000) NULL,
    status             VARCHAR(20)   NOT NULL,
    start_date         DATE          NOT NULL,
    end_date           DATE          NULL,
    version            BIGINT        NOT NULL DEFAULT 0,
    created_by         VARCHAR(100)  NULL,
    created_date       DATETIME(3)   NULL,
    last_modified_by   VARCHAR(100)  NULL,
    last_modified_date DATETIME(3)   NULL,
    deleted            BIGINT        NOT NULL DEFAULT 0,
    deleted_at         DATETIME(3)   NULL,
    deleted_by         VARCHAR(100)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_project_code UNIQUE (code, deleted)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

CREATE SEQUENCE project_member_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE project_member (
    id                 BIGINT       NOT NULL,
    project_id         BIGINT       NOT NULL,
    user_id            BIGINT       NOT NULL,
    role               VARCHAR(20)  NOT NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_by         VARCHAR(100) NULL,
    created_date       DATETIME(3)  NULL,
    last_modified_by   VARCHAR(100) NULL,
    last_modified_date DATETIME(3)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_project_member UNIQUE (project_id, user_id),
    CONSTRAINT fk_project_member_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_project_member_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_uca1400_ai_ci;

CREATE INDEX ix_project_member_user ON project_member (user_id);

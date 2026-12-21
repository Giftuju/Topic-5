-- =====================================================================
--  CourseQ — test database schema (used only by the automated tests)
-- =====================================================================
--  Run once, AFTER database/init.sql (which creates the `course_app` user):
--      mysql -u root < database/init-test.sql
--
--  Why a separate database?
--    The integration tests upload documents and search them. MySQL InnoDB only
--    exposes newly written rows to its FULLTEXT index after the transaction that
--    wrote them commits, so the tests must COMMIT their data. A dedicated
--    `course_qa_test` database keeps that committed test data away from the real
--    `course_qa` database. Before every test, the Java test suite re-seeds this
--    database from backend/src/test/resources/db/reset-test-data.sql.
--
--  The table definitions below mirror database/init.sql exactly.
-- =====================================================================

DROP DATABASE IF EXISTS course_qa_test;
CREATE DATABASE course_qa_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

GRANT SELECT, INSERT, UPDATE, DELETE ON course_qa_test.* TO 'course_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON course_qa_test.* TO 'course_app'@'127.0.0.1';

USE course_qa_test;

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        TINYINT(1)   NOT NULL DEFAULT 1,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_role (role),
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'INSTRUCTOR', 'ADMIN'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE course_categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_categories_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE courses (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    code          VARCHAR(20)   NOT NULL,
    name          VARCHAR(150)  NOT NULL,
    description   VARCHAR(1000) NULL,
    category_id   BIGINT        NOT NULL,
    instructor_id BIGINT        NOT NULL,
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_courses_code (code),
    KEY idx_courses_category (category_id),
    KEY idx_courses_instructor (instructor_id),
    CONSTRAINT fk_courses_category FOREIGN KEY (category_id)
        REFERENCES course_categories (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_courses_instructor FOREIGN KEY (instructor_id)
        REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE course_documents (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    course_id            BIGINT        NOT NULL,
    uploaded_by          BIGINT        NOT NULL,
    title                VARCHAR(200)  NOT NULL,
    description          VARCHAR(1000) NULL,
    original_filename    VARCHAR(255)  NOT NULL,
    stored_filename      VARCHAR(100)  NOT NULL,
    file_extension       VARCHAR(10)   NOT NULL,
    content_type         VARCHAR(100)  NULL,
    file_size            BIGINT        NOT NULL,
    status               VARCHAR(20)   NOT NULL DEFAULT 'UPLOADED',
    error_message        VARCHAR(1000) NULL,
    chunk_count          INT           NOT NULL DEFAULT 0,
    extracted_char_count INT           NOT NULL DEFAULT 0,
    processed_at         DATETIME(6)   NULL,
    created_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_documents_stored_filename (stored_filename),
    KEY idx_documents_course (course_id),
    KEY idx_documents_uploaded_by (uploaded_by),
    KEY idx_documents_status (status),
    CONSTRAINT fk_documents_course FOREIGN KEY (course_id)
        REFERENCES courses (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_documents_uploader FOREIGN KEY (uploaded_by)
        REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_documents_status CHECK (status IN ('UPLOADED', 'PROCESSING', 'READY', 'FAILED')),
    CONSTRAINT chk_documents_size CHECK (file_size > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE knowledge_chunks (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    document_id   BIGINT        NOT NULL,
    chunk_index   INT           NOT NULL,
    section_title VARCHAR(255)  NULL,
    page_start    INT           NULL,
    page_end      INT           NULL,
    char_start    INT           NOT NULL,
    char_end      INT           NOT NULL,
    word_count    INT           NOT NULL,
    content       TEXT          NOT NULL,
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chunks_document_index (document_id, chunk_index),
    KEY idx_chunks_document (document_id),
    FULLTEXT KEY ft_chunks_content (content, section_title),
    CONSTRAINT fk_chunks_document FOREIGN KEY (document_id)
        REFERENCES course_documents (id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE faqs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    course_id   BIGINT       NULL,
    document_id BIGINT       NULL,
    question    VARCHAR(500) NOT NULL,
    answer      TEXT         NOT NULL,
    keywords    VARCHAR(500) NULL,
    priority    INT          NOT NULL DEFAULT 0,
    active      TINYINT(1)   NOT NULL DEFAULT 1,
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_faqs_course (course_id),
    KEY idx_faqs_document (document_id),
    KEY idx_faqs_active (active),
    CONSTRAINT fk_faqs_course FOREIGN KEY (course_id)
        REFERENCES courses (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_faqs_document FOREIGN KEY (document_id)
        REFERENCES course_documents (id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_faqs_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE query_history (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    user_id            BIGINT       NOT NULL,
    query_text         VARCHAR(500) NOT NULL,
    normalized_query   VARCHAR(500) NOT NULL,
    course_id          BIGINT       NULL,
    course_name_snapshot VARCHAR(200) NULL,
    result_count       INT          NOT NULL DEFAULT 0,
    faq_match_count    INT          NOT NULL DEFAULT 0,
    top_faq_id         BIGINT       NULL,
    top_faq_question   VARCHAR(500) NULL,
    top_faq_answer     TEXT         NULL,
    duration_ms        INT          NOT NULL DEFAULT 0,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_history_user_created (user_id, created_at),
    KEY idx_history_created (created_at),
    KEY idx_history_normalized (normalized_query(191)),
    KEY idx_history_course (course_id),
    CONSTRAINT fk_history_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_history_course FOREIGN KEY (course_id)
        REFERENCES courses (id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_history_top_faq FOREIGN KEY (top_faq_id)
        REFERENCES faqs (id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE query_result_passages (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    query_history_id      BIGINT       NOT NULL,
    chunk_id              BIGINT       NULL,
    document_id           BIGINT       NULL,
    rank_position         INT          NOT NULL,
    score                 DOUBLE       NOT NULL,
    matched_terms         VARCHAR(500) NULL,
    passage_text          TEXT         NOT NULL,
    document_title_snapshot VARCHAR(200) NOT NULL,
    course_code_snapshot  VARCHAR(20)  NULL,
    section_title_snapshot VARCHAR(255) NULL,
    page_start_snapshot   INT          NULL,
    page_end_snapshot     INT          NULL,
    chunk_index_snapshot  INT          NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_passages_history_rank (query_history_id, rank_position),
    KEY idx_passages_history (query_history_id),
    KEY idx_passages_chunk (chunk_id),
    KEY idx_passages_document (document_id),
    CONSTRAINT fk_passages_history FOREIGN KEY (query_history_id)
        REFERENCES query_history (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_passages_chunk FOREIGN KEY (chunk_id)
        REFERENCES knowledge_chunks (id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_passages_document FOREIGN KEY (document_id)
        REFERENCES course_documents (id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 9. answer_feedback — CR-5A: a student's rating of one answer shown
--    for a search (the FAQ answer and passages recorded in query_history).
--    One feedback row per history entry (UNIQUE query_history_id); the
--    student may change the rating later. Deleting the history entry or
--    the user deletes the feedback (ON DELETE CASCADE).
-- ---------------------------------------------------------------------
CREATE TABLE answer_feedback (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    query_history_id BIGINT       NOT NULL,
    user_id          BIGINT       NOT NULL,
    helpful          TINYINT(1)   NOT NULL,
    comment          VARCHAR(500) NULL,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feedback_history (query_history_id),
    KEY idx_feedback_user (user_id),
    KEY idx_feedback_helpful (helpful),
    CONSTRAINT fk_feedback_history FOREIGN KEY (query_history_id)
        REFERENCES query_history (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- =====================================================================
--  CourseQ — Intelligent Course Material Q&A and Knowledge Retrieval System
--  Database initialization script (MySQL 8.4+)
-- =====================================================================
--  HOW TO RUN (from the project root folder):
--      mysql -u root < database/init.sql
--
--  WHAT THIS SCRIPT DOES
--    1. Recreates the `course_qa` database from scratch (WARNING: all
--       existing data in `course_qa` is deleted).
--    2. Creates the least-privilege application user `course_app`
--       (DML only: SELECT, INSERT, UPDATE, DELETE — no DDL rights).
--    3. Creates the 9 tables, constraints, indexes and the FULLTEXT index
--       used by knowledge retrieval.
--    4. Seeds sample accounts (Admin / Instructor / Student), course
--       categories, courses and FAQs so the system is immediately usable.
--
--  DEMO ACCOUNTS (password is hashed with BCrypt; plain text shown here
--  for the demonstration only):
--      admin        / Admin@123        (ADMIN)
--      instructor1  / Instructor@123   (INSTRUCTOR — owns CS301, SE302)
--      instructor2  / Instructor@123   (INSTRUCTOR — owns CS305, DS310)
--      student1     / Student@123      (STUDENT)
--      student2     / Student@123      (STUDENT)
-- =====================================================================

DROP DATABASE IF EXISTS course_qa;
CREATE DATABASE course_qa
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- Store every DATETIME in UTC, exactly like the application does (Hibernate uses
-- hibernate.jdbc.time_zone=UTC). Without this line the seed rows inserted below through SQL
-- DEFAULT CURRENT_TIMESTAMP would use the computer's local time (+08:00 here) while rows written
-- by the application use UTC — the same column would contain two different time zones.
SET time_zone = '+00:00';

CREATE USER IF NOT EXISTS 'course_app'@'localhost' IDENTIFIED BY 'CourseApp@2026';
ALTER USER 'course_app'@'localhost' IDENTIFIED BY 'CourseApp@2026';
CREATE USER IF NOT EXISTS 'course_app'@'127.0.0.1' IDENTIFIED BY 'CourseApp@2026';
ALTER USER 'course_app'@'127.0.0.1' IDENTIFIED BY 'CourseApp@2026';

GRANT SELECT, INSERT, UPDATE, DELETE ON course_qa.* TO 'course_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON course_qa.* TO 'course_app'@'127.0.0.1';

USE course_qa;

-- ---------------------------------------------------------------------
-- 1. users — every person who can sign in (students, instructors, admins)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt hash — never the plain password',
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL COMMENT 'STUDENT | INSTRUCTOR | ADMIN',
    active        TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 = account enabled, 0 = disabled',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_role (role),
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'INSTRUCTOR', 'ADMIN'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 2. course_categories — top-level grouping of courses (managed by Admin)
-- ---------------------------------------------------------------------
CREATE TABLE course_categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_categories_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 3. courses — a course belongs to one category and one instructor
-- ---------------------------------------------------------------------
CREATE TABLE courses (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    code          VARCHAR(20)   NOT NULL COMMENT 'e.g. CS301',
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
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 4. course_documents — metadata + processing state of each uploaded file
--    The file itself is stored on disk under a generated UUID filename.
-- ---------------------------------------------------------------------
CREATE TABLE course_documents (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    course_id            BIGINT        NOT NULL,
    uploaded_by          BIGINT        NOT NULL COMMENT 'Owner of the document (uploader)',
    title                VARCHAR(200)  NOT NULL,
    description          VARCHAR(1000) NULL,
    original_filename    VARCHAR(255)  NOT NULL COMMENT 'Display name only — never used as a disk path',
    stored_filename      VARCHAR(100)  NOT NULL COMMENT 'Generated UUID + extension on disk',
    file_extension       VARCHAR(10)   NOT NULL COMMENT 'pdf | docx | txt | md',
    content_type         VARCHAR(100)  NULL,
    file_size            BIGINT        NOT NULL COMMENT 'Size in bytes',
    status               VARCHAR(20)   NOT NULL DEFAULT 'UPLOADED'
        COMMENT 'UPLOADED -> PROCESSING -> READY | FAILED',
    error_message        VARCHAR(1000) NULL COMMENT 'Reason shown when status = FAILED',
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
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 5. knowledge_chunks — searchable passages extracted from a document.
--    Deleting a document deletes its chunks (ON DELETE CASCADE).
--    FULLTEXT index (content, section_title) powers relevance search.
-- ---------------------------------------------------------------------
CREATE TABLE knowledge_chunks (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    document_id   BIGINT        NOT NULL,
    chunk_index   INT           NOT NULL COMMENT '0-based position of the chunk inside its document',
    section_title VARCHAR(255)  NULL COMMENT 'Nearest heading, when one could be identified',
    page_start    INT           NULL COMMENT 'PDF page number only; NULL when the format has no fixed pages',
    page_end      INT           NULL,
    char_start    INT           NOT NULL COMMENT 'Start offset in the normalised document text',
    char_end      INT           NOT NULL COMMENT 'End offset (exclusive) in the normalised document text',
    word_count    INT           NOT NULL,
    content       TEXT          NOT NULL COMMENT 'Normalised chunk text',
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chunks_document_index (document_id, chunk_index),
    KEY idx_chunks_document (document_id),
    FULLTEXT KEY ft_chunks_content (content, section_title),
    CONSTRAINT fk_chunks_document FOREIGN KEY (document_id)
        REFERENCES course_documents (id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 6. faqs — standard questions and answers maintained by instructors
--    (for their own courses) and administrators. When a student query
--    matches an active FAQ closely, that FAQ is shown first as the
--    prioritised answer, while relevant document passages are still shown.
-- ---------------------------------------------------------------------
CREATE TABLE faqs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    course_id   BIGINT       NULL COMMENT 'NULL = general FAQ not tied to one course',
    document_id BIGINT       NULL COMMENT 'Optional link to a specific course material',
    question    VARCHAR(500) NOT NULL,
    answer      TEXT         NOT NULL,
    keywords    VARCHAR(500) NULL COMMENT 'Optional comma-separated extra search terms',
    priority    INT          NOT NULL DEFAULT 0 COMMENT 'Higher value is shown first among similar matches',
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
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 7. query_history — every search a student submits, with a snapshot of
--    the answer shown, so history stays readable even after documents
--    or FAQs are edited/deleted.
-- ---------------------------------------------------------------------
CREATE TABLE query_history (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    user_id            BIGINT       NOT NULL,
    query_text         VARCHAR(500) NOT NULL COMMENT 'Exactly what the student typed (trimmed)',
    normalized_query   VARCHAR(500) NOT NULL COMMENT 'Lower-cased, space-collapsed form used for analytics',
    course_id          BIGINT       NULL COMMENT 'Course filter applied, if any',
    course_name_snapshot VARCHAR(200) NULL,
    result_count       INT          NOT NULL DEFAULT 0 COMMENT 'Number of passages stored',
    faq_match_count    INT          NOT NULL DEFAULT 0,
    top_faq_id         BIGINT       NULL,
    top_faq_question   VARCHAR(500) NULL COMMENT 'Snapshot of the FAQ question shown',
    top_faq_answer     TEXT         NULL COMMENT 'Snapshot of the FAQ answer shown',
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
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 8. query_result_passages — the ranked passages returned for one query.
--    chunk_id / document_id become NULL if the source is later deleted,
--    while the snapshot columns keep the historical result readable.
-- ---------------------------------------------------------------------
CREATE TABLE query_result_passages (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    query_history_id      BIGINT       NOT NULL,
    chunk_id              BIGINT       NULL,
    document_id           BIGINT       NULL,
    rank_position         INT          NOT NULL COMMENT '1 = best result',
    score                 DOUBLE       NOT NULL,
    matched_terms         VARCHAR(500) NULL COMMENT 'Comma-separated query terms that matched',
    passage_text          TEXT         NOT NULL COMMENT 'Snapshot of the passage text at query time',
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
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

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
    helpful          TINYINT(1)   NOT NULL COMMENT '1 = helpful, 0 = not helpful',
    comment          VARCHAR(500) NULL COMMENT 'Optional free-text reason',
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

-- =====================================================================
--  SEED DATA (sample accounts and catalogue for demonstration)
-- =====================================================================

-- Passwords: Admin@123 / Instructor@123 / Student@123 (BCrypt, cost 10)
INSERT INTO users (id, username, email, password_hash, full_name, role, active) VALUES
    (1, 'admin',       'admin@campus.edu',       '$2y$10$mPQdljFXW8zy6iMHuN4JxOdIH.JgrwcukPmSEOETG3tBx6QSCOHqW', 'System Administrator', 'ADMIN',      1),
    (2, 'instructor1', 'instructor1@campus.edu', '$2y$10$DPlw2GKj6cTGibrCseY4ZOx5bIE.Tbi8KYjzXVQga0bH8XlgxlgjS', 'Dr. Daniel Okafor',    'INSTRUCTOR', 1),
    (3, 'instructor2', 'instructor2@campus.edu', '$2y$10$DPlw2GKj6cTGibrCseY4ZOx5bIE.Tbi8KYjzXVQga0bH8XlgxlgjS', 'Dr. Grace Adeyemi',    'INSTRUCTOR', 1),
    (4, 'student1',    'student1@campus.edu',    '$2y$10$qxYG1NEN4PJvN55jg5/fve8v0HDXY57zFEE.ePL8RzyiuW6FR9kHC', 'Chidi Okeke',          'STUDENT',    1),
    (5, 'student2',    'student2@campus.edu',    '$2y$10$qxYG1NEN4PJvN55jg5/fve8v0HDXY57zFEE.ePL8RzyiuW6FR9kHC', 'Amaka Eze',            'STUDENT',    1);

INSERT INTO course_categories (id, name, description) VALUES
    (1, 'Computer Science',     'Core computing, systems and database subjects'),
    (2, 'Software Engineering', 'Software processes, testing, architecture and project management'),
    (3, 'Data Science',         'Statistics, data analysis and machine learning foundations');

INSERT INTO courses (id, code, name, description, category_id, instructor_id) VALUES
    (1, 'CS301', 'Database Systems',              'Relational modelling, SQL, normalisation, transactions and indexing', 1, 2),
    (2, 'SE302', 'Software Engineering',          'Requirements, design, testing, version control and agile delivery',   2, 2),
    (3, 'CS305', 'Operating Systems',             'Processes, threads, scheduling, memory management and file systems',  1, 3),
    (4, 'DS310', 'Introduction to Data Science',  'Data preparation, descriptive statistics and introductory machine learning', 3, 3);

INSERT INTO faqs (id, course_id, document_id, question, answer, keywords, priority, active, created_by) VALUES
    (1, 1, NULL, 'What is database normalization?',
        'Database normalization is the process of organising the columns and tables of a relational database to reduce redundant data and prevent update, insertion and deletion anomalies. First normal form (1NF) removes repeating groups, second normal form (2NF) removes partial dependencies on a composite key, third normal form (3NF) removes transitive dependencies, and Boyce-Codd normal form (BCNF) strengthens 3NF for every determinant.',
        'normalisation, 1NF, 2NF, 3NF, BCNF, redundancy, anomalies', 10, 1, 2),
    (2, 1, NULL, 'What is the difference between a primary key and a foreign key?',
        'A primary key uniquely identifies each row in its own table and can never be NULL. A foreign key is a column (or set of columns) in one table that references the primary key of another table; it enforces referential integrity by allowing only values that exist in the referenced table, and it may be NULL.',
        'primary key, foreign key, referential integrity, constraints', 8, 1, 2),
    (3, 2, NULL, 'What is the difference between verification and validation in software testing?',
        'Verification asks "Are we building the product right?" and checks that each development phase satisfies the specification (reviews, inspections, static analysis). Validation asks "Are we building the right product?" and checks that the finished software meets the customer''s actual needs (system testing, acceptance testing, user trials).',
        'verification, validation, V&V, testing, acceptance', 8, 1, 2),
    (4, 3, NULL, 'What is a deadlock in an operating system?',
        'A deadlock is a situation in which two or more processes are each waiting for a resource held by another process in the set, so none of them can proceed. The four Coffman conditions are mutual exclusion, hold and wait, no preemption and circular wait; breaking any one of them prevents deadlock.',
        'deadlock, Coffman conditions, mutual exclusion, circular wait', 8, 1, 3),
    (5, NULL, NULL, 'How do I search the course materials?',
        'Open the Ask / Search page, type a natural-language question or a few keywords, optionally choose a course, and press Search. The system first shows any matching standard FAQ answer, then lists the most relevant passages from processed course documents with document title, section and page citations.',
        'search, ask, help, usage, FAQ', 5, 1, 1);

-- Keep AUTO_INCREMENT ahead of the explicit seed ids above.
ALTER TABLE users AUTO_INCREMENT = 100;
ALTER TABLE course_categories AUTO_INCREMENT = 100;
ALTER TABLE courses AUTO_INCREMENT = 100;
ALTER TABLE faqs AUTO_INCREMENT = 100;

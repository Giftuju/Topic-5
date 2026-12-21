-- =====================================================================
--  CR-5A (Answer Feedback) — migration for an existing `course_qa` DB
--  Run:  mysql -u root < database/migrations/CR-5A_answer_feedback.sql
--  Preserves existing data (CREATE TABLE IF NOT EXISTS, no DROP).
--  Fresh installations already get this table from database/init.sql.
-- =====================================================================
USE course_qa;

CREATE TABLE IF NOT EXISTS answer_feedback (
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

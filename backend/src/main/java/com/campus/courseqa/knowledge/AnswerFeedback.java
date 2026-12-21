package com.campus.courseqa.knowledge;

import com.campus.courseqa.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * CR-5A (Answer Feedback): a student's rating of the answer that was shown for one
 * search. One row per query_history entry (UNIQUE query_history_id); the owner of the
 * history entry may change the rating later. Deleting the history entry or the user
 * removes the feedback (ON DELETE CASCADE).
 */
@Entity
@Table(name = "answer_feedback")
public class AnswerFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "query_history_id", nullable = false, unique = true)
    private QueryHistory queryHistory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** true = helpful, false = not helpful. */
    @Column(nullable = false)
    private boolean helpful;

    /** Optional free-text reason (max 500 characters). */
    @Column(length = 500)
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AnswerFeedback() {
    }

    public AnswerFeedback(QueryHistory queryHistory, User user, boolean helpful, String comment) {
        this.queryHistory = queryHistory;
        this.user = user;
        this.helpful = helpful;
        this.comment = comment;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public QueryHistory getQueryHistory() { return queryHistory; }
    public User getUser() { return user; }
    public boolean isHelpful() { return helpful; }
    public void setHelpful(boolean helpful) { this.helpful = helpful; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

package com.campus.courseqa.knowledge;

import com.campus.courseqa.course.Course;
import com.campus.courseqa.faq.Faq;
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
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One search submitted by a student (table: query_history), with snapshots of the
 * FAQ answer shown so that the history entry stays meaningful even if the FAQ changes later.
 * Owned by exactly one user; other users can never read it through the API.
 */
@Entity
@Table(name = "query_history")
public class QueryHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "query_text", nullable = false, length = 500)
    private String queryText;

    @Column(name = "normalized_query", nullable = false, length = 500)
    private String normalizedQuery;

    /** Course filter applied at query time, if any (becomes null if the course is later deleted). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "course_name_snapshot", length = 200)
    private String courseNameSnapshot;

    @Column(name = "result_count", nullable = false)
    private int resultCount;

    @Column(name = "faq_match_count", nullable = false)
    private int faqMatchCount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "top_faq_id")
    private Faq topFaq;

    @Column(name = "top_faq_question", length = 500)
    private String topFaqQuestion;

    @Column(name = "top_faq_answer", columnDefinition = "TEXT")
    private String topFaqAnswer;

    @Column(name = "duration_ms", nullable = false)
    private int durationMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected QueryHistory() {
    }

    public QueryHistory(User user, String queryText, String normalizedQuery, Course course,
                        String courseNameSnapshot, int faqMatchCount, Faq topFaq,
                        String topFaqQuestion, String topFaqAnswer, int durationMs) {
        this.user = user;
        this.queryText = queryText;
        this.normalizedQuery = normalizedQuery;
        this.course = course;
        this.courseNameSnapshot = courseNameSnapshot;
        this.faqMatchCount = faqMatchCount;
        this.topFaq = topFaq;
        this.topFaqQuestion = topFaqQuestion;
        this.topFaqAnswer = topFaqAnswer;
        this.durationMs = durationMs;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getQueryText() { return queryText; }
    public String getNormalizedQuery() { return normalizedQuery; }
    public Course getCourse() { return course; }
    public String getCourseNameSnapshot() { return courseNameSnapshot; }
    public int getResultCount() { return resultCount; }
    public void setResultCount(int resultCount) { this.resultCount = resultCount; }
    public int getFaqMatchCount() { return faqMatchCount; }
    public Faq getTopFaq() { return topFaq; }
    public String getTopFaqQuestion() { return topFaqQuestion; }
    public String getTopFaqAnswer() { return topFaqAnswer; }
    public int getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
}

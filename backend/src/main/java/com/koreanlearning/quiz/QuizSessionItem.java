package com.koreanlearning.quiz;

import com.koreanlearning.question.Question;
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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "quiz_session_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_quiz_session_item_session_question",
                columnNames = {"session_id", "question_id"}
        )
)
public class QuizSessionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private QuizSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "selected_answer", columnDefinition = "TEXT")
    private String selectedAnswer;

    @Column
    private Boolean correct;

    @Column(name = "response_time_seconds")
    private Integer responseTimeSeconds;

    @Column(name = "hint_used", nullable = false)
    private Boolean hintUsed;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected QuizSessionItem() {
    }

    public QuizSessionItem(QuizSession session, Question question) {
        this.session = session;
        this.question = question;
        this.hintUsed = false;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        if (hintUsed == null) {
            hintUsed = false;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public QuizSession getSession() { return session; }
    public void setSession(QuizSession session) { this.session = session; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public String getSelectedAnswer() { return selectedAnswer; }
    public void setSelectedAnswer(String selectedAnswer) { this.selectedAnswer = selectedAnswer; }
    public Boolean getCorrect() { return correct; }
    public void setCorrect(Boolean correct) { this.correct = correct; }
    public Integer getResponseTimeSeconds() { return responseTimeSeconds; }
    public void setResponseTimeSeconds(Integer responseTimeSeconds) { this.responseTimeSeconds = responseTimeSeconds; }
    public Boolean getHintUsed() { return hintUsed; }
    public void setHintUsed(Boolean hintUsed) { this.hintUsed = hintUsed; }
    public LocalDateTime getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(LocalDateTime answeredAt) { this.answeredAt = answeredAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

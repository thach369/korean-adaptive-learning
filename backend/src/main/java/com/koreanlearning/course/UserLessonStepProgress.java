package com.koreanlearning.course;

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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "user_lesson_step_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_user_lesson_step_progress",
                columnNames = {"lesson_progress_id", "lesson_step_id"}
        )
)
public class UserLessonStepProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_progress_id", nullable = false)
    private UserLessonProgress lessonProgress;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_step_id", nullable = false)
    private LessonStep lessonStep;

    @Column(name = "response_json", nullable = false, columnDefinition = "TEXT")
    private String responseJson;

    @Column(nullable = false)
    private Boolean completed;

    @Column(name = "correct_answers", nullable = false)
    private Integer correctAnswers;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions;

    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected UserLessonStepProgress() {
    }

    public UserLessonStepProgress(UserLessonProgress lessonProgress, LessonStep lessonStep) {
        this.lessonProgress = lessonProgress;
        this.lessonStep = lessonStep;
        this.responseJson = "{}";
        this.completed = false;
        this.correctAnswers = 0;
        this.totalQuestions = 0;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (startedAt == null) startedAt = now;
        updatedAt = now;
        applyDefaults();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
        applyDefaults();
    }

    public void saveResponse(String responseJson, boolean completed, int correctAnswers, int totalQuestions) {
        this.responseJson = responseJson == null || responseJson.isBlank() ? "{}" : responseJson;
        this.completed = this.completed || completed;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        if (this.completed && completedAt == null) completedAt = LocalDateTime.now();
    }

    private void applyDefaults() {
        if (responseJson == null || responseJson.isBlank()) responseJson = "{}";
        if (completed == null) completed = false;
        if (correctAnswers == null) correctAnswers = 0;
        if (totalQuestions == null) totalQuestions = 0;
    }

    public Long getId() { return id; }
    public LessonStep getLessonStep() { return lessonStep; }
    public String getResponseJson() { return responseJson; }
    public Boolean getCompleted() { return completed; }
    public Integer getCorrectAnswers() { return correctAnswers; }
    public Integer getTotalQuestions() { return totalQuestions; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

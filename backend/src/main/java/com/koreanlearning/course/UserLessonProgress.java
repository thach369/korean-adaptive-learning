package com.koreanlearning.course;

import com.koreanlearning.lesson.Lesson;
import com.koreanlearning.user.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
        name = "user_lesson_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_user_lesson_progress_user_lesson",
                columnNames = {"user_id", "lesson_id"}
        )
)
public class UserLessonProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LessonProgressStatus status;

    @Column(name = "current_step", nullable = false)
    private Integer currentStep;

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

    protected UserLessonProgress() {
    }

    public UserLessonProgress(UserAccount user, Lesson lesson) {
        this.user = user;
        this.lesson = lesson;
        this.status = LessonProgressStatus.IN_PROGRESS;
        this.currentStep = 0;
        this.correctAnswers = 0;
        this.totalQuestions = 0;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        startedAt = now;
        updatedAt = now;
        if (status == null) status = LessonProgressStatus.IN_PROGRESS;
        if (currentStep == null) currentStep = 0;
        if (correctAnswers == null) correctAnswers = 0;
        if (totalQuestions == null) totalQuestions = 0;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public void update(Integer currentStep, Integer correctAnswers, Integer totalQuestions) {
        this.currentStep = currentStep;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
    }

    public void complete(Integer finalStep, Integer correctAnswers, Integer totalQuestions) {
        this.status = LessonProgressStatus.COMPLETED;
        this.currentStep = finalStep;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        this.completedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public UserAccount getUser() { return user; }
    public Lesson getLesson() { return lesson; }
    public LessonProgressStatus getStatus() { return status; }
    public Integer getCurrentStep() { return currentStep; }
    public Integer getCorrectAnswers() { return correctAnswers; }
    public Integer getTotalQuestions() { return totalQuestions; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

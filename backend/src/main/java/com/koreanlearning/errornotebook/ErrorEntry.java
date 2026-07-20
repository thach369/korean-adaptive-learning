package com.koreanlearning.errornotebook;

import com.koreanlearning.skill.Skill;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "error_entries")
public class ErrorEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private ErrorSourceType sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "lesson_id")
    private Long lessonId;

    @Column(name = "lesson_step_id")
    private Long lessonStepId;

    @Column(name = "skill_tags", nullable = false, columnDefinition = "TEXT")
    private String skillTags;

    @Column(name = "topic_tags", nullable = false, columnDefinition = "TEXT")
    private String topicTags;

    @Column(name = "original_text", nullable = false, columnDefinition = "TEXT")
    private String originalText;

    @Column(name = "corrected_text", columnDefinition = "TEXT")
    private String correctedText;

    @Enumerated(EnumType.STRING)
    @Column(name = "error_type", nullable = false, length = 40)
    private ErrorType errorType;

    @Column(name = "explanation_vi", columnDefinition = "TEXT")
    private String explanationVi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ErrorSeverity severity;

    @Column(name = "repeated_count", nullable = false)
    private Integer repeatedCount;

    @Column(name = "successful_review_count", nullable = false)
    private Integer successfulReviewCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ErrorStatus status;

    @Column(name = "first_occurred_at", nullable = false)
    private LocalDateTime firstOccurredAt;

    @Column(name = "last_occurred_at", nullable = false)
    private LocalDateTime lastOccurredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected ErrorEntry() {
    }

    public ErrorEntry(
            Long userId,
            Skill skill,
            ErrorSourceType sourceType,
            Long sourceId,
            String originalText,
            String correctedText,
            ErrorType errorType,
            String explanationVi,
            ErrorSeverity severity
    ) {
        this.userId = userId;
        this.skill = skill;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.originalText = originalText;
        this.correctedText = correctedText;
        this.errorType = errorType;
        this.explanationVi = explanationVi;
        this.severity = severity;
        this.repeatedCount = 1;
        this.successfulReviewCount = 0;
        this.status = ErrorStatus.NEED_REVIEW;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (firstOccurredAt == null) {
            firstOccurredAt = now;
        }
        if (lastOccurredAt == null) {
            lastOccurredAt = now;
        }
        if (repeatedCount == null) {
            repeatedCount = 1;
        }
        if (successfulReviewCount == null) {
            successfulReviewCount = 0;
        }
        if (severity == null) {
            severity = ErrorSeverity.MEDIUM;
        }
        if (status == null) {
            status = ErrorStatus.NEED_REVIEW;
        }
        if (skillTags == null || skillTags.isBlank()) {
            skillTags = "[]";
        }
        if (topicTags == null || topicTags.isBlank()) {
            topicTags = "[]";
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public ErrorSourceType getSourceType() { return sourceType; }
    public void setSourceType(ErrorSourceType sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public Long getLessonId() { return lessonId; }
    public void setLessonId(Long lessonId) { this.lessonId = lessonId; }
    public Long getLessonStepId() { return lessonStepId; }
    public void setLessonStepId(Long lessonStepId) { this.lessonStepId = lessonStepId; }
    public String getSkillTags() { return skillTags; }
    public void setSkillTags(String skillTags) { this.skillTags = skillTags; }
    public String getTopicTags() { return topicTags; }
    public void setTopicTags(String topicTags) { this.topicTags = topicTags; }
    public String getOriginalText() { return originalText; }
    public void setOriginalText(String originalText) { this.originalText = originalText; }
    public String getCorrectedText() { return correctedText; }
    public void setCorrectedText(String correctedText) { this.correctedText = correctedText; }
    public ErrorType getErrorType() { return errorType; }
    public void setErrorType(ErrorType errorType) { this.errorType = errorType; }
    public String getExplanationVi() { return explanationVi; }
    public void setExplanationVi(String explanationVi) { this.explanationVi = explanationVi; }
    public ErrorSeverity getSeverity() { return severity; }
    public void setSeverity(ErrorSeverity severity) { this.severity = severity; }
    public Integer getRepeatedCount() { return repeatedCount; }
    public void setRepeatedCount(Integer repeatedCount) { this.repeatedCount = repeatedCount; }
    public Integer getSuccessfulReviewCount() { return successfulReviewCount; }
    public void setSuccessfulReviewCount(Integer successfulReviewCount) { this.successfulReviewCount = successfulReviewCount; }
    public ErrorStatus getStatus() { return status; }
    public void setStatus(ErrorStatus status) { this.status = status; }
    public LocalDateTime getFirstOccurredAt() { return firstOccurredAt; }
    public void setFirstOccurredAt(LocalDateTime firstOccurredAt) { this.firstOccurredAt = firstOccurredAt; }
    public LocalDateTime getLastOccurredAt() { return lastOccurredAt; }
    public void setLastOccurredAt(LocalDateTime lastOccurredAt) { this.lastOccurredAt = lastOccurredAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

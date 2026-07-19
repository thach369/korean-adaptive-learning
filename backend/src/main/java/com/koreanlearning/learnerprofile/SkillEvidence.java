package com.koreanlearning.learnerprofile;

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
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "skill_evidence")
public class SkillEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private EvidenceSourceType sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "is_correct", nullable = false)
    private Boolean isCorrect;

    @Column(name = "difficulty_level", nullable = false)
    private Integer difficultyLevel;

    @Column(name = "response_time_seconds")
    private Integer responseTimeSeconds;

    @Column(name = "hint_used", nullable = false)
    private Boolean hintUsed;

    @Column(name = "repeated_error", nullable = false)
    private Boolean repeatedError;

    @Column(name = "evidence_score", nullable = false)
    private Double evidenceScore;

    @Column(name = "mastery_before", nullable = false)
    private Double masteryBefore;

    @Column(name = "mastery_after", nullable = false)
    private Double masteryAfter;

    @Column(name = "confidence_before", nullable = false)
    private Double confidenceBefore;

    @Column(name = "confidence_after", nullable = false)
    private Double confidenceAfter;

    @Column(name = "evidence_weight", nullable = false)
    private Double evidenceWeight;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected SkillEvidence() {
    }

    public SkillEvidence(
            Long userId,
            Skill skill,
            EvidenceSourceType sourceType,
            Long sourceId,
            Boolean isCorrect,
            Integer difficultyLevel,
            Integer responseTimeSeconds,
            Boolean hintUsed,
            Boolean repeatedError,
            Double evidenceScore,
            Double masteryBefore,
            Double masteryAfter,
            Double confidenceBefore,
            Double confidenceAfter
    ) {
        this.userId = userId;
        this.skill = skill;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.isCorrect = isCorrect;
        this.difficultyLevel = difficultyLevel;
        this.responseTimeSeconds = responseTimeSeconds;
        this.hintUsed = hintUsed;
        this.repeatedError = repeatedError;
        this.evidenceScore = evidenceScore;
        this.masteryBefore = masteryBefore;
        this.masteryAfter = masteryAfter;
        this.confidenceBefore = confidenceBefore;
        this.confidenceAfter = confidenceAfter;
        this.evidenceWeight = 1.0;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        if (hintUsed == null) {
            hintUsed = false;
        }
        if (repeatedError == null) {
            repeatedError = false;
        }
        if (evidenceWeight == null) {
            evidenceWeight = 1.0;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public EvidenceSourceType getSourceType() { return sourceType; }
    public void setSourceType(EvidenceSourceType sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public Boolean getIsCorrect() { return isCorrect; }
    public void setIsCorrect(Boolean isCorrect) { this.isCorrect = isCorrect; }
    public Integer getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(Integer difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public Integer getResponseTimeSeconds() { return responseTimeSeconds; }
    public void setResponseTimeSeconds(Integer responseTimeSeconds) { this.responseTimeSeconds = responseTimeSeconds; }
    public Boolean getHintUsed() { return hintUsed; }
    public void setHintUsed(Boolean hintUsed) { this.hintUsed = hintUsed; }
    public Boolean getRepeatedError() { return repeatedError; }
    public void setRepeatedError(Boolean repeatedError) { this.repeatedError = repeatedError; }
    public Double getEvidenceScore() { return evidenceScore; }
    public void setEvidenceScore(Double evidenceScore) { this.evidenceScore = evidenceScore; }
    public Double getMasteryBefore() { return masteryBefore; }
    public void setMasteryBefore(Double masteryBefore) { this.masteryBefore = masteryBefore; }
    public Double getMasteryAfter() { return masteryAfter; }
    public void setMasteryAfter(Double masteryAfter) { this.masteryAfter = masteryAfter; }
    public Double getConfidenceBefore() { return confidenceBefore; }
    public void setConfidenceBefore(Double confidenceBefore) { this.confidenceBefore = confidenceBefore; }
    public Double getConfidenceAfter() { return confidenceAfter; }
    public void setConfidenceAfter(Double confidenceAfter) { this.confidenceAfter = confidenceAfter; }
    public Double getEvidenceWeight() { return evidenceWeight; }
    public void setEvidenceWeight(Double evidenceWeight) { this.evidenceWeight = evidenceWeight; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

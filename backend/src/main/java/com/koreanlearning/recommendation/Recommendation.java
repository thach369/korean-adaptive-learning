package com.koreanlearning.recommendation;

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
@Table(name = "recommendations")
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecommendationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 30)
    private RecommendationTargetType targetType;

    @Column(name = "target_id")
    private Long targetId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(name = "priority_score", nullable = false)
    private Double priorityScore;

    @Column(name = "weakness_score", nullable = false)
    private Double weaknessScore;

    @Column(name = "forgetting_risk", nullable = false)
    private Double forgettingRisk;

    @Column(name = "goal_relevance", nullable = false)
    private Double goalRelevance;

    @Column(name = "prerequisite_importance", nullable = false)
    private Double prerequisiteImportance;

    @Column(name = "time_fit", nullable = false)
    private Double timeFit;

    @Column(name = "recent_practice_penalty", nullable = false)
    private Double recentPracticePenalty;

    @Column(name = "reason_text", nullable = false, columnDefinition = "TEXT")
    private String reasonText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecommendationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Recommendation() {
    }

    public Recommendation(
            Long userId,
            RecommendationType type,
            RecommendationTargetType targetType,
            Long targetId,
            Skill skill,
            Double priorityScore,
            Double weaknessScore,
            Double forgettingRisk,
            Double goalRelevance,
            Double prerequisiteImportance,
            Double timeFit,
            Double recentPracticePenalty,
            String reasonText
    ) {
        this.userId = userId;
        this.type = type;
        this.targetType = targetType;
        this.targetId = targetId;
        this.skill = skill;
        this.priorityScore = priorityScore;
        this.weaknessScore = weaknessScore;
        this.forgettingRisk = forgettingRisk;
        this.goalRelevance = goalRelevance;
        this.prerequisiteImportance = prerequisiteImportance;
        this.timeFit = timeFit;
        this.recentPracticePenalty = recentPracticePenalty;
        this.reasonText = reasonText;
        this.status = RecommendationStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = RecommendationStatus.PENDING;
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
    public RecommendationType getType() { return type; }
    public void setType(RecommendationType type) { this.type = type; }
    public RecommendationTargetType getTargetType() { return targetType; }
    public void setTargetType(RecommendationTargetType targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public Double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(Double priorityScore) { this.priorityScore = priorityScore; }
    public Double getWeaknessScore() { return weaknessScore; }
    public void setWeaknessScore(Double weaknessScore) { this.weaknessScore = weaknessScore; }
    public Double getForgettingRisk() { return forgettingRisk; }
    public void setForgettingRisk(Double forgettingRisk) { this.forgettingRisk = forgettingRisk; }
    public Double getGoalRelevance() { return goalRelevance; }
    public void setGoalRelevance(Double goalRelevance) { this.goalRelevance = goalRelevance; }
    public Double getPrerequisiteImportance() { return prerequisiteImportance; }
    public void setPrerequisiteImportance(Double prerequisiteImportance) { this.prerequisiteImportance = prerequisiteImportance; }
    public Double getTimeFit() { return timeFit; }
    public void setTimeFit(Double timeFit) { this.timeFit = timeFit; }
    public Double getRecentPracticePenalty() { return recentPracticePenalty; }
    public void setRecentPracticePenalty(Double recentPracticePenalty) { this.recentPracticePenalty = recentPracticePenalty; }
    public String getReasonText() { return reasonText; }
    public void setReasonText(String reasonText) { this.reasonText = reasonText; }
    public RecommendationStatus getStatus() { return status; }
    public void setStatus(RecommendationStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
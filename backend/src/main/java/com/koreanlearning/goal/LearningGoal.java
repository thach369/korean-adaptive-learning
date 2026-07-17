package com.koreanlearning.goal;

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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "learning_goals")
public class LearningGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal_type", nullable = false, length = 30)
    private GoalType goalType;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_level", nullable = false, length = 30)
    private KoreanLevel currentLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_level", nullable = false, length = 30)
    private KoreanLevel targetLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_topik_level", length = 30)
    private TopikLevel targetTopikLevel;

    @Column(name = "daily_study_minutes", nullable = false)
    private Integer dailyStudyMinutes;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "focus_skill", length = 30)
    private FocusSkill focusSkill;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected LearningGoal() {
    }

    public LearningGoal(
            UserAccount user,
            GoalType goalType,
            KoreanLevel currentLevel,
            KoreanLevel targetLevel,
            TopikLevel targetTopikLevel,
            Integer dailyStudyMinutes,
            LocalDate targetDate,
            FocusSkill focusSkill
    ) {
        this.user = user;
        this.goalType = goalType;
        this.currentLevel = currentLevel;
        this.targetLevel = targetLevel;
        this.targetTopikLevel = targetTopikLevel;
        this.dailyStudyMinutes = dailyStudyMinutes;
        this.targetDate = targetDate;
        this.focusSkill = focusSkill;
        this.active = true;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (active == null) {
            active = true;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public UserAccount getUser() { return user; }
    public void setUser(UserAccount user) { this.user = user; }
    public GoalType getGoalType() { return goalType; }
    public void setGoalType(GoalType goalType) { this.goalType = goalType; }
    public KoreanLevel getCurrentLevel() { return currentLevel; }
    public void setCurrentLevel(KoreanLevel currentLevel) { this.currentLevel = currentLevel; }
    public KoreanLevel getTargetLevel() { return targetLevel; }
    public void setTargetLevel(KoreanLevel targetLevel) { this.targetLevel = targetLevel; }
    public TopikLevel getTargetTopikLevel() { return targetTopikLevel; }
    public void setTargetTopikLevel(TopikLevel targetTopikLevel) { this.targetTopikLevel = targetTopikLevel; }
    public Integer getDailyStudyMinutes() { return dailyStudyMinutes; }
    public void setDailyStudyMinutes(Integer dailyStudyMinutes) { this.dailyStudyMinutes = dailyStudyMinutes; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public FocusSkill getFocusSkill() { return focusSkill; }
    public void setFocusSkill(FocusSkill focusSkill) { this.focusSkill = focusSkill; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

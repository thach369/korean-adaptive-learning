package com.koreanlearning.question;

import com.koreanlearning.skill.Skill;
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
import java.time.Instant;

@Entity
@Table(
        name = "question_skills",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_question_skill_pair",
                columnNames = {"question_id", "skill_id"}
        )
)
public class QuestionSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(nullable = false)
    private Double weight;

    @Column(name = "primary_skill", nullable = false)
    private Boolean primarySkill;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected QuestionSkill() {
    }

    public QuestionSkill(Question question, Skill skill, Double weight, Boolean primarySkill) {
        this.question = question;
        this.skill = skill;
        this.weight = weight;
        this.primarySkill = primarySkill;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (weight == null) {
            weight = 1.0;
        }
        if (primarySkill == null) {
            primarySkill = false;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public Boolean getPrimarySkill() { return primarySkill; }
    public void setPrimarySkill(Boolean primarySkill) { this.primarySkill = primarySkill; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

package com.koreanlearning.skill;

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
        name = "skill_prerequisites",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_skill_prerequisite_pair",
                columnNames = {"skill_id", "prerequisite_skill_id"}
        )
)
public class SkillPrerequisite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prerequisite_skill_id", nullable = false)
    private Skill prerequisiteSkill;

    @Column(nullable = false)
    private Double weight;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SkillPrerequisite() {
    }

    public SkillPrerequisite(Skill skill, Skill prerequisiteSkill, Double weight) {
        this.skill = skill;
        this.prerequisiteSkill = prerequisiteSkill;
        this.weight = weight;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (weight == null) {
            weight = 1.0;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public Skill getPrerequisiteSkill() { return prerequisiteSkill; }
    public void setPrerequisiteSkill(Skill prerequisiteSkill) { this.prerequisiteSkill = prerequisiteSkill; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

package com.koreanlearning.roadmap;

import jakarta.persistence.*;

@Entity
@Table(name = "roadmap_day_templates")
public class RoadmapDayTemplate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_template_id", nullable = false) private RoadmapTemplate roadmapTemplate;
    @Column(name = "day_number", nullable = false) private Integer dayNumber;
    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false, length = 100) private String skill;
    @Column(name = "estimated_minutes", nullable = false) private Integer estimatedMinutes;
    @Column(nullable = false) private Boolean active;

    protected RoadmapDayTemplate() {}
    public RoadmapDayTemplate(RoadmapTemplate template, Integer dayNumber, String title, String description, String skill, Integer estimatedMinutes) {
        this.roadmapTemplate = template; this.dayNumber = dayNumber; this.title = title;
        this.description = description; this.skill = skill; this.estimatedMinutes = estimatedMinutes; this.active = true;
    }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public RoadmapTemplate getRoadmapTemplate() { return roadmapTemplate; }
    public Integer getDayNumber() { return dayNumber; } public String getTitle() { return title; }
    public String getDescription() { return description; } public String getSkill() { return skill; }
    public Integer getEstimatedMinutes() { return estimatedMinutes; }
}

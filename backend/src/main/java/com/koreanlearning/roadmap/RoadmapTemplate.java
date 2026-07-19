package com.koreanlearning.roadmap;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_templates")
public class RoadmapTemplate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 100) private String code;
    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "exam_type", nullable = false, length = 30) private String examType;
    @Column(name = "duration_days", nullable = false) private Integer durationDays;
    @Column(name = "estimated_daily_minutes", nullable = false) private Integer estimatedDailyMinutes;
    @Column(nullable = false) private Boolean active;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    protected RoadmapTemplate() {}
    public RoadmapTemplate(String code, String title, String description, String examType, Integer durationDays, Integer estimatedDailyMinutes) {
        this.code = code; this.title = title; this.description = description; this.examType = examType;
        this.durationDays = durationDays; this.estimatedDailyMinutes = estimatedDailyMinutes; this.active = true;
    }
    @PrePersist void onCreate() { var now = LocalDateTime.now(); createdAt = now; updatedAt = now; if (active == null) active = true; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getCode() { return code; } public String getTitle() { return title; }
    public String getDescription() { return description; } public String getExamType() { return examType; }
    public Integer getDurationDays() { return durationDays; } public Integer getEstimatedDailyMinutes() { return estimatedDailyMinutes; }
}

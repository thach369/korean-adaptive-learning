package com.koreanlearning.roadmap;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_day_progress")
public class RoadmapDayProgress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_plan_id", nullable = false) private RoadmapPlan roadmapPlan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_day_template_id", nullable = false) private RoadmapDayTemplate roadmapDayTemplate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private RoadmapDayStatus status;
    @Column(name = "studied_minutes", nullable = false) private Integer studiedMinutes;
    @Column(name = "started_at") private LocalDateTime startedAt;
    @Column(name = "completed_at") private LocalDateTime completedAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    protected RoadmapDayProgress() {}
    public RoadmapDayProgress(RoadmapPlan plan, RoadmapDayTemplate day, RoadmapDayStatus status) { this.roadmapPlan = plan; this.roadmapDayTemplate = day; this.status = status; this.studiedMinutes = 0; }
    @PrePersist void onCreate() { updatedAt = LocalDateTime.now(); }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void start() { if (status == RoadmapDayStatus.AVAILABLE) status = RoadmapDayStatus.IN_PROGRESS; if (startedAt == null) startedAt = LocalDateTime.now(); }
    public void complete(int minutes) { status = RoadmapDayStatus.COMPLETED; studiedMinutes = Math.max(studiedMinutes, minutes); if (startedAt == null) startedAt = LocalDateTime.now(); completedAt = LocalDateTime.now(); }
    public void unlock() { if (status == RoadmapDayStatus.LOCKED_PREREQUISITE) status = RoadmapDayStatus.AVAILABLE; }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public RoadmapPlan getRoadmapPlan() { return roadmapPlan; } public RoadmapDayTemplate getRoadmapDayTemplate() { return roadmapDayTemplate; }
    public RoadmapDayStatus getStatus() { return status; } public Integer getStudiedMinutes() { return studiedMinutes; }
    public LocalDateTime getStartedAt() { return startedAt; } public LocalDateTime getCompletedAt() { return completedAt; }
}

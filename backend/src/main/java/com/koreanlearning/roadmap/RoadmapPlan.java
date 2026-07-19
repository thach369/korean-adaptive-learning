package com.koreanlearning.roadmap;

import com.koreanlearning.user.UserAccount;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_plans")
public class RoadmapPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserAccount user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_template_id", nullable = false) private RoadmapTemplate roadmapTemplate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private RoadmapPlanStatus status;
    @Column(name = "current_day", nullable = false) private Integer currentDay;
    @Column(name = "started_at", nullable = false) private LocalDateTime startedAt;
    @Column(name = "completed_at") private LocalDateTime completedAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    protected RoadmapPlan() {}
    public RoadmapPlan(UserAccount user, RoadmapTemplate template) { this.user = user; this.roadmapTemplate = template; this.status = RoadmapPlanStatus.IN_PROGRESS; this.currentDay = 1; }
    @PrePersist void onCreate() { var now = LocalDateTime.now(); if (startedAt == null) startedAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void advanceTo(int day) { currentDay = day; }
    public void complete() { status = RoadmapPlanStatus.COMPLETED; completedAt = LocalDateTime.now(); }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public UserAccount getUser() { return user; } public RoadmapTemplate getRoadmapTemplate() { return roadmapTemplate; }
    public RoadmapPlanStatus getStatus() { return status; } public Integer getCurrentDay() { return currentDay; }
    public LocalDateTime getStartedAt() { return startedAt; } public LocalDateTime getCompletedAt() { return completedAt; }
}

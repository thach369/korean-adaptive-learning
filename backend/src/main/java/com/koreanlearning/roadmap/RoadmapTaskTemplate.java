package com.koreanlearning.roadmap;

import jakarta.persistence.*;

@Entity
@Table(name = "roadmap_task_templates")
public class RoadmapTaskTemplate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_day_template_id", nullable = false) private RoadmapDayTemplate roadmapDayTemplate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private RoadmapTaskType type;
    @Column(nullable = false, length = 255) private String title;
    @Column(name = "order_index", nullable = false) private Integer orderIndex;

    protected RoadmapTaskTemplate() {}
    public Long getId() { return id; } public RoadmapTaskType getType() { return type; }
    public String getTitle() { return title; } public Integer getOrderIndex() { return orderIndex; }
}

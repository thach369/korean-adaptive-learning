package com.koreanlearning.course;

import com.koreanlearning.lesson.Lesson;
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
import jakarta.persistence.Table;

@Entity
@Table(name = "lesson_steps")
public class LessonStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Column(nullable = false, unique = true, length = 120)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LessonStepType type;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(nullable = false)
    private Boolean required;

    @Column(name = "skill_tags", nullable = false, columnDefinition = "TEXT")
    private String skillTags;

    @Column(name = "content_json", nullable = false, columnDefinition = "TEXT")
    private String contentJson;

    protected LessonStep() {
    }

    public Long getId() { return id; }
    public Lesson getLesson() { return lesson; }
    public String getCode() { return code; }
    public LessonStepType getType() { return type; }
    public String getTitle() { return title; }
    public Integer getOrderIndex() { return orderIndex; }
    public Boolean getRequired() { return required; }
    public String getSkillTags() { return skillTags; }
    public String getContentJson() { return contentJson; }
}

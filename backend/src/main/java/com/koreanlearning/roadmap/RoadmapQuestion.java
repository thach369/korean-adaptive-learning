package com.koreanlearning.roadmap;

import jakarta.persistence.*;

@Entity
@Table(name = "roadmap_questions")
public class RoadmapQuestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_day_template_id", nullable = false) private RoadmapDayTemplate roadmapDayTemplate;
    @Column(nullable = false, unique = true, length = 100) private String code;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private RoadmapQuestionType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private RoadmapQuestionSection section;
    @Column(nullable = false, length = 100) private String skill;
    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT") private String questionText;
    @Column(name = "context_text", columnDefinition = "TEXT") private String contextText;
    @Column(name = "audio_text", columnDefinition = "TEXT") private String audioText;
    @Column(name = "options_json", nullable = false, columnDefinition = "TEXT") private String optionsJson;
    @Column(name = "correct_answer", nullable = false, columnDefinition = "TEXT") private String correctAnswer;
    @Column(nullable = false, columnDefinition = "TEXT") private String explanation;
    @Column(length = 255) private String tags;
    @Column(name = "skill_tags", nullable = false, columnDefinition = "TEXT") private String skillTags;
    @Column(nullable = false) private Integer difficulty;
    @Column(name = "order_index", nullable = false) private Integer orderIndex;
    @Column(nullable = false) private Boolean active;

    protected RoadmapQuestion() {}
    public Long getId() { return id; } public RoadmapDayTemplate getRoadmapDayTemplate() { return roadmapDayTemplate; }
    public String getCode() { return code; } public RoadmapQuestionType getType() { return type; }
    public RoadmapQuestionSection getSection() { return section; } public String getSkill() { return skill; }
    public String getQuestionText() { return questionText; } public String getContextText() { return contextText; }
    public String getAudioText() { return audioText; } public String getOptionsJson() { return optionsJson; }
    public String getCorrectAnswer() { return correctAnswer; } public String getExplanation() { return explanation; }
    public String getTags() { return tags; } public Integer getDifficulty() { return difficulty; }
    public String getSkillTags() { return skillTags; }
    public Integer getOrderIndex() { return orderIndex; }
}

package com.koreanlearning.roadmap;

import com.koreanlearning.user.UserAccount;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_question_attempts")
public class RoadmapQuestionAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserAccount user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_plan_id", nullable = false) private RoadmapPlan roadmapPlan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "question_id", nullable = false) private RoadmapQuestion question;
    @Column(name = "selected_answer", nullable = false, columnDefinition = "TEXT") private String selectedAnswer;
    @Column(name = "is_correct", nullable = false) private Boolean correct;
    @Column(name = "attempted_at", nullable = false) private LocalDateTime attemptedAt;

    protected RoadmapQuestionAttempt() {}
    public RoadmapQuestionAttempt(UserAccount user, RoadmapPlan plan, RoadmapQuestion question, String selectedAnswer, boolean correct) { this.user = user; this.roadmapPlan = plan; this.question = question; this.selectedAnswer = selectedAnswer; this.correct = correct; }
    @PrePersist void onCreate() { if (attemptedAt == null) attemptedAt = LocalDateTime.now(); }
    public RoadmapQuestion getQuestion() { return question; } public Boolean getCorrect() { return correct; }
}

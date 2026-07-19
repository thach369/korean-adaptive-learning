package com.koreanlearning.roadmap;

import com.koreanlearning.user.UserAccount;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_mini_test_results")
public class MiniTestResult {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserAccount user;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "roadmap_plan_id", nullable = false, unique = true) private RoadmapPlan roadmapPlan;
    @Column(name = "listening_correct", nullable = false) private Integer listeningCorrect;
    @Column(name = "listening_total", nullable = false) private Integer listeningTotal;
    @Column(name = "reading_correct", nullable = false) private Integer readingCorrect;
    @Column(name = "reading_total", nullable = false) private Integer readingTotal;
    @Column(name = "total_correct", nullable = false) private Integer totalCorrect;
    @Column(name = "total_questions", nullable = false) private Integer totalQuestions;
    @Column(nullable = false) private Double accuracy;
    @Column(name = "submitted_at", nullable = false) private LocalDateTime submittedAt;

    protected MiniTestResult() {}
    public MiniTestResult(UserAccount user, RoadmapPlan plan, int listeningCorrect, int listeningTotal, int readingCorrect, int readingTotal) {
        this.user = user; this.roadmapPlan = plan; this.listeningCorrect = listeningCorrect; this.listeningTotal = listeningTotal;
        this.readingCorrect = readingCorrect; this.readingTotal = readingTotal; this.totalCorrect = listeningCorrect + readingCorrect;
        this.totalQuestions = listeningTotal + readingTotal; this.accuracy = totalQuestions == 0 ? 0.0 : totalCorrect * 100.0 / totalQuestions;
    }
    @PrePersist void onCreate() { if (submittedAt == null) submittedAt = LocalDateTime.now(); }
    public Long getId() { return id; } public Integer getListeningCorrect() { return listeningCorrect; }
    public Integer getListeningTotal() { return listeningTotal; } public Integer getReadingCorrect() { return readingCorrect; }
    public Integer getReadingTotal() { return readingTotal; } public Integer getTotalCorrect() { return totalCorrect; }
    public Integer getTotalQuestions() { return totalQuestions; } public Double getAccuracy() { return accuracy; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
}

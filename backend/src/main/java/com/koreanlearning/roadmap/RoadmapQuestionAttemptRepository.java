package com.koreanlearning.roadmap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapQuestionAttemptRepository extends JpaRepository<RoadmapQuestionAttempt, Long> {
    List<RoadmapQuestionAttempt> findByUserIdAndRoadmapPlanIdAndCorrectFalseOrderByAttemptedAtDesc(Long userId, Long planId);
}

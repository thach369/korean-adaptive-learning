package com.koreanlearning.roadmap;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapPlanRepository extends JpaRepository<RoadmapPlan, Long> {
    Optional<RoadmapPlan> findByUserIdAndRoadmapTemplateId(Long userId, Long templateId);
    Optional<RoadmapPlan> findFirstByUserIdOrderByStartedAtDesc(Long userId);
}

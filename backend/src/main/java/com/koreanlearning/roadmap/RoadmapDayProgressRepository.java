package com.koreanlearning.roadmap;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapDayProgressRepository extends JpaRepository<RoadmapDayProgress, Long> {
    List<RoadmapDayProgress> findByRoadmapPlanIdOrderByRoadmapDayTemplateDayNumberAsc(Long planId);
    Optional<RoadmapDayProgress> findByRoadmapPlanIdAndRoadmapDayTemplateDayNumber(Long planId, Integer dayNumber);
}

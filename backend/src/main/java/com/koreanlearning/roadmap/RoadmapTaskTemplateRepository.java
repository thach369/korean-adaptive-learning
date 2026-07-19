package com.koreanlearning.roadmap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapTaskTemplateRepository extends JpaRepository<RoadmapTaskTemplate, Long> {
    List<RoadmapTaskTemplate> findByRoadmapDayTemplateIdOrderByOrderIndexAsc(Long dayId);
}

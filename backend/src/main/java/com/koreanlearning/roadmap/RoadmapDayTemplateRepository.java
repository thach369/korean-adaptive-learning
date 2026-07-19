package com.koreanlearning.roadmap;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapDayTemplateRepository extends JpaRepository<RoadmapDayTemplate, Long> {
    List<RoadmapDayTemplate> findByRoadmapTemplateIdAndActiveTrueOrderByDayNumberAsc(Long templateId);
    Optional<RoadmapDayTemplate> findByRoadmapTemplateIdAndDayNumberAndActiveTrue(Long templateId, Integer dayNumber);
}

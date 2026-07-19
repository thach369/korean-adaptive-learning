package com.koreanlearning.roadmap;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapQuestionRepository extends JpaRepository<RoadmapQuestion, Long> {
    List<RoadmapQuestion> findByRoadmapDayTemplateIdAndActiveTrueOrderByOrderIndexAsc(Long dayId);
    Optional<RoadmapQuestion> findByIdAndActiveTrue(Long id);
}

package com.koreanlearning.roadmap;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapTemplateRepository extends JpaRepository<RoadmapTemplate, Long> {
    Optional<RoadmapTemplate> findByCodeAndActiveTrue(String code);
}

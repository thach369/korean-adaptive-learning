package com.koreanlearning.roadmap;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MiniTestResultRepository extends JpaRepository<MiniTestResult, Long> {
    Optional<MiniTestResult> findByRoadmapPlanId(Long planId);
}

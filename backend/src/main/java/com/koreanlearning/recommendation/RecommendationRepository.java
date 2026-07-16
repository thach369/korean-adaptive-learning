package com.koreanlearning.recommendation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findByUserIdOrderByPriorityScoreDesc(Long userId);

    List<Recommendation> findByUserId(Long userId);

    List<Recommendation> findByUserIdAndStatusOrderByPriorityScoreDesc(Long userId, RecommendationStatus status);

    List<Recommendation> findByUserIdAndStatus(Long userId, RecommendationStatus status);

    Optional<Recommendation> findTopByUserIdOrderByPriorityScoreDesc(Long userId);

    void deleteByUserIdAndStatus(Long userId, RecommendationStatus status);
}
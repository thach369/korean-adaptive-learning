package com.koreanlearning.review;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewItemRepository extends JpaRepository<ReviewItem, Long> {
    List<ReviewItem> findBySessionId(Long sessionId);
    Optional<ReviewItem> findBySessionIdAndId(Long sessionId, Long id);
    long countBySessionId(Long sessionId);
    long countBySessionIdAndCorrectTrue(Long sessionId);
    long countBySessionIdAndAnsweredAtIsNotNull(Long sessionId);
}

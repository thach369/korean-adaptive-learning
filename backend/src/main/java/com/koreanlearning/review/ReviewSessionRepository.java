package com.koreanlearning.review;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewSessionRepository extends JpaRepository<ReviewSession, Long> {
    List<ReviewSession> findByUserId(Long userId);
    List<ReviewSession> findByUserIdAndStatus(Long userId, ReviewSessionStatus status);
}

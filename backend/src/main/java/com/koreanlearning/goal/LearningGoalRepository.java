package com.koreanlearning.goal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningGoalRepository extends JpaRepository<LearningGoal, Long> {

    Optional<LearningGoal> findByUserIdAndActiveTrue(Long userId);

    List<LearningGoal> findByUserId(Long userId);

    boolean existsByUserIdAndActiveTrue(Long userId);
}

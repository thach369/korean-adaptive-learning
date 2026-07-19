package com.koreanlearning.course;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLearningPreferenceRepository extends JpaRepository<UserLearningPreference, Long> {
    Optional<UserLearningPreference> findByUserId(Long userId);
}

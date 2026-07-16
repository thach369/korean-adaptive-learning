package com.koreanlearning.learnerprofile;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearnerSkillProfileRepository extends JpaRepository<LearnerSkillProfile, Long> {

    Optional<LearnerSkillProfile> findByUserIdAndSkillId(Long userId, Long skillId);

    List<LearnerSkillProfile> findByUserId(Long userId);

    Optional<LearnerSkillProfile> findByUserIdAndSkill_Code(Long userId, String skillCode);

    boolean existsByUserIdAndSkillId(Long userId, Long skillId);
}

package com.koreanlearning.learnerprofile;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillEvidenceRepository extends JpaRepository<SkillEvidence, Long> {

    List<SkillEvidence> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<SkillEvidence> findByUserIdAndSkillIdOrderByCreatedAtDesc(Long userId, Long skillId);
}

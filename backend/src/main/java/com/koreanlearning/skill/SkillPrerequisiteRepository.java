package com.koreanlearning.skill;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillPrerequisiteRepository extends JpaRepository<SkillPrerequisite, Long> {

    List<SkillPrerequisite> findAllBySkillIdOrderByIdAsc(Long skillId);

    boolean existsBySkillIdAndPrerequisiteSkillId(Long skillId, Long prerequisiteSkillId);

    Optional<SkillPrerequisite> findByIdAndSkillId(Long id, Long skillId);

    List<SkillPrerequisite> findAllBySkillId(Long skillId);

    boolean existsByPrerequisiteSkillId(Long prerequisiteSkillId);
}
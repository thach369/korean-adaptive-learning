package com.koreanlearning.question;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionSkillRepository extends JpaRepository<QuestionSkill, Long> {

    List<QuestionSkill> findAllByQuestionIdOrderByIdAsc(Long questionId);

    boolean existsByQuestionIdAndSkillId(Long questionId, Long skillId);

    Optional<QuestionSkill> findByQuestionIdAndSkillId(Long questionId, Long skillId);
}

package com.koreanlearning.recommendation;

import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.question.QuestionSkill;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.skill.Skill;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecommendationActivityService {

    private final QuestionSkillRepository questionSkillRepository;
    private final ErrorEntryRepository errorEntryRepository;

    public RecommendationActivityService(
            QuestionSkillRepository questionSkillRepository,
            ErrorEntryRepository errorEntryRepository
    ) {
        this.questionSkillRepository = questionSkillRepository;
        this.errorEntryRepository = errorEntryRepository;
    }

    public boolean isAvailable(Recommendation recommendation) {
        if (recommendation.getType() == RecommendationType.PRACTICE_ERROR) {
            return recommendation.getTargetId() != null
                    && errorEntryRepository.findById(recommendation.getTargetId())
                    .filter(error -> error.getUserId().equals(recommendation.getUserId()))
                    .map(this::isAvailable)
                    .orElse(false);
        }
        return isAvailable(recommendation.getSkill());
    }

    public boolean isAvailable(ErrorEntry error) {
        return error != null
                && error.getCorrectedText() != null
                && !error.getCorrectedText().isBlank();
    }

    public boolean isAvailable(Skill skill) {
        if (skill == null || skill.getId() == null) return false;
        List<QuestionSkill> direct = questionSkillRepository.findAllBySkillIdOrderByIdAsc(skill.getId());
        if (direct.stream().anyMatch(this::hasActiveQuestion)) return true;
        if (skill.getType() == null) return false;
        return questionSkillRepository.findAll().stream()
                .anyMatch(item -> item.getSkill() != null
                        && item.getSkill().getType() == skill.getType()
                        && hasActiveQuestion(item));
    }

    private boolean hasActiveQuestion(QuestionSkill item) {
        return item.getQuestion() != null && Boolean.TRUE.equals(item.getQuestion().getActive());
    }
}

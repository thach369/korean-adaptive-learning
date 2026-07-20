package com.koreanlearning.roadmap;

import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.recommendation.RecommendationService;
import com.koreanlearning.recommendation.dto.GenerateRecommendationRequest;
import com.koreanlearning.learnerprofile.SkillTagTaxonomy;
import com.koreanlearning.skill.SkillRepository;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class RoadmapAdaptiveIntegrationService {

    private static final int ROADMAP_DAILY_MINUTES = 20;
    private static final int RECOMMENDATION_LIMIT = 5;

    private final ErrorNotebookService errorNotebookService;
    private final RecommendationService recommendationService;
    private final SkillRepository skillRepository;

    public RoadmapAdaptiveIntegrationService(
            ErrorNotebookService errorNotebookService,
            RecommendationService recommendationService,
            SkillRepository skillRepository
    ) {
        this.errorNotebookService = errorNotebookService;
        this.recommendationService = recommendationService;
        this.skillRepository = skillRepository;
    }

    public void recordWrongAnswer(Long userId, RoadmapQuestion question, String selectedAnswer) {
        Long skillId = resolveSkillId(question);
        var skillTags = SkillTagTaxonomy.normalize(
                question.getSkillTags(), question.getSkill(), question.getTags(),
                question.getSection() == null ? null : question.getSection().name()
        );
        errorNotebookService.recordError(new CreateErrorEntryRequest(
                userId,
                skillId,
                ErrorSourceType.ROADMAP,
                question.getId(),
                question.getQuestionText() + " | Đáp án đã chọn: " + selectedAnswer.trim(),
                question.getCorrectAnswer(),
                resolveErrorType(question),
                question.getExplanation(),
                question.getDifficulty() != null && question.getDifficulty() >= 3
                        ? ErrorSeverity.HIGH
                        : ErrorSeverity.MEDIUM,
                null,
                null,
                SkillTagTaxonomy.toJson(skillTags),
                SkillTagTaxonomy.topicsToJson(question.getCode(), question.getTags())
        ));
    }

    public void refreshRecommendations(Long userId) {
        recommendationService.generateDailyPlan(new GenerateRecommendationRequest(
                userId,
                ROADMAP_DAILY_MINUTES,
                RECOMMENDATION_LIMIT
        ));
    }

    private Long resolveSkillId(RoadmapQuestion question) {
        String searchable = ((question.getTags() == null ? "" : question.getTags()) + " "
                + (question.getSkill() == null ? "" : question.getSkill())).toLowerCase(Locale.ROOT);
        String skillCode = null;
        if (searchable.contains("particle") || searchable.contains("trợ từ")) {
            skillCode = "particle_e_eseo";
        } else if (searchable.contains("vocabulary") || searchable.contains("từ vựng") || searchable.contains("place")) {
            skillCode = "location_vocabulary";
        } else if (searchable.contains("word_order") || question.getType() == RoadmapQuestionType.SENTENCE_ORDER) {
            skillCode = "basic_sentence_order";
        } else if (searchable.contains("past")) {
            skillCode = "past_tense";
        } else if (searchable.contains("present")) {
            skillCode = "present_tense";
        }
        if (skillCode == null) {
            return null;
        }
        return skillRepository.findByCode(skillCode).map(skill -> skill.getId()).orElse(null);
    }

    private ErrorType resolveErrorType(RoadmapQuestion question) {
        String searchable = ((question.getTags() == null ? "" : question.getTags()) + " "
                + (question.getSkill() == null ? "" : question.getSkill())).toLowerCase(Locale.ROOT);
        if (searchable.contains("particle") || searchable.contains("trợ từ")) return ErrorType.PARTICLE_ERROR;
        if (searchable.contains("vocabulary") || searchable.contains("từ vựng")) return ErrorType.VOCABULARY_ERROR;
        if (searchable.contains("tense")) return ErrorType.TENSE_ERROR;
        if (question.getType() == RoadmapQuestionType.SENTENCE_ORDER) return ErrorType.WORD_ORDER_ERROR;
        if (searchable.contains("grammar") || searchable.contains("ngữ pháp")) return ErrorType.GRAMMAR_ERROR;
        if (question.getSection() == RoadmapQuestionSection.LISTENING) return ErrorType.LISTENING_ERROR;
        if (question.getSection() == RoadmapQuestionSection.READING) return ErrorType.READING_ERROR;
        return ErrorType.UNKNOWN;
    }
}

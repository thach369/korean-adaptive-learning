package com.koreanlearning.recommendation;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.goal.FocusSkill;
import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.LearningGoal;
import com.koreanlearning.goal.LearningGoalRepository;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.recommendation.dto.DailyPlanResponse;
import com.koreanlearning.recommendation.dto.GenerateRecommendationRequest;
import com.koreanlearning.recommendation.dto.RecommendationResponse;
import com.koreanlearning.recommendation.dto.UpdateRecommendationStatusRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillPrerequisiteRepository;
import com.koreanlearning.skill.SkillType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private static final int DEFAULT_AVAILABLE_MINUTES = 30;
    private static final int DEFAULT_LIMIT = 5;
    private static final double DEFAULT_GOAL_RELEVANCE = 70.0;

    private final RecommendationRepository recommendationRepository;
    private final LearnerSkillProfileRepository learnerSkillProfileRepository;
    private final ErrorEntryRepository errorEntryRepository;
    private final SkillPrerequisiteRepository skillPrerequisiteRepository;
    private final LearningGoalRepository learningGoalRepository;

    public RecommendationService(
            RecommendationRepository recommendationRepository,
            LearnerSkillProfileRepository learnerSkillProfileRepository,
            ErrorEntryRepository errorEntryRepository,
            SkillPrerequisiteRepository skillPrerequisiteRepository,
            LearningGoalRepository learningGoalRepository
    ) {
        this.recommendationRepository = recommendationRepository;
        this.learnerSkillProfileRepository = learnerSkillProfileRepository;
        this.errorEntryRepository = errorEntryRepository;
        this.skillPrerequisiteRepository = skillPrerequisiteRepository;
        this.learningGoalRepository = learningGoalRepository;
    }

    @Transactional
    public DailyPlanResponse generateDailyPlan(GenerateRecommendationRequest request) {
        int availableMinutes = request.availableMinutes() == null ? DEFAULT_AVAILABLE_MINUTES : request.availableMinutes();
        int limit = request.limit() == null ? DEFAULT_LIMIT : request.limit();
        Optional<LearningGoal> activeGoal = learningGoalRepository.findByUserIdAndActiveTrue(request.userId());

        List<Recommendation> candidates = new ArrayList<>();
        List<LearnerSkillProfile> profiles = learnerSkillProfileRepository.findByUserId(request.userId());
        profiles.stream()
                .filter(this::needsRecommendation)
                .forEach(profile -> candidates.add(buildSkillRecommendation(
                        request.userId(), profile, availableMinutes, activeGoal
                )));

        List<ErrorEntry> errors = errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(
                request.userId(),
                ErrorStatus.NEED_REVIEW
        );
        errors.forEach(error -> candidates.add(buildErrorRecommendation(
                request.userId(),
                error,
                availableMinutes,
                activeGoal
        )));

        List<Recommendation> selectedRecommendations = candidates.stream()
                .sorted(Comparator.comparing(Recommendation::getPriorityScore).reversed())
                .limit(limit)
                .toList();

        recommendationRepository.deleteByUserIdAndStatus(request.userId(), RecommendationStatus.PENDING);
        List<RecommendationResponse> savedResponses = selectedRecommendations.stream()
                .map(recommendationRepository::save)
                .map(this::toResponse)
                .toList();

        return new DailyPlanResponse(request.userId(), availableMinutes, savedResponses);
    }

    public List<RecommendationResponse> getRecommendationsByUser(Long userId) {
        return recommendationRepository.findByUserIdOrderByPriorityScoreDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<RecommendationResponse> getPendingRecommendationsByUser(Long userId) {
        return recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(userId, RecommendationStatus.PENDING).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RecommendationResponse updateStatus(Long recommendationId, UpdateRecommendationStatusRequest request) {
        Recommendation recommendation = findRecommendation(recommendationId);
        recommendation.setStatus(request.status());
        return toResponse(recommendationRepository.save(recommendation));
    }

    @Transactional
    public RecommendationResponse completeRecommendation(Long recommendationId) {
        Recommendation recommendation = findRecommendation(recommendationId);
        recommendation.setStatus(RecommendationStatus.COMPLETED);
        return toResponse(recommendationRepository.save(recommendation));
    }

    private Recommendation buildSkillRecommendation(
            Long userId,
            LearnerSkillProfile profile,
            int availableMinutes,
            Optional<LearningGoal> activeGoal
    ) {
        Skill skill = profile.getSkill();
        double masteryScore = valueOrDefault(profile.getMasteryScore(), 50.0);
        double weaknessScore = clamp(100.0 - masteryScore);
        double forgettingRisk = calculateForgettingRisk(profile.getLastPracticedAt());
        double goalRelevance = calculateGoalRelevance(activeGoal, skill);
        double prerequisiteImportance = calculatePrerequisiteImportance(skill);
        double timeFit = calculateTimeFit(availableMinutes);
        double recentPracticePenalty = calculateRecentPracticePenalty(profile.getLastPracticedAt());
        double priorityScore = calculatePriorityScore(
                weaknessScore,
                forgettingRisk,
                goalRelevance,
                prerequisiteImportance,
                timeFit,
                recentPracticePenalty
        );
        RecommendationType type = masteryScore < 50.0 ? RecommendationType.LEARN_SKILL : RecommendationType.REVIEW_SKILL;
        String reasonText = appendGoalReason(
                buildSkillReason(skill, masteryScore, forgettingRisk, recentPracticePenalty),
                activeGoal
        );

        return new Recommendation(
                userId,
                type,
                RecommendationTargetType.SKILL,
                skill.getId(),
                skill,
                priorityScore,
                weaknessScore,
                forgettingRisk,
                goalRelevance,
                prerequisiteImportance,
                timeFit,
                recentPracticePenalty,
                reasonText
        );
    }

    private Recommendation buildErrorRecommendation(
            Long userId,
            ErrorEntry errorEntry,
            int availableMinutes,
            Optional<LearningGoal> activeGoal
    ) {
        Skill skill = errorEntry.getSkill();
        int repeatedCount = errorEntry.getRepeatedCount() == null ? 1 : errorEntry.getRepeatedCount();
        double weaknessScore = clamp(70.0 + repeatedCount * 10.0);
        double forgettingRisk = calculateForgettingRisk(errorEntry.getLastOccurredAt());
        double goalRelevance = calculateGoalRelevance(activeGoal, skill);
        double prerequisiteImportance = skill == null ? 50.0 : calculatePrerequisiteImportance(skill);
        double timeFit = calculateTimeFit(availableMinutes);
        double recentPracticePenalty = 0.0;
        double priorityScore = calculatePriorityScore(
                weaknessScore,
                forgettingRisk,
                goalRelevance,
                prerequisiteImportance,
                timeFit,
                recentPracticePenalty
        );
        if (repeatedCount >= 3) {
            priorityScore = clamp(priorityScore + 20.0);
        }

        return new Recommendation(
                userId,
                RecommendationType.PRACTICE_ERROR,
                RecommendationTargetType.ERROR_ENTRY,
                errorEntry.getId(),
                skill,
                priorityScore,
                weaknessScore,
                forgettingRisk,
                goalRelevance,
                prerequisiteImportance,
                timeFit,
                recentPracticePenalty,
                appendGoalReason(buildErrorReason(skill, repeatedCount), activeGoal)
        );
    }

    double calculateGoalRelevance(Optional<LearningGoal> activeGoal, Skill skill) {
        if (activeGoal.isEmpty()) {
            return DEFAULT_GOAL_RELEVANCE;
        }

        LearningGoal goal = activeGoal.get();
        FocusSkill focusSkill = goal.getFocusSkill();
        if (focusSkill == FocusSkill.GRAMMAR) {
            return isGrammarRelated(skill) ? 90.0 : 65.0;
        }
        if (focusSkill == FocusSkill.VOCABULARY) {
            return isVocabularyRelated(skill) ? 90.0 : 65.0;
        }
        if (focusSkill == FocusSkill.WRITING) {
            return isWritingRelated(skill) ? 85.0 : 65.0;
        }
        if (focusSkill != null && focusSkill != FocusSkill.BALANCED) {
            return matchesFocusSkill(focusSkill, skill) ? 90.0 : 65.0;
        }
        if (goal.getGoalType() == GoalType.TOPIK) {
            return isTopikRelated(skill) ? 85.0 : 70.0;
        }
        return 75.0;
    }

    private boolean isTopikRelated(Skill skill) {
        if (skill == null || skill.getType() == null) return false;
        return skill.getType() == SkillType.GRAMMAR
                || skill.getType() == SkillType.LISTENING
                || skill.getType() == SkillType.READING
                || skill.getType() == SkillType.VOCABULARY;
    }

    private boolean needsRecommendation(LearnerSkillProfile profile) {
        double mastery = valueOrDefault(profile.getMasteryScore(), 50.0);
        return mastery < 70.0 || calculateForgettingRisk(profile.getLastPracticedAt()) >= 60.0;
    }

    private boolean isGrammarRelated(Skill skill) {
        return skill != null && (skill.getType() == SkillType.GRAMMAR
                || containsSkillText(skill, "grammar", "particle", "word_order", "sentence_order"));
    }

    private boolean isVocabularyRelated(Skill skill) {
        return skill != null && (skill.getType() == SkillType.VOCABULARY
                || containsSkillText(skill, "vocabulary", "vocab"));
    }

    private boolean isWritingRelated(Skill skill) {
        return skill != null && (skill.getType() == SkillType.GRAMMAR
                || containsSkillText(skill, "grammar", "particle", "word_order", "sentence_order"));
    }

    private boolean matchesFocusSkill(FocusSkill focusSkill, Skill skill) {
        if (skill == null || skill.getType() == null) return false;
        return skill.getType().name().equals(focusSkill.name());
    }

    private boolean containsSkillText(Skill skill, String... keywords) {
        String code = skill.getCode() == null ? "" : skill.getCode().toLowerCase(Locale.ROOT);
        String name = skill.getNameVi() == null ? "" : skill.getNameVi().toLowerCase(Locale.ROOT);
        for (String keyword : keywords) {
            if (code.contains(keyword) || name.contains(keyword)) return true;
        }
        return false;
    }

    private String appendGoalReason(String reason, Optional<LearningGoal> activeGoal) {
        if (activeGoal.isEmpty()) {
            return reason;
        }
        return reason + " Phù hợp với mục tiêu " + activeGoal.get().getGoalType().name() + " hiện tại.";
    }

    private double calculatePriorityScore(
            double weaknessScore,
            double forgettingRisk,
            double goalRelevance,
            double prerequisiteImportance,
            double timeFit,
            double recentPracticePenalty
    ) {
        return clamp(
                0.30 * weaknessScore
                        + 0.25 * forgettingRisk
                        + 0.20 * goalRelevance
                        + 0.15 * prerequisiteImportance
                        + 0.10 * timeFit
                        - recentPracticePenalty
        );
    }

    private double calculateForgettingRisk(LocalDateTime lastPracticedAt) {
        if (lastPracticedAt == null) {
            return 80.0;
        }
        long days = ChronoUnit.DAYS.between(lastPracticedAt.toLocalDate(), LocalDate.now());
        if (days >= 7) {
            return 90.0;
        }
        if (days >= 3) {
            return 60.0;
        }
        if (days >= 1) {
            return 30.0;
        }
        return 10.0;
    }

    private double calculatePrerequisiteImportance(Skill skill) {
        if (skill == null || skill.getId() == null) {
            return 50.0;
        }
        return skillPrerequisiteRepository.existsByPrerequisiteSkillId(skill.getId()) ? 80.0 : 50.0;
    }

    private double calculateTimeFit(int availableMinutes) {
        if (availableMinutes <= 15) {
            return 60.0;
        }
        if (availableMinutes <= 30) {
            return 80.0;
        }
        return 70.0;
    }

    private double calculateRecentPracticePenalty(LocalDateTime lastPracticedAt) {
        if (lastPracticedAt == null) {
            return 0.0;
        }
        return lastPracticedAt.toLocalDate().isEqual(LocalDate.now()) ? 20.0 : 0.0;
    }

    private Recommendation findRecommendation(Long recommendationId) {
        return recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay recommendation voi id: " + recommendationId));
    }

    private String buildSkillReason(Skill skill, double masteryScore, double forgettingRisk, double recentPracticePenalty) {
        String skillName = skill == null ? "kỹ năng này" : skill.getNameVi();
        if (recentPracticePenalty > 0) {
            return "Ôn nhẹ " + skillName + " vì bạn vừa luyện hôm nay; hoạt động này được giảm ưu tiên để tránh lặp quá nhiều.";
        }
        if (masteryScore < 50.0) {
            return "Học lại " + skillName + " vì mức thành thạo hiện tại còn thấp và cần củng cố nền tảng.";
        }
        if (forgettingRisk >= 60.0) {
            return "Ôn lại " + skillName + " vì lần luyện gần nhất đã cách vài ngày và nguy cơ quên đang tăng.";
        }
        return "Ôn tập " + skillName + " để duy trì nhịp tiến bộ hiện tại.";
    }

    private String buildErrorReason(Skill skill, int repeatedCount) {
        String skillName = skill == null ? "lỗi sai này" : skill.getNameVi();
        if (repeatedCount >= 3) {
            return "Luyện lại " + skillName + " vì lỗi liên quan đã xuất hiện " + repeatedCount + " lần.";
        }
        return "Luyện lại " + skillName + " vì Sổ tay lỗi sai đang có nội dung cần ôn.";
    }

    private RecommendationResponse toResponse(Recommendation recommendation) {
        Skill skill = recommendation.getSkill();
        return new RecommendationResponse(
                recommendation.getId(),
                recommendation.getUserId(),
                recommendation.getType(),
                recommendation.getTargetType(),
                recommendation.getTargetId(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                skill == null ? null : skill.getNameVi(),
                recommendation.getPriorityScore(),
                recommendation.getWeaknessScore(),
                recommendation.getForgettingRisk(),
                recommendation.getGoalRelevance(),
                recommendation.getPrerequisiteImportance(),
                recommendation.getTimeFit(),
                recommendation.getRecentPracticePenalty(),
                recommendation.getReasonText(),
                actionLabel(recommendation),
                actionPath(recommendation),
                recommendation.getType() == RecommendationType.PRACTICE_ERROR ? 10 : 15,
                recommendation.getStatus(),
                recommendation.getCreatedAt(),
                recommendation.getUpdatedAt()
        );
    }

    private String actionLabel(Recommendation recommendation) {
        if (recommendation.getType() == RecommendationType.PRACTICE_ERROR) return "Luyện lỗi này";
        Skill skill = recommendation.getSkill();
        if (skill == null || skill.getType() == null) return "Bắt đầu ôn";
        return switch (skill.getType()) {
            case LISTENING, READING -> "Mở lộ trình";
            case WRITING -> "Luyện viết";
            case SPEAKING, PRONUNCIATION -> "Mở bài học";
            default -> "Bắt đầu ôn";
        };
    }

    private String actionPath(Recommendation recommendation) {
        if (recommendation.getType() == RecommendationType.PRACTICE_ERROR) {
            return "/reviews?recommendationId=" + recommendation.getId();
        }
        Skill skill = recommendation.getSkill();
        if (skill == null || skill.getType() == null) return "/reviews?recommendationId=" + recommendation.getId();
        return switch (skill.getType()) {
            case LISTENING, READING -> "/roadmap";
            case WRITING -> "/writing";
            case SPEAKING, PRONUNCIATION -> "/courses/topik-i/level-1/chapters/1";
            default -> "/reviews?recommendationId=" + recommendation.getId();
        };
    }

    private double valueOrDefault(Double value, double defaultValue) {
        return value == null ? defaultValue : value;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }
}

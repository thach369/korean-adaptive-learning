package com.koreanlearning.dashboard;

import com.koreanlearning.dashboard.dto.DashboardSummaryResponse;
import com.koreanlearning.dashboard.dto.ErrorSummaryItem;
import com.koreanlearning.dashboard.dto.LearningStatsResponse;
import com.koreanlearning.dashboard.dto.RecommendationSummaryItem;
import com.koreanlearning.dashboard.dto.SkillSummaryItem;
import com.koreanlearning.dashboard.dto.TodayPlanResponse;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.recommendation.Recommendation;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.skill.Skill;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int SUMMARY_LIMIT = 5;
    private static final String EMPTY_PLAN_MESSAGE =
            "Bạn chưa có kế hoạch hôm nay. Hãy tạo kế hoạch dựa trên thời gian học của bạn.";
    private static final String AVAILABLE_PLAN_MESSAGE = "Kế hoạch học hôm nay đã sẵn sàng.";

    private final LearnerSkillProfileRepository profileRepository;
    private final ErrorEntryRepository errorEntryRepository;
    private final RecommendationRepository recommendationRepository;

    public DashboardService(
            LearnerSkillProfileRepository profileRepository,
            ErrorEntryRepository errorEntryRepository,
            RecommendationRepository recommendationRepository
    ) {
        this.profileRepository = profileRepository;
        this.errorEntryRepository = errorEntryRepository;
        this.recommendationRepository = recommendationRepository;
    }

    public DashboardSummaryResponse getDashboardSummary(Long userId) {
        List<LearnerSkillProfile> profiles = profileRepository.findByUserId(userId);
        List<LearnerSkillProfile> assessmentProfiles = assessmentProfiles(profiles);
        List<ErrorEntry> errors = errorEntryRepository.findByUserId(userId);
        List<Recommendation> recommendations = recommendationRepository.findByUserId(userId);

        Double averageMastery = assessmentProfiles.stream()
                .mapToDouble(profile -> valueOrZero(profile.getMasteryScore()))
                .average()
                .stream().boxed().findFirst().orElse(null);
        Double averageConfidence = assessmentProfiles.stream()
                .mapToDouble(profile -> valueOrZero(profile.getConfidenceScore()))
                .average()
                .stream().boxed().findFirst().orElse(null);

        List<RecommendationSummaryItem> latestRecommendations = recommendations.stream()
                .filter(item -> item.getStatus() == RecommendationStatus.PENDING)
                .sorted(recommendationPriorityComparator())
                .limit(SUMMARY_LIMIT)
                .map(this::toRecommendationItem)
                .toList();

        return new DashboardSummaryResponse(
                userId,
                assessmentProfiles.size(),
                averageMastery,
                averageConfidence,
                sortSkills(assessmentProfiles, true, SUMMARY_LIMIT),
                sortSkills(assessmentProfiles, false, SUMMARY_LIMIT),
                errors.stream().filter(this::isPendingError).count(),
                errors.stream().filter(error -> error.getSeverity() == ErrorSeverity.HIGH).count(),
                recommendations.stream().filter(item -> item.getStatus() == RecommendationStatus.PENDING).count(),
                latestRecommendations,
                sortErrors(errors.stream().filter(this::isPendingError).toList(), SUMMARY_LIMIT)
        );
    }

    public LearningStatsResponse getLearningStats(Long userId) {
        List<LearnerSkillProfile> profiles = assessmentProfiles(profileRepository.findByUserId(userId));
        List<ErrorEntry> errors = errorEntryRepository.findByUserId(userId);
        List<Recommendation> recommendations = recommendationRepository.findByUserId(userId);

        long totalAttempts = profiles.stream().mapToLong(profile -> valueOrZero(profile.getAttemptCount())).sum();
        long totalCorrect = profiles.stream().mapToLong(profile -> valueOrZero(profile.getCorrectCount())).sum();
        double accuracyRate = totalAttempts == 0 ? 0.0 : totalCorrect * 100.0 / totalAttempts;

        return new LearningStatsResponse(
                userId,
                totalAttempts,
                totalCorrect,
                accuracyRate,
                (long) errors.size(),
                errors.stream().filter(error -> error.getStatus() == ErrorStatus.RESOLVED).count(),
                errors.stream().filter(error -> error.getStatus() == ErrorStatus.NEED_REVIEW).count(),
                (long) recommendations.size(),
                recommendations.stream().filter(item -> item.getStatus() == RecommendationStatus.COMPLETED).count(),
                recommendations.stream().filter(item -> item.getStatus() == RecommendationStatus.PENDING).count()
        );
    }

    public List<SkillSummaryItem> getWeakestSkills(Long userId, int limit) {
        return sortSkills(assessmentProfiles(profileRepository.findByUserId(userId)), true, limit);
    }

    public List<SkillSummaryItem> getStrongestSkills(Long userId, int limit) {
        return sortSkills(assessmentProfiles(profileRepository.findByUserId(userId)), false, limit);
    }

    public List<ErrorSummaryItem> getRecentErrors(Long userId, int limit) {
        return sortErrors(errorEntryRepository.findByUserId(userId), limit);
    }

    public TodayPlanResponse getTodayPlan(Long userId) {
        List<RecommendationSummaryItem> items = recommendationRepository
                .findByUserIdAndStatusOrderByPriorityScoreDesc(userId, RecommendationStatus.PENDING)
                .stream()
                .filter(item -> item.getStatus() == RecommendationStatus.PENDING)
                .sorted(recommendationPriorityComparator())
                .limit(SUMMARY_LIMIT)
                .map(this::toRecommendationItem)
                .toList();
        return new TodayPlanResponse(
                userId,
                items,
                items.isEmpty() ? EMPTY_PLAN_MESSAGE : AVAILABLE_PLAN_MESSAGE
        );
    }

    private List<SkillSummaryItem> sortSkills(
            List<LearnerSkillProfile> profiles,
            boolean ascending,
            int limit
    ) {
        Comparator<LearnerSkillProfile> comparator = Comparator.comparingDouble(
                profile -> valueOrZero(profile.getMasteryScore())
        );
        if (!ascending) {
            comparator = comparator.reversed();
        }
        return profiles.stream()
                .sorted(comparator.thenComparing(profile -> profile.getSkill().getId()))
                .limit(limit)
                .map(this::toSkillItem)
                .toList();
    }

    private List<ErrorSummaryItem> sortErrors(List<ErrorEntry> errors, int limit) {
        return errors.stream()
                .sorted(Comparator.comparing(
                        ErrorEntry::getLastOccurredAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .limit(limit)
                .map(this::toErrorItem)
                .toList();
    }

    private Comparator<Recommendation> recommendationPriorityComparator() {
        return Comparator.comparing(
                Recommendation::getPriorityScore,
                Comparator.nullsLast(Comparator.reverseOrder())
        ).thenComparing(
                Recommendation::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())
        );
    }

    private boolean isPendingError(ErrorEntry error) {
        return error.getStatus() == ErrorStatus.NEED_REVIEW || error.getStatus() == ErrorStatus.PRACTICING;
    }

    private List<LearnerSkillProfile> assessmentProfiles(List<LearnerSkillProfile> profiles) {
        List<LearnerSkillProfile> assessed = profiles.stream()
                .filter(profile -> valueOrZero(profile.getAttemptCount()) > 0)
                .toList();
        List<LearnerSkillProfile> competencies = assessed.stream()
                .filter(profile -> profile.getSkill().getCode() != null
                        && profile.getSkill().getCode().startsWith("competency_"))
                .toList();
        return competencies.isEmpty() ? assessed : competencies;
    }

    private SkillSummaryItem toSkillItem(LearnerSkillProfile profile) {
        Skill skill = profile.getSkill();
        return new SkillSummaryItem(
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                profile.getMasteryScore(),
                profile.getConfidenceScore(),
                profile.getAttemptCount(),
                profile.getCorrectCount(),
                profile.getLastPracticedAt()
        );
    }

    private ErrorSummaryItem toErrorItem(ErrorEntry error) {
        Skill skill = error.getSkill();
        return new ErrorSummaryItem(
                error.getId(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                error.getErrorType(),
                error.getSeverity(),
                error.getRepeatedCount(),
                error.getStatus(),
                error.getOriginalText(),
                error.getCorrectedText(),
                error.getExplanationVi(),
                error.getLastOccurredAt()
        );
    }

    private RecommendationSummaryItem toRecommendationItem(Recommendation recommendation) {
        Skill skill = recommendation.getSkill();
        return new RecommendationSummaryItem(
                recommendation.getId(),
                recommendation.getType(),
                recommendation.getTargetType(),
                recommendation.getTargetId(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                skill == null ? null : skill.getNameVi(),
                recommendation.getPriorityScore(),
                recommendation.getReasonText(),
                recommendationActionLabel(recommendation),
                recommendationActionPath(recommendation),
                recommendation.getType() == com.koreanlearning.recommendation.RecommendationType.PRACTICE_ERROR ? 10 : 15,
                recommendation.getStatus(),
                recommendation.getCreatedAt()
        );
    }

    private double valueOrZero(Double value) {
        return value == null ? 0.0 : value;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String recommendationActionLabel(Recommendation recommendation) {
        if (recommendation.getType() == com.koreanlearning.recommendation.RecommendationType.PRACTICE_ERROR) {
            return "Luyện lỗi này";
        }
        Skill skill = recommendation.getSkill();
        if (skill == null || skill.getType() == null) return "Bắt đầu ôn";
        return switch (skill.getType()) {
            case LISTENING, READING -> "Mở lộ trình";
            case WRITING -> "Luyện viết";
            case SPEAKING, PRONUNCIATION -> "Mở bài học";
            default -> "Bắt đầu ôn";
        };
    }

    private String recommendationActionPath(Recommendation recommendation) {
        if (recommendation.getType() == com.koreanlearning.recommendation.RecommendationType.PRACTICE_ERROR) {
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
}

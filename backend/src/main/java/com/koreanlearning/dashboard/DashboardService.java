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
            "Chưa có đề xuất. Hãy gọi POST /api/v1/recommendations/daily-plan để tạo kế hoạch hôm nay.";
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
        List<ErrorEntry> errors = errorEntryRepository.findByUserId(userId);
        List<Recommendation> recommendations = recommendationRepository.findByUserId(userId);

        double averageMastery = profiles.stream()
                .mapToDouble(profile -> valueOrZero(profile.getMasteryScore()))
                .average()
                .orElse(0.0);
        double averageConfidence = profiles.stream()
                .mapToDouble(profile -> valueOrZero(profile.getConfidenceScore()))
                .average()
                .orElse(0.0);

        List<RecommendationSummaryItem> latestRecommendations = recommendations.stream()
                .filter(item -> item.getStatus() == RecommendationStatus.PENDING)
                .sorted(recommendationPriorityComparator())
                .limit(SUMMARY_LIMIT)
                .map(this::toRecommendationItem)
                .toList();

        return new DashboardSummaryResponse(
                userId,
                profiles.size(),
                averageMastery,
                averageConfidence,
                sortSkills(profiles, true, SUMMARY_LIMIT),
                sortSkills(profiles, false, SUMMARY_LIMIT),
                errors.stream().filter(this::isPendingError).count(),
                errors.stream().filter(error -> error.getSeverity() == ErrorSeverity.HIGH).count(),
                recommendations.stream().filter(item -> item.getStatus() == RecommendationStatus.PENDING).count(),
                latestRecommendations,
                sortErrors(errors, SUMMARY_LIMIT)
        );
    }

    public LearningStatsResponse getLearningStats(Long userId) {
        List<LearnerSkillProfile> profiles = profileRepository.findByUserId(userId);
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
        return sortSkills(profileRepository.findByUserId(userId), true, limit);
    }

    public List<SkillSummaryItem> getStrongestSkills(Long userId, int limit) {
        return sortSkills(profileRepository.findByUserId(userId), false, limit);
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
                recommendation.getPriorityScore(),
                recommendation.getReasonText(),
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
}

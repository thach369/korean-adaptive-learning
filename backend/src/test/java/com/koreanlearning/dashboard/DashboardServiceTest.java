package com.koreanlearning.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;

import com.koreanlearning.dashboard.dto.DashboardSummaryResponse;
import com.koreanlearning.dashboard.dto.ErrorSummaryItem;
import com.koreanlearning.dashboard.dto.LearningStatsResponse;
import com.koreanlearning.dashboard.dto.SkillSummaryItem;
import com.koreanlearning.dashboard.dto.TodayPlanResponse;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.recommendation.Recommendation;
import com.koreanlearning.recommendation.RecommendationActionResolver;
import com.koreanlearning.recommendation.RecommendationActivityService;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.recommendation.RecommendationTargetType;
import com.koreanlearning.recommendation.RecommendationType;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private LearnerSkillProfileRepository profileRepository;

    @Mock
    private ErrorEntryRepository errorEntryRepository;

    @Mock
    private RecommendationRepository recommendationRepository;

    @Mock
    private RecommendationActivityService activityService;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(
                profileRepository,
                errorEntryRepository,
                recommendationRepository,
                activityService,
                new RecommendationActionResolver()
        );
        lenient().when(activityService.isAvailable(any(Recommendation.class))).thenReturn(true);
    }

    @Test
    void shouldReturnZeroSummaryWhenUserHasNoData() {
        when(profileRepository.findByUserId(10L)).thenReturn(List.of());
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of());
        when(recommendationRepository.findByUserId(10L)).thenReturn(List.of());

        DashboardSummaryResponse response = dashboardService.getDashboardSummary(10L);

        assertThat(response.totalSkillsTracked()).isZero();
        assertThat(response.averageMasteryScore()).isNull();
        assertThat(response.averageConfidenceScore()).isNull();
        assertThat(response.weakestSkills()).isEmpty();
        assertThat(response.strongestSkills()).isEmpty();
        assertThat(response.recentErrors()).isEmpty();
        assertThat(response.latestRecommendations()).isEmpty();
    }

    @Test
    void shouldCalculateAverageMasteryScore() {
        when(profileRepository.findByUserId(10L)).thenReturn(List.of(
                profile(10L, skill(1L, "skill_a"), 40.0, 20.0, 2, 1),
                profile(10L, skill(2L, "skill_b"), 80.0, 60.0, 4, 3)
        ));
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of());
        when(recommendationRepository.findByUserId(10L)).thenReturn(List.of());

        DashboardSummaryResponse response = dashboardService.getDashboardSummary(10L);

        assertThat(response.averageMasteryScore()).isEqualTo(60.0);
        assertThat(response.averageConfidenceScore()).isEqualTo(40.0);
    }

    @Test
    void shouldSortWeakestSkillsByMasteryAscending() {
        when(profileRepository.findByUserId(10L)).thenReturn(unsortedProfiles());

        List<SkillSummaryItem> items = dashboardService.getWeakestSkills(10L, 3);

        assertThat(items).extracting(SkillSummaryItem::masteryScore)
                .containsExactly(20.0, 50.0, 90.0);
    }

    @Test
    void shouldSortStrongestSkillsByMasteryDescending() {
        when(profileRepository.findByUserId(10L)).thenReturn(unsortedProfiles());

        List<SkillSummaryItem> items = dashboardService.getStrongestSkills(10L, 3);

        assertThat(items).extracting(SkillSummaryItem::masteryScore)
                .containsExactly(90.0, 50.0, 20.0);
    }

    @Test
    void shouldSortRecentErrorsByLastOccurredAtDescending() {
        ErrorEntry older = error(1L, LocalDateTime.parse("2026-07-15T09:00:00"));
        ErrorEntry newest = error(2L, LocalDateTime.parse("2026-07-17T09:00:00"));
        ErrorEntry middle = error(3L, LocalDateTime.parse("2026-07-16T09:00:00"));
        older.setOriginalText("저는 집에 공부해요");
        middle.setOriginalText("친구는 도서관에 공부해요");
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of(older, newest, middle));

        List<ErrorSummaryItem> items = dashboardService.getRecentErrors(10L, 3);

        assertThat(items).extracting(ErrorSummaryItem::errorId).containsExactly(2L, 3L, 1L);
    }

    @Test
    void shouldReturnOnlyPendingRecommendationsInTodayPlan() {
        Recommendation lowPriority = recommendation(1L, 40.0, RecommendationStatus.PENDING);
        Recommendation completed = recommendation(2L, 100.0, RecommendationStatus.COMPLETED);
        Recommendation highPriority = recommendation(3L, 90.0, RecommendationStatus.PENDING);
        when(recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                10L,
                RecommendationStatus.PENDING
        )).thenReturn(List.of(lowPriority, completed, highPriority));

        TodayPlanResponse response = dashboardService.getTodayPlan(10L);

        assertThat(response.items()).hasSize(2);
        assertThat(response.items()).allMatch(item -> item.status() == RecommendationStatus.PENDING);
        assertThat(response.items()).extracting(item -> item.recommendationId()).containsExactly(3L, 1L);
    }

    @Test
    void shouldLimitTodayPlanToThreeConcreteActivities() {
        when(recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                10L,
                RecommendationStatus.PENDING
        )).thenReturn(List.of(
                recommendation(1L, 100.0, RecommendationStatus.PENDING),
                recommendation(2L, 90.0, RecommendationStatus.PENDING),
                recommendation(3L, 80.0, RecommendationStatus.PENDING),
                recommendation(4L, 70.0, RecommendationStatus.PENDING)
        ));

        TodayPlanResponse response = dashboardService.getTodayPlan(10L);

        assertThat(response.items()).hasSize(3);
        assertThat(response.items()).allSatisfy(item -> {
            assertThat(item.actionPath()).startsWith("/practice/session?");
            assertThat(item.estimatedMinutes()).isEqualTo(5);
        });
    }

    @Test
    void shouldMergeEquivalentRecentErrorsIntoOneCard() {
        ErrorEntry older = error(1L, LocalDateTime.parse("2026-07-15T09:00:00"));
        ErrorEntry newest = error(2L, LocalDateTime.parse("2026-07-17T09:00:00"));
        older.setSkill(skill(8L, "competency_writing"));
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of(older, newest));

        List<ErrorSummaryItem> items = dashboardService.getRecentErrors(10L, 5);

        assertThat(items).hasSize(1);
        assertThat(items.getFirst().errorId()).isEqualTo(2L);
    }

    @Test
    void shouldReturnUserFriendlyMessageWhenTodayPlanIsEmpty() {
        when(recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                10L,
                RecommendationStatus.PENDING
        )).thenReturn(List.of());

        TodayPlanResponse response = dashboardService.getTodayPlan(10L);

        assertThat(response.items()).isEmpty();
        assertThat(response.message())
                .isEqualTo("Bạn chưa có kế hoạch hôm nay. Hãy tạo kế hoạch dựa trên thời gian học của bạn.")
                .doesNotContain("POST", "/api/");
    }

    @Test
    void shouldCalculateLearningStatsAccuracyRate() {
        when(profileRepository.findByUserId(10L)).thenReturn(List.of(
                profile(10L, skill(1L, "skill_a"), 50.0, 20.0, 4, 3),
                profile(10L, skill(2L, "skill_b"), 70.0, 40.0, 6, 5)
        ));
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of(
                error(1L, LocalDateTime.parse("2026-07-16T09:00:00"))
        ));
        when(recommendationRepository.findByUserId(10L)).thenReturn(List.of(
                recommendation(1L, 90.0, RecommendationStatus.PENDING),
                recommendation(2L, 60.0, RecommendationStatus.COMPLETED)
        ));

        LearningStatsResponse response = dashboardService.getLearningStats(10L);

        assertThat(response.totalAttempts()).isEqualTo(10L);
        assertThat(response.totalCorrect()).isEqualTo(8L);
        assertThat(response.accuracyRate()).isEqualTo(80.0);
        assertThat(response.totalErrors()).isEqualTo(1L);
        assertThat(response.totalRecommendations()).isEqualTo(2L);
        assertThat(response.pendingRecommendations()).isEqualTo(1L);
        assertThat(response.completedRecommendations()).isEqualTo(1L);
    }

    private List<LearnerSkillProfile> unsortedProfiles() {
        return List.of(
                profile(10L, skill(1L, "middle"), 50.0, 30.0, 2, 1),
                profile(10L, skill(2L, "strong"), 90.0, 80.0, 4, 4),
                profile(10L, skill(3L, "weak"), 20.0, 20.0, 3, 1)
        );
    }

    private LearnerSkillProfile profile(
            Long userId,
            Skill skill,
            Double mastery,
            Double confidence,
            Integer attempts,
            Integer correct
    ) {
        LearnerSkillProfile profile = new LearnerSkillProfile(userId, skill);
        profile.setId(skill.getId() + 100L);
        profile.setMasteryScore(mastery);
        profile.setConfidenceScore(confidence);
        profile.setAttemptCount(attempts);
        profile.setCorrectCount(correct);
        profile.setLastPracticedAt(LocalDateTime.parse("2026-07-17T08:00:00"));
        return profile;
    }

    private ErrorEntry error(Long id, LocalDateTime lastOccurredAt) {
        Skill skill = skill(4L, "particle_e_eseo");
        ErrorEntry error = new ErrorEntry(
                10L,
                skill,
                ErrorSourceType.WRITING,
                100L,
                "학교에 공부해요",
                "학교에서 공부해요",
                ErrorType.PARTICLE_ERROR,
                "Dùng 에서 khi hành động diễn ra tại địa điểm.",
                ErrorSeverity.MEDIUM
        );
        error.setId(id);
        error.setStatus(ErrorStatus.NEED_REVIEW);
        error.setRepeatedCount(1);
        error.setLastOccurredAt(lastOccurredAt);
        return error;
    }

    private Recommendation recommendation(Long id, Double priority, RecommendationStatus status) {
        Skill skill = skill(4L, "particle_e_eseo");
        Recommendation recommendation = new Recommendation(
                10L,
                RecommendationType.PRACTICE_ERROR,
                RecommendationTargetType.SKILL,
                skill.getId(),
                skill,
                priority,
                80.0,
                60.0,
                70.0,
                80.0,
                80.0,
                0.0,
                "Ôn lại trợ từ 에/에서"
        );
        recommendation.setId(id);
        recommendation.setStatus(status);
        recommendation.setCreatedAt(LocalDateTime.parse("2026-07-17T08:00:00"));
        return recommendation;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 2, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        return skill;
    }
}

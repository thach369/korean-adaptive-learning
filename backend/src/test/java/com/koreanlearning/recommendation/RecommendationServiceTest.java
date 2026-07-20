package com.koreanlearning.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.goal.FocusSkill;
import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.KoreanLevel;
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
import com.koreanlearning.user.UserAccount;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private RecommendationRepository recommendationRepository;

    @Mock
    private LearnerSkillProfileRepository learnerSkillProfileRepository;

    @Mock
    private ErrorEntryRepository errorEntryRepository;

    @Mock
    private SkillPrerequisiteRepository skillPrerequisiteRepository;

    @Mock
    private LearningGoalRepository learningGoalRepository;

    @Mock
    private RecommendationActivityService activityService;

    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService = new RecommendationService(
                recommendationRepository,
                learnerSkillProfileRepository,
                errorEntryRepository,
                skillPrerequisiteRepository,
                learningGoalRepository,
                activityService,
                new RecommendationActionResolver()
        );
        lenient().when(activityService.isAvailable(any(Skill.class))).thenReturn(true);
        lenient().when(activityService.isAvailable(any(ErrorEntry.class))).thenReturn(true);
    }

    @Test
    void shouldNotCreateRecommendationWithoutAvailablePracticeActivity() {
        Skill skill = skill(4L, "competency_listening", "Nghe", SkillType.LISTENING);
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());
        when(learnerSkillProfileRepository.findByUserId(10L))
                .thenReturn(List.of(profile(10L, skill, 30.0, LocalDateTime.now().minusDays(2))));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());
        when(activityService.isAvailable(skill)).thenReturn(false);

        DailyPlanResponse response = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        );

        assertThat(response.recommendations()).isEmpty();
    }

    @Test
    void shouldIncreaseGoalRelevanceForTopikRelatedSkill() {
        Skill grammarSkill = skill(4L, "particle_e_eseo", "Trợ từ 에/에서", SkillType.GRAMMAR);
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L))
                .thenReturn(Optional.of(goal(GoalType.TOPIK, null)));
        when(learnerSkillProfileRepository.findByUserId(10L))
                .thenReturn(List.of(profile(10L, grammarSkill, 40.0, null)));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        );

        assertThat(response.recommendations().get(0).goalRelevance()).isEqualTo(85.0);
        assertThat(response.recommendations().get(0).reasonText()).contains("TOPIK");
    }

    @Test
    void shouldGiveGrammarSkillHigherRelevanceForGrammarFocus() {
        Skill grammarSkill = skill(4L, "particle_e_eseo", "Trợ từ 에/에서", SkillType.GRAMMAR);
        Skill listeningSkill = skill(5L, "basic_listening", "Nghe cơ bản", SkillType.LISTENING);
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L))
                .thenReturn(Optional.of(goal(GoalType.GENERAL, FocusSkill.GRAMMAR)));
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(
                profile(10L, grammarSkill, 40.0, null),
                profile(10L, listeningSkill, 40.0, null)
        ));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(any())).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        );

        RecommendationResponse grammar = response.recommendations().stream()
                .filter(item -> item.skillCode().equals("particle_e_eseo"))
                .findFirst().orElseThrow();
        RecommendationResponse listening = response.recommendations().stream()
                .filter(item -> item.skillCode().equals("basic_listening"))
                .findFirst().orElseThrow();
        assertThat(grammar.goalRelevance()).isEqualTo(90.0);
        assertThat(listening.goalRelevance()).isEqualTo(65.0);
    }

    @Test
    void shouldFallbackToDefaultGoalRelevanceWithoutActiveGoal() {
        Skill skill = skill(4L, "particle_e_eseo", "Trợ từ 에/에서");
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());
        when(learnerSkillProfileRepository.findByUserId(10L))
                .thenReturn(List.of(profile(10L, skill, 40.0, null)));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        );

        assertThat(response.recommendations().get(0).goalRelevance()).isEqualTo(70.0);
    }

    @Test
    void shouldCreateRecommendationForLowMasterySkill() {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        LearnerSkillProfile profile = profile(10L, skill, 35.0, LocalDateTime.now().minusDays(4));
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(profile));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 5));

        assertThat(response.recommendations()).hasSize(1);
        assertThat(response.recommendations().get(0).type()).isEqualTo(RecommendationType.LEARN_SKILL);
        assertThat(response.recommendations().get(0).weaknessScore()).isEqualTo(65.0);
    }

    @Test
    void shouldApplyRecentPracticePenaltyWhenPracticedToday() {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        LearnerSkillProfile profile = profile(10L, skill, 60.0, LocalDateTime.now());
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(profile));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 5));

        assertThat(response.recommendations().get(0).recentPracticePenalty()).isEqualTo(20.0);
    }

    @Test
    void shouldSetHighForgettingRiskWhenSkillWasNotPracticedForSevenDays() {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        LearnerSkillProfile profile = profile(10L, skill, 60.0, LocalDateTime.now().minusDays(8));
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(profile));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 5));

        assertThat(response.recommendations().get(0).forgettingRisk()).isEqualTo(90.0);
    }

    @Test
    void shouldPrioritizeRepeatedErrorPractice() {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        ErrorEntry error = error(700L, 10L, skill, 3);
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of(error));
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 5));

        RecommendationResponse recommendation = response.recommendations().get(0);
        assertThat(recommendation.type()).isEqualTo(RecommendationType.PRACTICE_ERROR);
        assertThat(recommendation.targetType()).isEqualTo(RecommendationTargetType.ERROR_ENTRY);
        assertThat(recommendation.targetId()).isEqualTo(700L);
        assertThat(recommendation.priorityScore()).isGreaterThan(70.0);
        assertThat(recommendation.actionLabel()).isEqualTo("Luyện lỗi này");
        assertThat(recommendation.actionPath()).isEqualTo(
                "/practice/session?source=recommendation&recommendationId=" + recommendation.id()
        );
    }

    @Test
    void shouldNotRecommendStrongSkillPracticedToday() {
        Skill skill = skill(4L, "competency_reading", "Đọc", SkillType.READING);
        when(learnerSkillProfileRepository.findByUserId(10L))
                .thenReturn(List.of(profile(10L, skill, 85.0, LocalDateTime.now())));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());

        DailyPlanResponse response = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        );

        assertThat(response.recommendations()).isEmpty();
    }

    @Test
    void listeningRecommendationOpensSharedPracticeSession() {
        Skill skill = skill(4L, "competency_listening", "Nghe", SkillType.LISTENING);
        when(learnerSkillProfileRepository.findByUserId(10L))
                .thenReturn(List.of(profile(10L, skill, 35.0, LocalDateTime.now().minusDays(2))));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW))
                .thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        RecommendationResponse recommendation = recommendationService.generateDailyPlan(
                new GenerateRecommendationRequest(10L, 30, 5)
        ).recommendations().getFirst();

        assertThat(recommendation.actionPath()).isEqualTo(
                "/practice/session?source=recommendation&recommendationId=" + recommendation.id()
        );
        assertThat(recommendation.actionLabel()).isEqualTo("Luyện ngay");
    }

    @Test
    void shouldReturnAtMostLimitRecommendations() {
        Skill skill1 = skill(1L, "skill_1", "Skill 1");
        Skill skill2 = skill(2L, "skill_2", "Skill 2");
        Skill skill3 = skill(3L, "skill_3", "Skill 3");
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(
                profile(10L, skill1, 20.0, null),
                profile(10L, skill2, 30.0, null),
                profile(10L, skill3, 40.0, null)
        ));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(any())).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 2));

        assertThat(response.recommendations()).hasSize(2);
    }

    @Test
    void shouldCreateNonBlankReasonText() {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        LearnerSkillProfile profile = profile(10L, skill, 35.0, LocalDateTime.now().minusDays(4));
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of(profile));
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());
        when(skillPrerequisiteRepository.existsByPrerequisiteSkillId(4L)).thenReturn(false);
        mockSaveWithIds();

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, 30, 5));

        assertThat(response.recommendations().get(0).reasonText()).isNotBlank();
    }

    @Test
    void shouldUpdateStatusSuccessfully() {
        Recommendation recommendation = recommendation(100L, RecommendationStatus.PENDING);
        when(recommendationRepository.findById(100L)).thenReturn(Optional.of(recommendation));
        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecommendationResponse response = recommendationService.updateStatus(
                100L,
                new UpdateRecommendationStatusRequest(RecommendationStatus.ACCEPTED)
        );

        assertThat(response.status()).isEqualTo(RecommendationStatus.ACCEPTED);
    }

    @Test
    void shouldCompleteRecommendationSuccessfully() {
        Recommendation recommendation = recommendation(100L, RecommendationStatus.PENDING);
        when(recommendationRepository.findById(100L)).thenReturn(Optional.of(recommendation));
        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecommendationResponse response = recommendationService.completeRecommendation(100L);

        assertThat(response.status()).isEqualTo(RecommendationStatus.COMPLETED);
    }

    @Test
    void shouldReturnEmptyDailyPlanWhenUserHasNoData() {
        when(learnerSkillProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(10L, ErrorStatus.NEED_REVIEW)).thenReturn(List.of());

        DailyPlanResponse response = recommendationService.generateDailyPlan(new GenerateRecommendationRequest(10L, null, null));

        assertThat(response.availableMinutes()).isEqualTo(30);
        assertThat(response.recommendations()).isEmpty();
    }

    private void mockSaveWithIds() {
        AtomicLong sequence = new AtomicLong(100L);
        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation recommendation = invocation.getArgument(0);
            recommendation.setId(sequence.getAndIncrement());
            recommendation.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
            recommendation.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
            return recommendation;
        });
    }

    private Recommendation recommendation(Long id, RecommendationStatus status) {
        Skill skill = skill(4L, "particle_e_eseo", "Tro tu e/eseo");
        Recommendation recommendation = new Recommendation(
                10L,
                RecommendationType.REVIEW_SKILL,
                RecommendationTargetType.SKILL,
                skill.getId(),
                skill,
                65.0,
                50.0,
                60.0,
                70.0,
                50.0,
                80.0,
                0.0,
                "De xuat on tap"
        );
        recommendation.setId(id);
        recommendation.setStatus(status);
        recommendation.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        recommendation.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return recommendation;
    }

    private LearnerSkillProfile profile(Long userId, Skill skill, Double masteryScore, LocalDateTime lastPracticedAt) {
        LearnerSkillProfile profile = new LearnerSkillProfile(userId, skill);
        profile.setId(skill.getId() + 100L);
        profile.setMasteryScore(masteryScore);
        profile.setConfidenceScore(30.0);
        profile.setAttemptCount(5);
        profile.setCorrectCount(2);
        profile.setLastPracticedAt(lastPracticedAt);
        profile.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        profile.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return profile;
    }

    private ErrorEntry error(Long id, Long userId, Skill skill, Integer repeatedCount) {
        ErrorEntry errorEntry = new ErrorEntry(
                userId,
                skill,
                ErrorSourceType.QUIZ,
                501L,
                "저는 학교에 공부해요",
                "저는 학교에서 공부해요",
                ErrorType.UNKNOWN,
                "Dung 에서 cho noi dien ra hanh dong.",
                ErrorSeverity.HIGH
        );
        errorEntry.setId(id);
        errorEntry.setRepeatedCount(repeatedCount);
        errorEntry.setStatus(ErrorStatus.NEED_REVIEW);
        errorEntry.setFirstOccurredAt(LocalDateTime.now().minusDays(2));
        errorEntry.setLastOccurredAt(LocalDateTime.now().minusDays(2));
        errorEntry.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        errorEntry.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return errorEntry;
    }

    private Skill skill(Long id, String code, String nameVi) {
        return skill(id, code, nameVi, SkillType.GRAMMAR);
    }

    private Skill skill(Long id, String code, String nameVi, SkillType skillType) {
        Skill skill = new Skill(code, nameVi, null, null, skillType, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }

    private LearningGoal goal(GoalType goalType, FocusSkill focusSkill) {
        UserAccount user = new UserAccount("student@example.com", "hash", "Nguyễn Minh");
        user.setId(10L);
        LearningGoal goal = new LearningGoal(
                user,
                goalType,
                KoreanLevel.BEGINNER,
                KoreanLevel.ELEMENTARY,
                null,
                30,
                null,
                focusSkill
        );
        goal.setId(1L);
        return goal;
    }
}

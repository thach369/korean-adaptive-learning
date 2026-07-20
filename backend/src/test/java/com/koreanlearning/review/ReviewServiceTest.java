package com.koreanlearning.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.lesson.LessonSkillRepository;
import com.koreanlearning.question.Question;
import com.koreanlearning.question.QuestionSkill;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.question.QuestionType;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.review.dto.ReviewSessionResponse;
import com.koreanlearning.review.dto.StartReviewRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewSessionRepository sessionRepository;
    @Mock private ReviewItemRepository itemRepository;
    @Mock private ErrorEntryRepository errorEntryRepository;
    @Mock private LearnerSkillProfileRepository profileRepository;
    @Mock private RecommendationRepository recommendationRepository;
    @Mock private QuestionSkillRepository questionSkillRepository;
    @Mock private LearnerProfileService learnerProfileService;
    @Mock private ErrorNotebookService errorNotebookService;
    @Mock private CompetencyAssessmentService competencyAssessmentService;
    @Mock private SkillRepository skillRepository;
    @Mock private LessonSkillRepository lessonSkillRepository;

    private ReviewService reviewService;
    private List<ReviewItem> savedItems;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(
                sessionRepository,
                itemRepository,
                errorEntryRepository,
                profileRepository,
                recommendationRepository,
                questionSkillRepository,
                learnerProfileService,
                errorNotebookService,
                competencyAssessmentService,
                skillRepository,
                lessonSkillRepository
        );
        savedItems = new ArrayList<>();
    }

    @Test
    void shouldStartInProgressReviewSuccessfully() {
        Skill skill = skill(1L, "particle_e_eseo");
        Question question = question(11L, "학교에서 공부해요");
        prepareMixedStart(List.of(), List.of(profile(skill, 35.0)));
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(1L))
                .thenReturn(List.of(new QuestionSkill(question, skill, 1.0, true)));

        ReviewSessionResponse response = reviewService.startReview(10L, new StartReviewRequest(null, 5));

        assertThat(response.status()).isEqualTo(ReviewSessionStatus.IN_PROGRESS);
        assertThat(response.reviewType()).isEqualTo(ReviewType.MIXED);
        assertThat(response.totalItems()).isEqualTo(1);
    }

    @Test
    void shouldPrioritizeHighRepeatedError() {
        ErrorEntry normal = error(1L, null, 1, ErrorSeverity.MEDIUM);
        ErrorEntry highRepeated = error(2L, null, 4, ErrorSeverity.HIGH);
        prepareMixedStart(List.of(normal, highRepeated), List.of());

        reviewService.startReview(10L, new StartReviewRequest(ReviewType.MIXED, 1));

        assertThat(savedItems).hasSize(1);
        assertThat(savedItems.getFirst().getErrorEntryId()).isEqualTo(2L);
    }


    @Test
    void skillPracticeShouldUseEveryAvailableQuestionWithoutRepeating() {
        Skill skill = skill(1L, "competency_grammar");
        Question first = question(11L, "A");
        Question second = question(12L, "B");
        Question third = question(13L, "C");
        when(sessionRepository.findByUserIdAndStatus(10L, ReviewSessionStatus.IN_PROGRESS))
                .thenReturn(List.of());
        when(skillRepository.findByCode("grammar")).thenReturn(Optional.empty());
        when(skillRepository.findByCode("competency_grammar")).thenReturn(Optional.of(skill));
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(1L)).thenReturn(List.of(
                new QuestionSkill(first, skill, 1.0, true),
                new QuestionSkill(second, skill, 1.0, true),
                new QuestionSkill(second, skill, 1.0, false),
                new QuestionSkill(third, skill, 1.0, true)
        ));
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> {
            ReviewSession session = invocation.getArgument(0);
            if (session.getId() == null) session.setId(100L);
            return session;
        });
        AtomicLong itemIds = new AtomicLong(200L);
        when(itemRepository.save(any(ReviewItem.class))).thenAnswer(invocation -> {
            ReviewItem item = invocation.getArgument(0);
            item.setId(itemIds.getAndIncrement());
            savedItems.add(item);
            return item;
        });
        when(itemRepository.findBySessionId(100L)).thenAnswer(invocation -> List.copyOf(savedItems));

        ReviewSessionResponse response = reviewService.startReview(10L, new StartReviewRequest(
                ReviewType.WEAK_SKILL, 5, null, null,
                PracticeSource.SKILL, "GRAMMAR", null, null
        ));

        assertThat(response.totalItems()).isEqualTo(3);
        assertThat(response.items()).extracting(item -> item.questionId()).containsExactly(11L, 12L, 13L);
    }

    @Test
    void shouldCreateReviewItemFromQuestionForWeakSkill() {
        Skill skill = skill(1L, "past_tense");
        Question question = question(11L, "먹었어요");
        prepareMixedStart(List.of(), List.of(profile(skill, 30.0)));
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(1L))
                .thenReturn(List.of(new QuestionSkill(question, skill, 1.0, true)));

        reviewService.startReview(10L, new StartReviewRequest(ReviewType.MIXED, 5));

        assertThat(savedItems).hasSize(1);
        assertThat(savedItems.getFirst().getQuestion().getId()).isEqualTo(11L);
        assertThat(savedItems.getFirst().getSkill().getId()).isEqualTo(1L);
    }

    @Test
    void shouldFindQuestionByTypeForAggregatedCompetencySkill() {
        Skill competency = skill(50L, "competency_grammar");
        Skill specificGrammar = skill(1L, "particle_e_eseo");
        Question question = question(11L, "학교에서 공부해요");
        prepareMixedStart(List.of(), List.of(profile(competency, 30.0)));
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(50L)).thenReturn(List.of());
        when(questionSkillRepository.findAll())
                .thenReturn(List.of(new QuestionSkill(question, specificGrammar, 1.0, true)));

        ReviewSessionResponse response = reviewService.startReview(10L, new StartReviewRequest(ReviewType.MIXED, 5));

        assertThat(response.totalItems()).isEqualTo(1);
        assertThat(savedItems.getFirst().getQuestion().getId()).isEqualTo(11L);
    }

    @Test
    void shouldStartFocusedReviewForSelectedError() {
        ErrorEntry selectedError = error(2L, null, 3, ErrorSeverity.HIGH);
        when(sessionRepository.findByUserIdAndStatus(10L, ReviewSessionStatus.IN_PROGRESS)).thenReturn(List.of());
        when(errorEntryRepository.findById(2L)).thenReturn(Optional.of(selectedError));
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> {
            ReviewSession session = invocation.getArgument(0);
            session.setId(100L);
            return session;
        });
        when(itemRepository.save(any(ReviewItem.class))).thenAnswer(invocation -> {
            ReviewItem item = invocation.getArgument(0);
            item.setId(200L);
            savedItems.add(item);
            return item;
        });
        when(itemRepository.findBySessionId(100L)).thenAnswer(invocation -> List.copyOf(savedItems));

        ReviewSessionResponse response = reviewService.startReview(
                10L, new StartReviewRequest(ReviewType.ERROR_REVIEW, 5, null, 2L)
        );

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().errorEntryId()).isEqualTo(2L);
    }


    @Test
    void focusedErrorShouldReplaceUnrelatedCurrentSession() {
        ReviewSession current = session(90L, 10L);
        ErrorEntry selectedError = error(2L, null, 3, ErrorSeverity.HIGH);
        when(sessionRepository.findByUserIdAndStatus(10L, ReviewSessionStatus.IN_PROGRESS))
                .thenReturn(List.of(current));
        when(errorEntryRepository.findById(2L)).thenReturn(Optional.of(selectedError));
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> {
            ReviewSession session = invocation.getArgument(0);
            if (session.getId() == null) session.setId(100L);
            return session;
        });
        when(itemRepository.save(any(ReviewItem.class))).thenAnswer(invocation -> {
            ReviewItem item = invocation.getArgument(0);
            item.setId(200L);
            savedItems.add(item);
            return item;
        });
        when(itemRepository.findBySessionId(100L)).thenAnswer(invocation -> List.copyOf(savedItems));

        ReviewSessionResponse response = reviewService.startReview(
                10L, new StartReviewRequest(ReviewType.ERROR_REVIEW, 5, null, 2L)
        );

        assertThat(current.getStatus()).isEqualTo(ReviewSessionStatus.CANCELLED);
        assertThat(response.sessionId()).isEqualTo(100L);
        assertThat(response.items().getFirst().errorEntryId()).isEqualTo(2L);
    }

    @Test
    void particleErrorShouldUseGrammarSkillInsteadOfVocabulary() {
        Skill vocabulary = skill(9L, "competency_vocabulary");
        Skill particle = skill(1L, "particle_e_eseo");
        ErrorEntry selectedError = error(2L, vocabulary, 1, ErrorSeverity.MEDIUM);
        prepareMixedStart(List.of(selectedError), List.of());
        when(skillRepository.findByCode("particle_e_eseo")).thenReturn(Optional.of(particle));

        reviewService.startReview(10L, new StartReviewRequest(ReviewType.ERROR_REVIEW, 1));

        assertThat(savedItems.getFirst().getSkill().getCode()).isEqualTo("particle_e_eseo");
    }

    @Test
    void shouldReturnEmptySessionWhenUserHasNoReviewData() {
        prepareMixedStart(List.of(), List.of());

        ReviewSessionResponse response = reviewService.startReview(10L, new StartReviewRequest(null, null));

        assertThat(response.status()).isEqualTo(ReviewSessionStatus.IN_PROGRESS);
        assertThat(response.totalItems()).isZero();
        assertThat(response.items()).isEmpty();
    }

    @Test
    void shouldMarkCorrectAnswer() {
        ReviewItem item = reviewItem(null, null, "학교에서 공부해요");
        prepareSubmit(item);
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubmitReviewAnswerResponse response = reviewService.submitAnswer(
                10L, 100L, 200L, new SubmitReviewAnswerRequest(" 학교에서 공부해요 ", 12)
        );

        assertThat(response.correct()).isTrue();
        assertThat(item.getCorrect()).isTrue();
    }

    @Test
    void shouldMarkIncorrectAnswer() {
        ReviewItem item = reviewItem(null, null, "학교에서 공부해요");
        prepareSubmit(item);

        SubmitReviewAnswerResponse response = reviewService.submitAnswer(
                10L, 100L, 200L, new SubmitReviewAnswerRequest("학교에 공부해요", 12)
        );

        assertThat(response.correct()).isFalse();
        assertThat(item.getCorrect()).isFalse();
    }

    @Test
    void shouldUpdateMasteryWhenAnsweringSkillItem() {
        Skill skill = skill(1L, "particle_e_eseo");
        Question question = question(11L, "학교에서 공부해요");
        ReviewItem item = reviewItem(skill, question, question.getCorrectAnswer());
        prepareSubmit(item);
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(learnerProfileService.updateMastery(any(MasteryUpdateRequest.class)))
                .thenReturn(profileResponse(62.0));
        ArgumentCaptor<MasteryUpdateRequest> captor = ArgumentCaptor.forClass(MasteryUpdateRequest.class);

        SubmitReviewAnswerResponse response = reviewService.submitAnswer(
                10L, 100L, 200L, new SubmitReviewAnswerRequest("학교에서 공부해요", 15)
        );

        verify(learnerProfileService).updateMastery(captor.capture());
        assertThat(captor.getValue().sourceType()).isEqualTo(EvidenceSourceType.REVIEW);
        assertThat(captor.getValue().sourceId()).isEqualTo(200L);
        assertThat(captor.getValue().isCorrect()).isTrue();
        assertThat(response.updatedMasteryScore()).isEqualTo(62.0);
        verify(competencyAssessmentService).recordEvidence(
                10L, CompetencySkill.GRAMMAR, EvidenceSourceType.REVIEW, 200L, true, 2, 1.0
        );
    }

    @Test
    void shouldSendReviewOutcomeToErrorNotebook() {
        ReviewItem item = reviewItem(null, null, "correct");
        item.setErrorEntryId(50L);
        prepareSubmit(item);
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        reviewService.submitAnswer(10L, 100L, 200L, new SubmitReviewAnswerRequest("correct", 5));

        verify(errorNotebookService).recordReviewOutcome(50L, true);
    }

    @Test
    void shouldRejectAlreadyAnsweredItem() {
        ReviewItem item = reviewItem(null, null, "correct");
        item.setUserAnswer("old answer");
        item.setAnsweredAt(LocalDateTime.now());
        ReviewSession session = session(100L, 10L);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(itemRepository.findBySessionIdAndId(100L, 200L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> reviewService.submitAnswer(
                10L, 100L, 200L, new SubmitReviewAnswerRequest("correct", null)
        )).isInstanceOf(BadRequestException.class).hasMessageContaining("đã được trả lời");
    }


    @Test
    void shouldSkipItemWithoutUpdatingMasteryOrErrorProgress() {
        ReviewItem item = reviewItem(null, null, "correct");
        prepareSubmit(item);
        when(itemRepository.findBySessionId(100L)).thenReturn(List.of(item));

        ReviewSessionResponse response = reviewService.skipItem(10L, 100L, 200L);

        assertThat(item.getAnsweredAt()).isNotNull();
        assertThat(item.getUserAnswer()).isEqualTo("[SKIPPED]");
        assertThat(item.getCorrect()).isFalse();
        assertThat(response.items().getFirst().answered()).isTrue();
        verify(itemRepository).save(item);
    }

    @Test
    void shouldCompleteReviewAndUpdateCounts() {
        ReviewSession session = session(100L, 10L);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(itemRepository.countBySessionId(100L)).thenReturn(5L);
        when(itemRepository.countBySessionIdAndAnsweredAtIsNotNull(100L)).thenReturn(5L);
        when(itemRepository.countBySessionIdAndCorrectTrue(100L)).thenReturn(3L);
        when(sessionRepository.save(session)).thenReturn(session);
        when(itemRepository.findBySessionId(100L)).thenReturn(List.of());

        ReviewSessionResponse response = reviewService.completeReview(10L, 100L);

        assertThat(response.status()).isEqualTo(ReviewSessionStatus.COMPLETED);
        assertThat(response.totalItems()).isEqualTo(5);
        assertThat(response.correctItems()).isEqualTo(3);
        assertThat(response.completedAt()).isNotNull();
    }

    @Test
    void shouldRejectAccessToAnotherUsersSession() {
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session(100L, 20L)));

        assertThatThrownBy(() -> reviewService.getReviewSession(10L, 100L))
                .isInstanceOf(AccessDeniedException.class);
    }

    private void prepareMixedStart(List<ErrorEntry> errors, List<LearnerSkillProfile> profiles) {
        when(sessionRepository.findByUserIdAndStatus(10L, ReviewSessionStatus.IN_PROGRESS)).thenReturn(List.of());
        when(errorEntryRepository.findByUserId(10L)).thenReturn(errors);
        lenient().when(profileRepository.findByUserId(10L)).thenReturn(profiles);
        lenient().when(recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                10L, RecommendationStatus.PENDING
        )).thenReturn(List.of());
        AtomicLong sessionIds = new AtomicLong(100L);
        when(sessionRepository.save(any(ReviewSession.class))).thenAnswer(invocation -> {
            ReviewSession session = invocation.getArgument(0);
            if (session.getId() == null) session.setId(sessionIds.getAndIncrement());
            return session;
        });
        if (!errors.isEmpty() || !profiles.isEmpty()) {
            AtomicLong itemIds = new AtomicLong(200L);
            when(itemRepository.save(any(ReviewItem.class))).thenAnswer(invocation -> {
                ReviewItem item = invocation.getArgument(0);
                item.setId(itemIds.getAndIncrement());
                savedItems.add(item);
                return item;
            });
        }
        when(itemRepository.findBySessionId(100L)).thenAnswer(invocation -> List.copyOf(savedItems));
    }

    private void prepareSubmit(ReviewItem item) {
        ReviewSession session = session(100L, 10L);
        item.setId(200L);
        item.setSession(session);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(itemRepository.findBySessionIdAndId(100L, 200L)).thenReturn(Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);
    }

    private ReviewItem reviewItem(Skill skill, Question question, String correctAnswer) {
        return new ReviewItem(session(100L, 10L), skill, question, null, "Prompt", correctAnswer);
    }

    private ReviewSession session(Long id, Long userId) {
        ReviewSession session = new ReviewSession(userId, ReviewType.MIXED);
        session.setId(id);
        session.setStatus(ReviewSessionStatus.IN_PROGRESS);
        session.setTotalItems(1);
        session.setCorrectItems(0);
        session.setStartedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
        return session;
    }

    private ErrorEntry error(Long id, Skill skill, int repeatedCount, ErrorSeverity severity) {
        ErrorEntry error = new ErrorEntry(
                10L, skill, ErrorSourceType.WRITING, 1L, "학교에 공부해요", "학교에서 공부해요",
                ErrorType.PARTICLE_ERROR, "Dùng 에서 cho nơi diễn ra hành động.", severity
        );
        error.setId(id);
        error.setRepeatedCount(repeatedCount);
        error.setStatus(ErrorStatus.NEED_REVIEW);
        error.setLastOccurredAt(LocalDateTime.now().minusDays(id));
        return error;
    }

    private LearnerSkillProfile profile(Skill skill, double mastery) {
        LearnerSkillProfile profile = new LearnerSkillProfile(10L, skill);
        profile.setMasteryScore(mastery);
        return profile;
    }

    private LearnerSkillProfileResponse profileResponse(double mastery) {
        return new LearnerSkillProfileResponse(
                1L, 10L, 1L, "particle_e_eseo", "Trợ từ 에/에서", mastery, 50.0,
                2, 1, LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now()
        );
    }

    private Question question(Long id, String correctAnswer) {
        Question question = new Question(
                "q" + id, "Chọn câu đúng", QuestionType.MULTIPLE_CHOICE, 2,
                correctAnswer, "Giải thích", true
        );
        question.setId(id);
        return question;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 2, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        return skill;
    }
}

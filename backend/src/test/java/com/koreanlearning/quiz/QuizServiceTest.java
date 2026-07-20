package com.koreanlearning.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.question.Question;
import com.koreanlearning.question.QuestionOption;
import com.koreanlearning.question.QuestionRepository;
import com.koreanlearning.question.QuestionSkill;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.question.QuestionType;
import com.koreanlearning.quiz.dto.CompleteQuizSessionResponse;
import com.koreanlearning.quiz.dto.CreateQuizSessionRequest;
import com.koreanlearning.quiz.dto.NextQuestionResponse;
import com.koreanlearning.quiz.dto.QuizAnswerResultResponse;
import com.koreanlearning.quiz.dto.QuizSessionResponse;
import com.koreanlearning.quiz.dto.SubmitQuizAnswerRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock
    private QuizSessionRepository sessionRepository;

    @Mock
    private QuizSessionItemRepository itemRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuestionSkillRepository questionSkillRepository;

    @Mock
    private LearnerSkillProfileRepository profileRepository;

    @Mock
    private LearnerProfileService learnerProfileService;

    @Mock
    private ErrorNotebookService errorNotebookService;

    @Mock
    private CompetencyAssessmentService competencyAssessmentService;

    private QuizService quizService;

    @BeforeEach
    void setUp() {
        quizService = new QuizService(
                sessionRepository,
                itemRepository,
                questionRepository,
                questionSkillRepository,
                profileRepository,
                learnerProfileService,
                errorNotebookService,
                competencyAssessmentService
        );
    }

    @Test
    void shouldCreateQuizSessionSuccessfully() {
        when(sessionRepository.save(any(QuizSession.class))).thenAnswer(invocation -> savedSession(invocation.getArgument(0), 100L));
        when(itemRepository.findBySessionIdOrderByIdAsc(100L)).thenReturn(List.of());

        QuizSessionResponse response = quizService.createSession(new CreateQuizSessionRequest(10L, null));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.purpose()).isEqualTo(QuizPurpose.ADAPTIVE);
        assertThat(response.status()).isEqualTo(QuizSessionStatus.IN_PROGRESS);
    }

    @Test
    void shouldReturnNextQuestionWithoutCorrectAnswer() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 1, "B");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(itemRepository.findQuestionIdsBySessionId(100L)).thenReturn(List.of());
        when(questionRepository.findAll()).thenReturn(List.of(question));
        when(profileRepository.findByUserId(10L)).thenReturn(List.of());
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> savedItem(invocation.getArgument(0), 501L));

        NextQuestionResponse response = quizService.getNextQuestion(100L);

        assertThat(response.questionId()).isEqualTo(1L);
        assertThat(response.options()).hasSize(2);
        assertThat(response.options().get(0).label()).isEqualTo("A");
    }

    @Test
    void shouldNotSelectDuplicateQuestionInSameSession() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question usedQuestion = question(1L, "q1", 1, "A");
        Question nextQuestion = question(2L, "q2", 2, "B");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(itemRepository.findQuestionIdsBySessionId(100L)).thenReturn(List.of(1L));
        when(questionRepository.findAll()).thenReturn(List.of(usedQuestion, nextQuestion));
        when(profileRepository.findByUserId(10L)).thenReturn(List.of());
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> savedItem(invocation.getArgument(0), 502L));

        NextQuestionResponse response = quizService.getNextQuestion(100L);

        assertThat(response.questionId()).isEqualTo(2L);
    }

    @Test
    void shouldMarkCorrectAnswerAsTrue() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, null);
        Skill skill = skill(4L, "particle_e_eseo");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(questionSkillRepository.findAllByQuestionIdOrderByIdAsc(1L)).thenReturn(List.of(questionSkill(question, skill)));
        when(learnerProfileService.updateMastery(any(MasteryUpdateRequest.class))).thenReturn(profileResponse(skill));

        QuizAnswerResultResponse response = quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "B", 10, false));

        assertThat(response.correct()).isTrue();
        assertThat(response.correctAnswer()).isEqualTo("B");
    }

    @Test
    void shouldMarkWrongAnswerAsFalse() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, null);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(questionSkillRepository.findAllByQuestionIdOrderByIdAsc(1L)).thenReturn(List.of());

        QuizAnswerResultResponse response = quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "A", 10, false));

        assertThat(response.correct()).isFalse();
    }

    @Test
    void shouldCallLearnerProfileUpdateWhenSubmittingAnswer() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, null);
        Skill skill = skill(4L, "particle_e_eseo");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(questionSkillRepository.findAllByQuestionIdOrderByIdAsc(1L)).thenReturn(List.of(questionSkill(question, skill)));
        when(learnerProfileService.updateMastery(any(MasteryUpdateRequest.class))).thenReturn(profileResponse(skill));

        quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "B", 12, true));

        verify(learnerProfileService).updateMastery(any(MasteryUpdateRequest.class));
    }

    @Test
    void shouldRecordErrorNotebookWhenAnswerIsWrong() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, null);
        Skill skill = skill(4L, "particle_e_eseo");
        Skill readingSkill = skill(5L, "competency_reading", SkillType.READING);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(questionSkillRepository.findAllByQuestionIdOrderByIdAsc(1L)).thenReturn(List.of(
                questionSkill(question, skill), questionSkill(question, readingSkill)
        ));
        when(learnerProfileService.updateMastery(any(MasteryUpdateRequest.class))).thenAnswer(invocation -> {
            MasteryUpdateRequest request = invocation.getArgument(0);
            return profileResponse(request.skillId().equals(skill.getId()) ? skill : readingSkill);
        });

        quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "A", 12, false));

        ArgumentCaptor<CreateErrorEntryRequest> captor = ArgumentCaptor.forClass(CreateErrorEntryRequest.class);
        verify(errorNotebookService, times(1)).recordError(captor.capture());
        assertThat(captor.getValue().skillTags()).contains("GRAMMAR", "READING");
        assertThat(captor.getValue().errorType())
                .isEqualTo(com.koreanlearning.errornotebook.ErrorType.PARTICLE_ERROR);
    }

    @Test
    void shouldNotRecordErrorNotebookWhenAnswerIsCorrect() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, null);
        Skill skill = skill(4L, "particle_e_eseo");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(QuizSessionItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(questionSkillRepository.findAllByQuestionIdOrderByIdAsc(1L)).thenReturn(List.of(questionSkill(question, skill)));
        when(learnerProfileService.updateMastery(any(MasteryUpdateRequest.class))).thenReturn(profileResponse(skill));

        quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "B", 12, false));

        verify(errorNotebookService, never()).recordError(any(CreateErrorEntryRequest.class));
    }

    @Test
    void shouldRejectSubmitWhenSessionCompleted() {
        QuizSession session = session(100L, QuizSessionStatus.COMPLETED);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "B", 10, false)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    @Test
    void shouldRejectSubmittingSameQuestionTwice() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem item = item(501L, session, question, "B");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(itemRepository.findBySessionIdAndQuestionId(100L, 1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> quizService.submitAnswer(100L, new SubmitQuizAnswerRequest(1L, "B", 10, false)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("da duoc tra loi");
    }

    @Test
    void shouldCompleteSessionSuccessfully() {
        QuizSession session = session(100L, QuizSessionStatus.IN_PROGRESS);
        Question question = question(1L, "q1", 2, "B");
        QuizSessionItem answeredItem = item(501L, session, question, "B");
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(QuizSession.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(itemRepository.findBySessionIdOrderByIdAsc(100L)).thenReturn(List.of(answeredItem));

        CompleteQuizSessionResponse response = quizService.completeSession(100L);

        assertThat(response.status()).isEqualTo(QuizSessionStatus.COMPLETED);
        assertThat(response.totalItems()).isEqualTo(1);
        assertThat(response.answeredItems()).isEqualTo(1);
    }

    private QuizSession session(Long id, QuizSessionStatus status) {
        QuizSession session = new QuizSession(10L, QuizPurpose.ADAPTIVE);
        session.setId(id);
        session.setStatus(status);
        session.setStartedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        session.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        session.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return session;
    }

    private QuizSession savedSession(QuizSession session, Long id) {
        session.setId(id);
        if (session.getPurpose() == null) {
            session.setPurpose(QuizPurpose.ADAPTIVE);
        }
        if (session.getStatus() == null) {
            session.setStatus(QuizSessionStatus.IN_PROGRESS);
        }
        session.setStartedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        session.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        session.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return session;
    }

    private QuizSessionItem item(Long id, QuizSession session, Question question, String selectedAnswer) {
        QuizSessionItem item = new QuizSessionItem(session, question);
        item.setId(id);
        item.setSelectedAnswer(selectedAnswer);
        item.setHintUsed(false);
        item.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return item;
    }

    private QuizSessionItem savedItem(QuizSessionItem item, Long id) {
        item.setId(id);
        item.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return item;
    }

    private Question question(Long id, String code, Integer difficultyLevel, String correctAnswer) {
        Question question = new Question(code, "Question " + code, QuestionType.MULTIPLE_CHOICE, difficultyLevel, correctAnswer, "Explanation", true);
        question.setId(id);
        question.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        question.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        QuestionOption optionA = new QuestionOption("A", "A", "A".equals(correctAnswer), 1);
        QuestionOption optionB = new QuestionOption("B", "B", "B".equals(correctAnswer), 2);
        optionA.setId(id * 10 + 1);
        optionB.setId(id * 10 + 2);
        question.addOption(optionA);
        question.addOption(optionB);
        return question;
    }

    private QuestionSkill questionSkill(Question question, Skill skill) {
        QuestionSkill questionSkill = new QuestionSkill(question, skill, 1.0, true);
        questionSkill.setId(300L);
        questionSkill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return questionSkill;
    }

    private Skill skill(Long id, String code) {
        return skill(id, code, SkillType.GRAMMAR);
    }

    private Skill skill(Long id, String code, SkillType type) {
        Skill skill = new Skill(code, code, null, null, type, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }

    private LearnerSkillProfileResponse profileResponse(Skill skill) {
        return new LearnerSkillProfileResponse(
                900L,
                10L,
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                60.0,
                8.0,
                1,
                1,
                LocalDateTime.parse("2026-07-16T00:00:00"),
                LocalDateTime.parse("2026-07-16T00:00:00"),
                LocalDateTime.parse("2026-07-16T00:00:00")
        );
    }
}

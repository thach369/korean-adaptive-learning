package com.koreanlearning.quiz;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.LearnerSkillProfile;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.learnerprofile.SkillTagTaxonomy;
import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.question.Question;
import com.koreanlearning.question.QuestionOption;
import com.koreanlearning.question.QuestionRepository;
import com.koreanlearning.question.QuestionSkill;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.quiz.dto.CompleteQuizSessionResponse;
import com.koreanlearning.quiz.dto.CreateQuizSessionRequest;
import com.koreanlearning.quiz.dto.NextQuestionResponse;
import com.koreanlearning.quiz.dto.QuizAnswerResultResponse;
import com.koreanlearning.quiz.dto.QuizQuestionOptionResponse;
import com.koreanlearning.quiz.dto.QuizSessionResponse;
import com.koreanlearning.quiz.dto.SubmitQuizAnswerRequest;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class QuizService {

    private final QuizSessionRepository sessionRepository;
    private final QuizSessionItemRepository itemRepository;
    private final QuestionRepository questionRepository;
    private final QuestionSkillRepository questionSkillRepository;
    private final LearnerSkillProfileRepository profileRepository;
    private final LearnerProfileService learnerProfileService;
    private final ErrorNotebookService errorNotebookService;
    private final CompetencyAssessmentService competencyAssessmentService;

    public QuizService(
            QuizSessionRepository sessionRepository,
            QuizSessionItemRepository itemRepository,
            QuestionRepository questionRepository,
            QuestionSkillRepository questionSkillRepository,
            LearnerSkillProfileRepository profileRepository,
            LearnerProfileService learnerProfileService,
            ErrorNotebookService errorNotebookService,
            CompetencyAssessmentService competencyAssessmentService
    ) {
        this.sessionRepository = sessionRepository;
        this.itemRepository = itemRepository;
        this.questionRepository = questionRepository;
        this.questionSkillRepository = questionSkillRepository;
        this.profileRepository = profileRepository;
        this.learnerProfileService = learnerProfileService;
        this.errorNotebookService = errorNotebookService;
        this.competencyAssessmentService = competencyAssessmentService;
    }

    @Transactional
    public QuizSessionResponse createSession(CreateQuizSessionRequest request) {
        QuizPurpose purpose = request.purpose() == null ? QuizPurpose.ADAPTIVE : request.purpose();
        QuizSession session = new QuizSession(request.userId(), purpose);
        return toSessionResponse(sessionRepository.save(session));
    }

    public QuizSessionResponse getSession(Long sessionId) {
        return toSessionResponse(findSession(sessionId));
    }

    public List<QuizSessionResponse> getSessionsByUser(Long userId) {
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toSessionResponse)
                .toList();
    }

    @Transactional
    public NextQuestionResponse getNextQuestion(Long sessionId) {
        QuizSession session = findSession(sessionId);
        ensureInProgress(session);

        Set<Long> selectedQuestionIds = new HashSet<>(itemRepository.findQuestionIdsBySessionId(sessionId));
        List<Question> availableQuestions = questionRepository.findAll().stream()
                .filter(question -> Boolean.TRUE.equals(question.getActive()))
                .filter(question -> !selectedQuestionIds.contains(question.getId()))
                .toList();

        if (availableQuestions.isEmpty()) {
            throw new BadRequestException("Khong con question phu hop cho session nay.");
        }

        Question selectedQuestion = selectAdaptiveQuestion(session.getUserId(), availableQuestions);
        QuizSessionItem item = new QuizSessionItem(session, selectedQuestion);
        itemRepository.save(item);
        return toNextQuestionResponse(session.getId(), selectedQuestion);
    }

    @Transactional
    public QuizAnswerResultResponse submitAnswer(Long sessionId, SubmitQuizAnswerRequest request) {
        QuizSession session = findSession(sessionId);
        ensureInProgress(session);
        Question question = questionRepository.findById(request.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay question voi id: " + request.questionId()));
        QuizSessionItem item = itemRepository.findBySessionIdAndQuestionId(sessionId, request.questionId())
                .orElseThrow(() -> new BadRequestException("Question chua duoc chon trong session nay."));

        if (item.getSelectedAnswer() != null) {
            throw new BadRequestException("Question nay da duoc tra loi trong session.");
        }

        boolean correct = isCorrectAnswer(question, request.selectedAnswer());
        item.setSelectedAnswer(request.selectedAnswer().trim());
        item.setCorrect(correct);
        item.setResponseTimeSeconds(request.responseTimeSeconds());
        item.setHintUsed(Boolean.TRUE.equals(request.hintUsed()));
        item.setAnsweredAt(LocalDateTime.now());
        QuizSessionItem savedItem = itemRepository.save(item);

        List<QuestionSkill> questionSkills = questionSkillRepository.findAllByQuestionIdOrderByIdAsc(question.getId());
        List<LearnerSkillProfileResponse> updatedProfiles = questionSkills.stream()
                .map(questionSkill -> learnerProfileService.updateMastery(new MasteryUpdateRequest(
                        session.getUserId(),
                        questionSkill.getSkill().getId(),
                        EvidenceSourceType.QUIZ,
                        savedItem.getId(),
                        correct,
                        question.getDifficultyLevel(),
                        request.responseTimeSeconds(),
                        Boolean.TRUE.equals(request.hintUsed()),
                        false
                )))
                .toList();
        questionSkills.stream()
                .flatMap(questionSkill -> CompetencySkill.fromTag(questionSkill.getSkill().getType().name()).stream()
                        .map(competency -> java.util.Map.entry(
                                competency,
                                questionSkill.getWeight() == null ? 1.0 : questionSkill.getWeight()
                        )))
                .collect(java.util.stream.Collectors.toMap(
                        java.util.Map.Entry::getKey,
                        java.util.Map.Entry::getValue,
                        Double::sum
                ))
                .forEach((competency, weight) -> competencyAssessmentService.recordEvidence(
                        session.getUserId(), competency, EvidenceSourceType.QUIZ, savedItem.getId(), correct,
                        question.getDifficultyLevel(), Math.min(1.0, weight)
                ));

        if (!correct) {
            QuestionSkill representative = questionSkills.stream()
                    .filter(questionSkill -> questionSkill.getSkill().getType().name().equals("GRAMMAR"))
                    .findFirst()
                    .orElse(questionSkills.isEmpty() ? null : questionSkills.get(0));
            List<CompetencySkill> tags = SkillTagTaxonomy.normalize(questionSkills.stream()
                    .flatMap(questionSkill -> java.util.stream.Stream.of(
                            questionSkill.getSkill().getType().name(), questionSkill.getSkill().getCode()))
                    .toArray(String[]::new));
            errorNotebookService.recordError(new CreateErrorEntryRequest(
                    session.getUserId(),
                    representative == null ? null : representative.getSkill().getId(),
                    ErrorSourceType.QUIZ,
                    savedItem.getId(),
                    question.getContent(),
                    question.getCorrectAnswer(),
                    resolveErrorType(questionSkills),
                    question.getExplanation(),
                    ErrorSeverity.MEDIUM,
                    null,
                    null,
                    SkillTagTaxonomy.toJson(tags),
                    SkillTagTaxonomy.topicsToJson(question.getCode())
            ));
        }

        return new QuizAnswerResultResponse(
                session.getId(),
                question.getId(),
                correct,
                question.getCorrectAnswer(),
                question.getExplanation(),
                updatedProfiles,
                correct ? "Correct answer." : "Incorrect answer."
        );
    }

    private ErrorType resolveErrorType(List<QuestionSkill> questionSkills) {
        String searchable = questionSkills.stream()
                .flatMap(item -> java.util.stream.Stream.of(
                        item.getSkill().getCode(), item.getSkill().getType().name()))
                .collect(java.util.stream.Collectors.joining(" "))
                .toLowerCase(Locale.ROOT);
        if (searchable.contains("particle")) return ErrorType.PARTICLE_ERROR;
        if (searchable.contains("grammar")) return ErrorType.GRAMMAR_ERROR;
        if (searchable.contains("vocabulary")) return ErrorType.VOCABULARY_ERROR;
        if (searchable.contains("listening")) return ErrorType.LISTENING_ERROR;
        if (searchable.contains("reading")) return ErrorType.READING_ERROR;
        return ErrorType.UNKNOWN;
    }

    @Transactional
    public CompleteQuizSessionResponse completeSession(Long sessionId) {
        QuizSession session = findSession(sessionId);
        if (session.getStatus() == QuizSessionStatus.COMPLETED) {
            throw new BadRequestException("Quiz session da completed.");
        }
        session.setStatus(QuizSessionStatus.COMPLETED);
        session.setCompletedAt(LocalDateTime.now());
        QuizSession savedSession = sessionRepository.save(session);
        List<QuizSessionItem> items = itemRepository.findBySessionIdOrderByIdAsc(sessionId);
        return new CompleteQuizSessionResponse(
                savedSession.getId(),
                savedSession.getStatus(),
                savedSession.getCompletedAt(),
                items.size(),
                countAnswered(items)
        );
    }

    private Question selectAdaptiveQuestion(Long userId, List<Question> availableQuestions) {
        List<LearnerSkillProfile> profiles = profileRepository.findByUserId(userId);
        if (profiles.isEmpty()) {
            return availableQuestions.stream()
                    .min(Comparator.comparing(Question::getDifficultyLevel).thenComparing(Question::getId))
                    .orElseThrow();
        }

        LearnerSkillProfile weakestProfile = profiles.stream()
                .min(Comparator.comparing(LearnerSkillProfile::getMasteryScore))
                .orElseThrow();
        Long weakestSkillId = weakestProfile.getSkill().getId();
        double mastery = weakestProfile.getMasteryScore() == null ? 50.0 : weakestProfile.getMasteryScore();
        int targetDifficulty = targetDifficulty(mastery);
        Set<Long> availableQuestionIds = availableQuestions.stream()
                .map(Question::getId)
                .collect(java.util.stream.Collectors.toSet());

        return questionSkillRepository.findAll().stream()
                .filter(questionSkill -> Boolean.TRUE.equals(questionSkill.getPrimarySkill()))
                .filter(questionSkill -> questionSkill.getSkill().getId().equals(weakestSkillId))
                .map(QuestionSkill::getQuestion)
                .filter(question -> availableQuestionIds.contains(question.getId()))
                .filter(question -> isDifficultyAllowed(question.getDifficultyLevel(), mastery))
                .min(Comparator
                        .comparing((Question question) -> Math.abs(question.getDifficultyLevel() - targetDifficulty))
                        .thenComparing(Question::getId))
                .orElseGet(() -> availableQuestions.stream()
                        .min(Comparator.comparing(Question::getDifficultyLevel).thenComparing(Question::getId))
                        .orElseThrow());
    }

    private boolean isCorrectAnswer(Question question, String selectedAnswer) {
        String normalizedSelected = normalizeAnswer(selectedAnswer);
        if (normalizedSelected.equals(normalizeAnswer(question.getCorrectAnswer()))) {
            return true;
        }
        return question.getOptions().stream()
                .filter(option -> Boolean.TRUE.equals(option.getCorrect()))
                .anyMatch(option -> normalizedSelected.equals(normalizeAnswer(option.getLabel()))
                        || normalizedSelected.equals(normalizeAnswer(option.getContent())));
    }

    private QuizSession findSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay quiz session voi id: " + sessionId));
    }

    private void ensureInProgress(QuizSession session) {
        if (session.getStatus() != QuizSessionStatus.IN_PROGRESS) {
            throw new BadRequestException("Quiz session khong con o trang thai IN_PROGRESS.");
        }
    }

    private int targetDifficulty(double mastery) {
        if (mastery < 40.0) {
            return 1;
        }
        if (mastery <= 70.0) {
            return 2;
        }
        return 4;
    }

    private boolean isDifficultyAllowed(Integer difficultyLevel, double mastery) {
        if (mastery < 40.0) {
            return difficultyLevel >= 1 && difficultyLevel <= 2;
        }
        if (mastery <= 70.0) {
            return difficultyLevel >= 2 && difficultyLevel <= 3;
        }
        return difficultyLevel >= 3 && difficultyLevel <= 5;
    }

    private QuizSessionResponse toSessionResponse(QuizSession session) {
        List<QuizSessionItem> items = session.getId() == null
                ? List.of()
                : itemRepository.findBySessionIdOrderByIdAsc(session.getId());
        return new QuizSessionResponse(
                session.getId(),
                session.getUserId(),
                session.getPurpose(),
                session.getStatus(),
                session.getStartedAt(),
                session.getCompletedAt(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                items.size(),
                countAnswered(items)
        );
    }

    private NextQuestionResponse toNextQuestionResponse(Long sessionId, Question question) {
        List<QuizQuestionOptionResponse> options = question.getOptions().stream()
                .sorted(Comparator.comparing(QuestionOption::getOrderIndex, Comparator.nullsLast(Integer::compareTo)))
                .map(option -> new QuizQuestionOptionResponse(
                        option.getId(),
                        option.getLabel(),
                        option.getContent(),
                        option.getOrderIndex()
                ))
                .toList();
        return new NextQuestionResponse(
                sessionId,
                question.getId(),
                question.getContent(),
                question.getType(),
                question.getDifficultyLevel(),
                options
        );
    }

    private int countAnswered(List<QuizSessionItem> items) {
        return (int) items.stream()
                .filter(item -> item.getSelectedAnswer() != null)
                .count();
    }

    private String normalizeAnswer(String value) {
        if (value == null) {
            return "";
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFC);
        return normalized.toLowerCase(Locale.ROOT);
    }
}

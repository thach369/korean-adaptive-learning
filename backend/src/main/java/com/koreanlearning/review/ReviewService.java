package com.koreanlearning.review;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.UpdateErrorStatusRequest;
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
import com.koreanlearning.question.QuestionOption;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.recommendation.Recommendation;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.recommendation.RecommendationType;
import com.koreanlearning.review.dto.ReviewItemResponse;
import com.koreanlearning.review.dto.ReviewOptionResponse;
import com.koreanlearning.review.dto.ReviewSessionResponse;
import com.koreanlearning.review.dto.StartReviewRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private static final int DEFAULT_LIMIT = 5;

    private final ReviewSessionRepository sessionRepository;
    private final ReviewItemRepository itemRepository;
    private final ErrorEntryRepository errorEntryRepository;
    private final LearnerSkillProfileRepository profileRepository;
    private final RecommendationRepository recommendationRepository;
    private final QuestionSkillRepository questionSkillRepository;
    private final LearnerProfileService learnerProfileService;
    private final ErrorNotebookService errorNotebookService;
    private final CompetencyAssessmentService competencyAssessmentService;
    private final SkillRepository skillRepository;
    private final LessonSkillRepository lessonSkillRepository;

    public ReviewService(
            ReviewSessionRepository sessionRepository,
            ReviewItemRepository itemRepository,
            ErrorEntryRepository errorEntryRepository,
            LearnerSkillProfileRepository profileRepository,
            RecommendationRepository recommendationRepository,
            QuestionSkillRepository questionSkillRepository,
            LearnerProfileService learnerProfileService,
            ErrorNotebookService errorNotebookService,
            CompetencyAssessmentService competencyAssessmentService,
            SkillRepository skillRepository,
            LessonSkillRepository lessonSkillRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.itemRepository = itemRepository;
        this.errorEntryRepository = errorEntryRepository;
        this.profileRepository = profileRepository;
        this.recommendationRepository = recommendationRepository;
        this.questionSkillRepository = questionSkillRepository;
        this.learnerProfileService = learnerProfileService;
        this.errorNotebookService = errorNotebookService;
        this.competencyAssessmentService = competencyAssessmentService;
        this.skillRepository = skillRepository;
        this.lessonSkillRepository = lessonSkillRepository;
    }

    @Transactional
    public ReviewSessionResponse startReview(Long userId, StartReviewRequest request) {
        Optional<ReviewSession> current = findCurrentSession(userId);
        if (current.isPresent()) {
            boolean focusedRequest = hasExplicitSource(request);
            if (!focusedRequest) return toSessionResponse(current.get());
            ReviewSession previous = current.get();
            previous.setStatus(ReviewSessionStatus.CANCELLED);
            previous.setCompletedAt(LocalDateTime.now());
            sessionRepository.save(previous);
        }

        ReviewType reviewType = request.reviewType() == null ? ReviewType.MIXED : request.reviewType();
        int limit = request.limit() == null ? DEFAULT_LIMIT : request.limit();
        validateLimit(limit);

        ReviewSession session = sessionRepository.save(new ReviewSession(userId, reviewType));
        List<ReviewCandidate> candidates = buildCandidates(userId, reviewType, limit, request, session);
        if (candidates.isEmpty() && hasExplicitSource(request)) {
            throw new BadRequestException("Hiện chưa có câu hỏi phù hợp cho nội dung luyện tập này.");
        }
        candidates.forEach(candidate -> itemRepository.save(new ReviewItem(
                session,
                candidate.skill(),
                candidate.question(),
                candidate.errorEntry() == null ? null : candidate.errorEntry().getId(),
                candidate.question() == null ? candidate.errorEntry().getOriginalText() : candidate.question().getContent(),
                candidate.question() == null ? candidate.errorEntry().getCorrectedText() : candidate.question().getCorrectAnswer()
        )));

        session.setTotalItems(candidates.size());
        session.setCorrectItems(0);
        ReviewSession savedSession = sessionRepository.save(session);
        return toSessionResponse(savedSession);
    }

    public ReviewSessionResponse getReviewSession(Long userId, Long sessionId) {
        return toSessionResponse(findOwnedSession(userId, sessionId));
    }

    public ReviewSessionResponse getCurrentReview(Long userId) {
        return findCurrentSession(userId)
                .map(this::toSessionResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Không có phiên Smart Review đang thực hiện."));
    }

    @Transactional
    public SubmitReviewAnswerResponse submitAnswer(
            Long userId,
            Long sessionId,
            Long itemId,
            SubmitReviewAnswerRequest request
    ) {
        ReviewSession session = findOwnedSession(userId, sessionId);
        ensureInProgress(session);
        ReviewItem item = itemRepository.findBySessionIdAndId(sessionId, itemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy review item " + itemId + " trong session " + sessionId
                ));
        if (item.getAnsweredAt() != null || item.getUserAnswer() != null) {
            throw new BadRequestException("Review item này đã được trả lời.");
        }

        boolean correct = normalize(request.answer()).equals(normalize(item.getCorrectAnswer()));
        item.setUserAnswer(request.answer().trim());
        item.setCorrect(correct);
        item.setAnsweredAt(LocalDateTime.now());
        ReviewItem savedItem = itemRepository.save(item);

        Double updatedMasteryScore = updateMastery(userId, savedItem, correct, request.responseTimeSeconds());
        updateErrorStatusAfterAnswer(savedItem, correct);

        if (correct) {
            session.setCorrectItems(valueOrZero(session.getCorrectItems()) + 1);
            sessionRepository.save(session);
        }

        return new SubmitReviewAnswerResponse(
                savedItem.getId(),
                correct,
                savedItem.getCorrectAnswer(),
                explanation(savedItem),
                updatedMasteryScore
        );
    }

    @Transactional
    public ReviewSessionResponse skipItem(Long userId, Long sessionId, Long itemId) {
        ReviewSession session = findOwnedSession(userId, sessionId);
        ensureInProgress(session);
        ReviewItem item = itemRepository.findBySessionIdAndId(sessionId, itemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy câu ôn tập " + itemId + " trong phiên " + sessionId + "."
                ));
        if (item.getAnsweredAt() == null && item.getUserAnswer() == null) {
            item.setUserAnswer("[SKIPPED]");
            item.setCorrect(false);
            item.setAnsweredAt(LocalDateTime.now());
            itemRepository.save(item);
        }
        return toSessionResponse(session);
    }

    @Transactional
    public ReviewSessionResponse completeReview(Long userId, Long sessionId) {
        ReviewSession session = findOwnedSession(userId, sessionId);
        ensureInProgress(session);
        long totalItems = itemRepository.countBySessionId(sessionId);
        long answeredItems = itemRepository.countBySessionIdAndAnsweredAtIsNotNull(sessionId);
        if (totalItems > 0 && answeredItems < totalItems) {
            throw new BadRequestException("Bạn cần trả lời đầy đủ các câu trước khi hoàn thành phiên ôn.");
        }
        session.setStatus(ReviewSessionStatus.COMPLETED);
        session.setCompletedAt(LocalDateTime.now());
        session.setTotalItems(Math.toIntExact(itemRepository.countBySessionId(sessionId)));
        session.setCorrectItems(Math.toIntExact(itemRepository.countBySessionIdAndCorrectTrue(sessionId)));
        completeLinkedRecommendation(session);
        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional
    public ReviewSessionResponse cancelReview(Long userId, Long sessionId) {
        ReviewSession session = findOwnedSession(userId, sessionId);
        ensureInProgress(session);
        session.setStatus(ReviewSessionStatus.CANCELLED);
        session.setCompletedAt(LocalDateTime.now());
        return toSessionResponse(sessionRepository.save(session));
    }

    private List<ReviewCandidate> buildCandidates(
            Long userId,
            ReviewType reviewType,
            int limit,
            StartReviewRequest request,
            ReviewSession session
    ) {
        List<ReviewCandidate> result = new ArrayList<>();
        Set<String> selectedKeys = new HashSet<>();
        if (request.errorEntryId() != null) {
            ErrorEntry error = findOwnedError(userId, request.errorEntryId());
            addErrorCandidate(result, selectedKeys, error, limit);
            addSkillCandidates(result, selectedKeys, normalizedErrorSkill(error), limit);
            return result;
        }
        if (request.recommendationId() != null) {
            Recommendation recommendation = findOwnedRecommendation(userId, request.recommendationId());
            addRecommendationCandidate(result, selectedKeys, recommendation, limit);
            if (result.isEmpty()) {
                throw new BadRequestException("Đề xuất này chưa có câu hỏi Smart Review phù hợp.");
            }
            recommendation.setStatus(RecommendationStatus.ACCEPTED);
            recommendationRepository.save(recommendation);
            session.setRecommendationId(recommendation.getId());
            sessionRepository.save(session);
            return result;
        }
        if (request.skillCode() != null && !request.skillCode().isBlank()) {
            addSkillCandidates(result, selectedKeys, resolveSkill(request.skillCode()), limit);
            return result;
        }
        if (request.lessonId() != null) {
            lessonSkillRepository.findAllByLessonIdOrderByIdAsc(request.lessonId()).stream()
                    .map(lessonSkill -> lessonSkill.getSkill())
                    .forEach(skill -> addSkillCandidates(result, selectedKeys, skill, limit));
            return result;
        }
        if (request.topic() != null && !request.topic().isBlank()) {
            addSkillCandidates(result, selectedKeys, resolveSkill(request.topic()), limit);
            return result;
        }
        List<ErrorEntry> errors = errorEntryRepository.findByUserId(userId).stream()
                .filter(error -> error.getStatus() == ErrorStatus.NEED_REVIEW
                        || error.getStatus() == ErrorStatus.PRACTICING)
                .sorted(errorPriorityComparator())
                .toList();

        if (reviewType != ReviewType.WEAK_SKILL) {
            errors.stream()
                    .filter(error -> error.getSeverity() == ErrorSeverity.HIGH
                            || valueOrZero(error.getRepeatedCount()) >= 3)
                    .forEach(error -> addErrorCandidate(result, selectedKeys, error, limit));
        }

        if (reviewType != ReviewType.ERROR_REVIEW) {
            profileRepository.findByUserId(userId).stream()
                    .sorted(Comparator.comparingDouble(profile -> mastery(profile.getMasteryScore())))
                    .filter(profile -> mastery(profile.getMasteryScore()) < 60.0)
                    .forEach(profile -> addSkillCandidates(result, selectedKeys, profile.getSkill(), limit));
        }

        if (reviewType == ReviewType.MIXED || reviewType == ReviewType.DAILY_REVIEW) {
            recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                    userId,
                    RecommendationStatus.PENDING
            ).stream()
                    .filter(recommendation -> recommendation.getType() == RecommendationType.PRACTICE_ERROR
                            || recommendation.getType() == RecommendationType.REVIEW_SKILL)
                    .forEach(recommendation -> addRecommendationCandidate(result, selectedKeys, recommendation, limit));
        }

        if (reviewType != ReviewType.WEAK_SKILL) {
            errors.forEach(error -> addErrorCandidate(result, selectedKeys, error, limit));
        }
        return result.stream().limit(limit).toList();
    }

    private void addErrorCandidate(
            List<ReviewCandidate> result,
            Set<String> selectedKeys,
            ErrorEntry error,
            int limit
    ) {
        if (result.size() >= limit) return;
        Skill skill = normalizedErrorSkill(error);
        Question question = findActiveQuestion(skill).orElse(null);
        String key = question == null ? "E:" + error.getId() : "Q:" + question.getId();
        if (question == null && (error.getCorrectedText() == null || error.getCorrectedText().isBlank())) return;
        if (selectedKeys.add(key)) result.add(new ReviewCandidate(skill, question, error));
    }

    private Skill normalizedErrorSkill(ErrorEntry error) {
        if (error.getErrorType() == ErrorType.PARTICLE_ERROR) {
            return skillRepository.findByCode("particle_e_eseo")
                    .or(() -> skillRepository.findByCode("competency_grammar"))
                    .orElse(error.getSkill());
        }
        if (error.getErrorType() == ErrorType.GRAMMAR_ERROR) {
            return skillRepository.findByCode("competency_grammar").orElse(error.getSkill());
        }
        return error.getSkill();
    }

    private void addSkillCandidates(
            List<ReviewCandidate> result,
            Set<String> selectedKeys,
            Skill skill,
            int limit
    ) {
        if (result.size() >= limit || skill == null || skill.getId() == null) return;
        List<Question> questions = questionSkillRepository.findAllBySkillIdOrderByIdAsc(skill.getId()).stream()
                .map(questionSkill -> questionSkill.getQuestion())
                .filter(question -> Boolean.TRUE.equals(question.getActive()))
                .toList();
        if (questions.isEmpty() && skill.getCode() != null && skill.getCode().startsWith("competency_")) {
            questions = questionSkillRepository.findAll().stream()
                    .filter(relation -> relation.getSkill() != null
                            && relation.getSkill().getType() == skill.getType())
                    .map(relation -> relation.getQuestion())
                    .filter(question -> Boolean.TRUE.equals(question.getActive()))
                    .toList();
        }
        questions.forEach(question -> {
            if (result.size() < limit && selectedKeys.add("Q:" + question.getId())) {
                result.add(new ReviewCandidate(skill, question, null));
            }
        });
    }

    private void addRecommendationCandidate(
            List<ReviewCandidate> result,
            Set<String> selectedKeys,
            Recommendation recommendation,
            int limit
    ) {
        if (result.size() >= limit) return;
        if (recommendation.getType() == RecommendationType.PRACTICE_ERROR
                && recommendation.getTargetId() != null) {
            errorEntryRepository.findById(recommendation.getTargetId())
                    .ifPresent(error -> addErrorCandidate(result, selectedKeys, error, limit));
            return;
        }
        addSkillCandidates(result, selectedKeys, recommendation.getSkill(), limit);
    }

    private Optional<Question> findActiveQuestion(Skill skill) {
        if (skill == null || skill.getId() == null) return Optional.empty();
        Optional<Question> directQuestion = questionSkillRepository.findAllBySkillIdOrderByIdAsc(skill.getId()).stream()
                .map(questionSkill -> questionSkill.getQuestion())
                .filter(question -> Boolean.TRUE.equals(question.getActive()))
                .findFirst();
        if (directQuestion.isPresent() || skill.getCode() == null || !skill.getCode().startsWith("competency_")) {
            return directQuestion;
        }
        return questionSkillRepository.findAll().stream()
                .filter(relation -> relation.getSkill() != null && relation.getSkill().getType() == skill.getType())
                .map(relation -> relation.getQuestion())
                .filter(question -> Boolean.TRUE.equals(question.getActive()))
                .findFirst();
    }

    private Optional<ReviewSession> findCurrentSession(Long userId) {
        return sessionRepository.findByUserIdAndStatus(userId, ReviewSessionStatus.IN_PROGRESS).stream()
                .max(Comparator.comparing(
                        ReviewSession::getStartedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                ));
    }

    private ReviewSession findOwnedSession(Long userId, Long sessionId) {
        ReviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy review session với id: " + sessionId));
        if (!session.getUserId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền truy cập review session của user khác.");
        }
        return session;
    }

    private void ensureInProgress(ReviewSession session) {
        if (session.getStatus() != ReviewSessionStatus.IN_PROGRESS) {
            throw new BadRequestException("Review session không còn ở trạng thái IN_PROGRESS.");
        }
    }

    private Double updateMastery(Long userId, ReviewItem item, boolean correct, Integer responseTimeSeconds) {
        if (item.getSkill() == null) return null;
        int difficulty = item.getQuestion() == null || item.getQuestion().getDifficultyLevel() == null
                ? 2 : item.getQuestion().getDifficultyLevel();
        LearnerSkillProfileResponse profile = learnerProfileService.updateMastery(new MasteryUpdateRequest(
                userId,
                item.getSkill().getId(),
                EvidenceSourceType.REVIEW,
                item.getId(),
                correct,
                difficulty,
                responseTimeSeconds,
                false,
                false
        ));
        if (item.getSkill().getCode() == null || !item.getSkill().getCode().startsWith("competency_")) {
            CompetencySkill.fromTag(item.getSkill().getType().name()).ifPresent(competency ->
                    competencyAssessmentService.recordEvidence(
                            userId, competency, EvidenceSourceType.REVIEW, item.getId(), correct,
                            difficulty, 1.0
                    ));
        }
        return profile.masteryScore();
    }

    private void updateErrorStatusAfterAnswer(ReviewItem item, boolean correct) {
        if (item.getErrorEntryId() == null) return;
        errorNotebookService.recordReviewOutcome(item.getErrorEntryId(), correct);
    }

    private ErrorEntry findOwnedError(Long userId, Long errorEntryId) {
        ErrorEntry error = errorEntryRepository.findById(errorEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lỗi " + errorEntryId + "."));
        if (!error.getUserId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền luyện lỗi của người dùng khác.");
        }
        return error;
    }

    private Recommendation findOwnedRecommendation(Long userId, Long recommendationId) {
        Recommendation recommendation = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề xuất " + recommendationId + "."));
        if (!recommendation.getUserId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền sử dụng đề xuất của người dùng khác.");
        }
        return recommendation;
    }

    private void completeLinkedRecommendation(ReviewSession session) {
        if (session.getRecommendationId() == null) return;
        recommendationRepository.findById(session.getRecommendationId()).ifPresent(recommendation -> {
            recommendation.setStatus(RecommendationStatus.COMPLETED);
            recommendationRepository.save(recommendation);
        });
    }

    private ReviewSessionResponse toSessionResponse(ReviewSession session) {
        List<ReviewItemResponse> items = itemRepository.findBySessionId(session.getId()).stream()
                .sorted(Comparator.comparing(ReviewItem::getId))
                .map(this::toItemResponse)
                .toList();
        return new ReviewSessionResponse(
                session.getId(), session.getUserId(), session.getReviewType(), session.getStatus(),
                session.getTotalItems(), session.getCorrectItems(), session.getStartedAt(),
                session.getCompletedAt(), session.getRecommendationId(), items
        );
    }

    private ReviewItemResponse toItemResponse(ReviewItem item) {
        Skill skill = item.getSkill();
        Question question = item.getQuestion();
        List<ReviewOptionResponse> options = question == null ? List.of() : question.getOptions().stream()
                .sorted(Comparator.comparing(QuestionOption::getOrderIndex, Comparator.nullsLast(Integer::compareTo)))
                .map(option -> new ReviewOptionResponse(option.getId(), option.getLabel(), option.getContent()))
                .toList();
        return new ReviewItemResponse(
                item.getId(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                skill == null ? null : skill.getNameVi(),
                question == null ? null : question.getId(),
                item.getErrorEntryId(),
                item.getPromptText(),
                options,
                question == null ? null : question.getType(),
                skill != null && skill.getType() == com.koreanlearning.skill.SkillType.LISTENING,
                item.getAnsweredAt() != null,
                item.getCorrect(),
                explanation(item)
        );
    }

    private String explanation(ReviewItem item) {
        if (item.getQuestion() != null) return item.getQuestion().getExplanation();
        if (item.getErrorEntryId() == null) return null;
        return errorEntryRepository.findById(item.getErrorEntryId())
                .map(ErrorEntry::getExplanationVi)
                .orElse(null);
    }

    private Comparator<ErrorEntry> errorPriorityComparator() {
        return Comparator.<ErrorEntry>comparingInt(error ->
                        error.getSeverity() == ErrorSeverity.HIGH ? 1 : 0)
                .reversed()
                .thenComparing(error -> valueOrZero(error.getRepeatedCount()), Comparator.reverseOrder())
                .thenComparing(ErrorEntry::getLastOccurredAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private void validateLimit(int limit) {
        if (limit < 1 || limit > 20) throw new BadRequestException("Review limit phải từ 1 đến 20.");
    }

    private boolean hasExplicitSource(StartReviewRequest request) {
        return request.errorEntryId() != null
                || request.recommendationId() != null
                || request.lessonId() != null
                || (request.skillCode() != null && !request.skillCode().isBlank())
                || (request.topic() != null && !request.topic().isBlank());
    }

    private Skill resolveSkill(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return skillRepository.findByCode(normalized)
                .or(() -> skillRepository.findByCode("competency_" + normalized))
                .or(() -> skillRepository.findAll().stream()
                        .filter(skill -> skill.getType() != null
                                && skill.getType().name().equalsIgnoreCase(value.trim()))
                        .findFirst())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỹ năng " + value + "."));
    }

    private String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private int valueOrZero(Integer value) { return value == null ? 0 : value; }
    private double mastery(Double value) { return value == null ? 50.0 : value; }

    private record ReviewCandidate(Skill skill, Question question, ErrorEntry errorEntry) {}
}

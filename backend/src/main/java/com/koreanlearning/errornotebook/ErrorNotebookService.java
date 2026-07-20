package com.koreanlearning.errornotebook;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.ErrorEntryResponse;
import com.koreanlearning.errornotebook.dto.UpdateErrorStatusRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ErrorNotebookService {

    public static final int REQUIRED_SUCCESSFUL_REVIEWS = 2;

    private final ErrorEntryRepository errorEntryRepository;
    private final SkillRepository skillRepository;

    public ErrorNotebookService(
            ErrorEntryRepository errorEntryRepository,
            SkillRepository skillRepository
    ) {
        this.errorEntryRepository = errorEntryRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public ErrorEntryResponse recordError(CreateErrorEntryRequest request) {
        Skill skill = request.skillId() == null ? null : findSkill(request.skillId());
        Optional<ErrorEntry> existingError = findRepeatableError(request.userId(), request.skillId(), request.errorType());

        ErrorEntry savedError = existingError
                .map(error -> updateExistingError(error, request))
                .orElseGet(() -> createNewError(request, skill));

        return toResponse(savedError);
    }

    public List<ErrorEntryResponse> getErrorsByUser(Long userId) {
        return errorEntryRepository.findByUserIdOrderByLastOccurredAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ErrorEntryResponse> getErrorsByUserAndStatus(Long userId, ErrorStatus status) {
        return errorEntryRepository.findByUserIdAndStatusOrderByLastOccurredAtDesc(userId, status).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ErrorEntryResponse> getErrorsByUserAndSkill(Long userId, Long skillId) {
        findSkill(skillId);
        return errorEntryRepository.findByUserIdAndSkillIdOrderByLastOccurredAtDesc(userId, skillId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ErrorEntryResponse updateStatus(Long errorId, UpdateErrorStatusRequest request) {
        ErrorEntry errorEntry = findError(errorId);
        errorEntry.setStatus(request.status());
        return toResponse(errorEntryRepository.save(errorEntry));
    }

    @Transactional
    public ErrorEntryResponse markResolved(Long errorId) {
        ErrorEntry errorEntry = findError(errorId);
        errorEntry.setStatus(ErrorStatus.RESOLVED);
        return toResponse(errorEntryRepository.save(errorEntry));
    }

    @Transactional
    public ErrorEntryResponse recordReviewOutcome(Long errorId, boolean correct) {
        ErrorEntry errorEntry = findError(errorId);
        int successfulReviews = correct
                ? valueOrDefault(errorEntry.getSuccessfulReviewCount(), 0) + 1
                : 0;
        errorEntry.setSuccessfulReviewCount(successfulReviews);
        errorEntry.setStatus(successfulReviews >= REQUIRED_SUCCESSFUL_REVIEWS
                ? ErrorStatus.RESOLVED
                : ErrorStatus.PRACTICING);
        return toResponse(errorEntryRepository.save(errorEntry));
    }

    @Transactional
    public void deleteError(Long errorId) {
        ErrorEntry errorEntry = findError(errorId);
        errorEntry.setStatus(ErrorStatus.IGNORED);
        errorEntryRepository.save(errorEntry);
    }

    private Optional<ErrorEntry> findRepeatableError(Long userId, Long skillId, ErrorType errorType) {
        if (skillId == null) {
            return errorEntryRepository.findFirstByUserIdAndSkillIsNullAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                    userId,
                    errorType,
                    ErrorStatus.RESOLVED
            );
        }
        return errorEntryRepository.findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                userId,
                skillId,
                errorType,
                ErrorStatus.RESOLVED
        );
    }

    private ErrorEntry updateExistingError(ErrorEntry errorEntry, CreateErrorEntryRequest request) {
        int repeatedCount = valueOrDefault(errorEntry.getRepeatedCount(), 1) + 1;
        errorEntry.setRepeatedCount(repeatedCount);
        errorEntry.setSuccessfulReviewCount(0);
        errorEntry.setLastOccurredAt(LocalDateTime.now());
        errorEntry.setOriginalText(request.originalText().trim());
        errorEntry.setCorrectedText(trimToNull(request.correctedText()));
        errorEntry.setExplanationVi(trimToNull(request.explanationVi()));
        errorEntry.setSourceType(request.sourceType());
        errorEntry.setSourceId(request.sourceId());
        applyLearningContext(errorEntry, request);
        errorEntry.setStatus(ErrorStatus.NEED_REVIEW);
        if (repeatedCount >= 3) {
            errorEntry.setSeverity(ErrorSeverity.HIGH);
        } else if (request.severity() != null) {
            errorEntry.setSeverity(request.severity());
        }
        return errorEntryRepository.save(errorEntry);
    }

    private ErrorEntry createNewError(CreateErrorEntryRequest request, Skill skill) {
        ErrorEntry errorEntry = new ErrorEntry(
                request.userId(),
                skill,
                request.sourceType(),
                request.sourceId(),
                request.originalText().trim(),
                trimToNull(request.correctedText()),
                request.errorType(),
                trimToNull(request.explanationVi()),
                request.severity() == null ? ErrorSeverity.MEDIUM : request.severity()
        );
        errorEntry.setStatus(ErrorStatus.NEED_REVIEW);
        errorEntry.setRepeatedCount(1);
        errorEntry.setSuccessfulReviewCount(0);
        applyLearningContext(errorEntry, request);
        LocalDateTime now = LocalDateTime.now();
        errorEntry.setFirstOccurredAt(now);
        errorEntry.setLastOccurredAt(now);
        return errorEntryRepository.save(errorEntry);
    }

    private Skill findSkill(Long skillId) {
        return skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay skill voi id: " + skillId));
    }

    private ErrorEntry findError(Long errorId) {
        return errorEntryRepository.findById(errorId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay error entry voi id: " + errorId));
    }

    private ErrorEntryResponse toResponse(ErrorEntry errorEntry) {
        Skill skill = errorEntry.getSkill();
        return new ErrorEntryResponse(
                errorEntry.getId(),
                errorEntry.getUserId(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                skill == null ? null : skill.getNameVi(),
                errorEntry.getSourceType(),
                errorEntry.getSourceId(),
                errorEntry.getLessonId(),
                errorEntry.getLessonStepId(),
                errorEntry.getSkillTags(),
                errorEntry.getTopicTags(),
                errorEntry.getOriginalText(),
                errorEntry.getCorrectedText(),
                errorEntry.getErrorType(),
                errorEntry.getExplanationVi(),
                errorEntry.getSeverity(),
                errorEntry.getRepeatedCount(),
                errorEntry.getSuccessfulReviewCount(),
                REQUIRED_SUCCESSFUL_REVIEWS,
                errorEntry.getStatus(),
                errorEntry.getFirstOccurredAt(),
                errorEntry.getLastOccurredAt(),
                errorEntry.getCreatedAt(),
                errorEntry.getUpdatedAt()
        );
    }

    private int valueOrDefault(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void applyLearningContext(ErrorEntry errorEntry, CreateErrorEntryRequest request) {
        errorEntry.setLessonId(request.lessonId());
        errorEntry.setLessonStepId(request.lessonStepId());
        errorEntry.setSkillTags(jsonArrayOrEmpty(request.skillTags()));
        errorEntry.setTopicTags(jsonArrayOrEmpty(request.topicTags()));
    }

    private String jsonArrayOrEmpty(String value) {
        return value == null || value.isBlank() ? "[]" : value.trim();
    }
}

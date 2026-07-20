package com.koreanlearning.errornotebook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.ErrorEntryResponse;
import com.koreanlearning.errornotebook.dto.UpdateErrorStatusRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ErrorNotebookServiceTest {

    @Mock
    private ErrorEntryRepository errorEntryRepository;

    @Mock
    private SkillRepository skillRepository;

    private ErrorNotebookService errorNotebookService;

    @BeforeEach
    void setUp() {
        errorNotebookService = new ErrorNotebookService(errorEntryRepository, skillRepository);
    }

    @Test
    void shouldRecordNewErrorSuccessfully() {
        Skill skill = skill(4L, "particle_e_eseo");
        when(skillRepository.findById(4L)).thenReturn(Optional.of(skill));
        when(errorEntryRepository.findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                10L, 4L, ErrorType.UNKNOWN, ErrorStatus.RESOLVED
        )).thenReturn(Optional.empty());
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> savedError(invocation.getArgument(0), 100L));

        ErrorEntryResponse response = errorNotebookService.recordError(request(10L, 4L, ErrorType.UNKNOWN));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.skillId()).isEqualTo(4L);
        assertThat(response.status()).isEqualTo(ErrorStatus.NEED_REVIEW);
        assertThat(response.severity()).isEqualTo(ErrorSeverity.MEDIUM);
        assertThat(response.repeatedCount()).isEqualTo(1);
    }

    @Test
    void shouldKeepExactLessonStepContextForReviewLink() {
        Skill skill = skill(4L, "competency_listening");
        when(skillRepository.findById(4L)).thenReturn(Optional.of(skill));
        when(errorEntryRepository.findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                10L, 4L, ErrorType.LISTENING_ERROR, ErrorStatus.RESOLVED
        )).thenReturn(Optional.empty());
        when(errorEntryRepository.save(any(ErrorEntry.class)))
                .thenAnswer(invocation -> savedError(invocation.getArgument(0), 101L));

        ErrorEntryResponse response = errorNotebookService.recordError(new CreateErrorEntryRequest(
                10L, 4L, ErrorSourceType.LESSON, 8L,
                "Sai", "Đúng", ErrorType.LISTENING_ERROR, "Xem lại bài nghe.", ErrorSeverity.MEDIUM,
                8L, 501L, "[{\"skill\":\"listening\"}]", "[\"greeting\"]"
        ));

        assertThat(response.lessonId()).isEqualTo(8L);
        assertThat(response.lessonStepId()).isEqualTo(501L);
        assertThat(response.skillTags()).contains("listening");
        assertThat(response.topicTags()).contains("greeting");
    }

    @Test
    void shouldIncrementRepeatedCountForSameUnresolvedError() {
        Skill skill = skill(4L, "particle_e_eseo");
        ErrorEntry existingError = error(100L, 10L, skill, ErrorType.UNKNOWN, 1, ErrorSeverity.MEDIUM);
        when(skillRepository.findById(4L)).thenReturn(Optional.of(skill));
        when(errorEntryRepository.findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                10L, 4L, ErrorType.UNKNOWN, ErrorStatus.RESOLVED
        )).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.recordError(request(10L, 4L, ErrorType.UNKNOWN));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.repeatedCount()).isEqualTo(2);
        assertThat(response.severity()).isEqualTo(ErrorSeverity.MEDIUM);
        assertThat(response.status()).isEqualTo(ErrorStatus.NEED_REVIEW);
    }

    @Test
    void shouldUpgradeSeverityToHighWhenRepeatedAtLeastThreeTimes() {
        Skill skill = skill(4L, "particle_e_eseo");
        ErrorEntry existingError = error(100L, 10L, skill, ErrorType.UNKNOWN, 2, ErrorSeverity.MEDIUM);
        when(skillRepository.findById(4L)).thenReturn(Optional.of(skill));
        when(errorEntryRepository.findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
                10L, 4L, ErrorType.UNKNOWN, ErrorStatus.RESOLVED
        )).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.recordError(request(10L, 4L, ErrorType.UNKNOWN));

        assertThat(response.repeatedCount()).isEqualTo(3);
        assertThat(response.severity()).isEqualTo(ErrorSeverity.HIGH);
    }

    @Test
    void shouldUpdateStatusSuccessfully() {
        Skill skill = skill(4L, "particle_e_eseo");
        ErrorEntry existingError = error(100L, 10L, skill, ErrorType.UNKNOWN, 1, ErrorSeverity.MEDIUM);
        when(errorEntryRepository.findById(100L)).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.updateStatus(
                100L,
                new UpdateErrorStatusRequest(ErrorStatus.PRACTICING)
        );

        assertThat(response.status()).isEqualTo(ErrorStatus.PRACTICING);
    }

    @Test
    void shouldMarkResolvedSuccessfully() {
        Skill skill = skill(4L, "particle_e_eseo");
        ErrorEntry existingError = error(100L, 10L, skill, ErrorType.UNKNOWN, 1, ErrorSeverity.MEDIUM);
        when(errorEntryRepository.findById(100L)).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.markResolved(100L);

        assertThat(response.status()).isEqualTo(ErrorStatus.RESOLVED);
    }

    @Test
    void firstCorrectReviewKeepsErrorPracticing() {
        ErrorEntry existingError = error(100L, 10L, skill(4L, "particle_e_eseo"), ErrorType.UNKNOWN, 2, ErrorSeverity.MEDIUM);
        when(errorEntryRepository.findById(100L)).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.recordReviewOutcome(100L, true);

        assertThat(response.successfulReviewCount()).isEqualTo(1);
        assertThat(response.requiredSuccessfulReviews()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(ErrorStatus.PRACTICING);
    }

    @Test
    void secondCorrectReviewResolvesError() {
        ErrorEntry existingError = error(100L, 10L, skill(4L, "particle_e_eseo"), ErrorType.UNKNOWN, 2, ErrorSeverity.HIGH);
        existingError.setSuccessfulReviewCount(1);
        when(errorEntryRepository.findById(100L)).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.recordReviewOutcome(100L, true);

        assertThat(response.successfulReviewCount()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(ErrorStatus.RESOLVED);
    }

    @Test
    void wrongReviewAnswerResetsSuccessfulReviewProgress() {
        ErrorEntry existingError = error(100L, 10L, skill(4L, "particle_e_eseo"), ErrorType.UNKNOWN, 2, ErrorSeverity.HIGH);
        existingError.setSuccessfulReviewCount(1);
        when(errorEntryRepository.findById(100L)).thenReturn(Optional.of(existingError));
        when(errorEntryRepository.save(any(ErrorEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ErrorEntryResponse response = errorNotebookService.recordReviewOutcome(100L, false);

        assertThat(response.successfulReviewCount()).isZero();
        assertThat(response.status()).isEqualTo(ErrorStatus.PRACTICING);
    }

    @Test
    void shouldRejectRecordErrorWhenSkillDoesNotExist() {
        when(skillRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> errorNotebookService.recordError(request(10L, 999L, ErrorType.UNKNOWN)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("skill");
    }

    private CreateErrorEntryRequest request(Long userId, Long skillId, ErrorType errorType) {
        return new CreateErrorEntryRequest(
                userId,
                skillId,
                ErrorSourceType.QUIZ,
                501L,
                "저는 학교에 공부해요",
                "저는 학교에서 공부해요",
                errorType,
                "Dung 에서 cho noi dien ra hanh dong.",
                ErrorSeverity.MEDIUM
        );
    }

    private ErrorEntry error(Long id, Long userId, Skill skill, ErrorType errorType, Integer repeatedCount, ErrorSeverity severity) {
        ErrorEntry errorEntry = new ErrorEntry(
                userId,
                skill,
                ErrorSourceType.QUIZ,
                501L,
                "저는 학교에 공부해요",
                "저는 학교에서 공부해요",
                errorType,
                "Dung 에서 cho noi dien ra hanh dong.",
                severity
        );
        errorEntry.setId(id);
        errorEntry.setRepeatedCount(repeatedCount);
        errorEntry.setStatus(ErrorStatus.NEED_REVIEW);
        errorEntry.setFirstOccurredAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        errorEntry.setLastOccurredAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        errorEntry.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        errorEntry.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return errorEntry;
    }

    private ErrorEntry savedError(ErrorEntry errorEntry, Long id) {
        errorEntry.setId(id);
        errorEntry.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        errorEntry.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        if (errorEntry.getFirstOccurredAt() == null) {
            errorEntry.setFirstOccurredAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        }
        if (errorEntry.getLastOccurredAt() == null) {
            errorEntry.setLastOccurredAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        }
        return errorEntry;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }
}

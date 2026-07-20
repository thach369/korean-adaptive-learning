package com.koreanlearning.writing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.ai.MockWritingCorrectionProviderClient;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.ErrorEntryResponse;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import com.koreanlearning.writing.dto.WritingCorrectionResponse;
import com.koreanlearning.writing.dto.WritingSubmissionResponse;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WritingCorrectionServiceTest {

    @Mock
    private WritingSubmissionRepository submissionRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private ErrorNotebookService errorNotebookService;

    @Mock
    private LearnerProfileService learnerProfileService;

    @Mock
    private CompetencyAssessmentService competencyAssessmentService;

    @Mock
    private WritingPromptService writingPromptService;

    private WritingCorrectionService service;

    @BeforeEach
    void setUp() {
        service = new WritingCorrectionService(
                submissionRepository,
                new MockWritingCorrectionProviderClient(),
                skillRepository,
                errorNotebookService,
                learnerProfileService,
                competencyAssessmentService,
                writingPromptService
        );
    }

    @Test
    void shouldCorrectParticleError() {
        Skill skill = skill(4L, "particle_e_eseo");
        prepareCorrection(skill, 101L, 201L, 1);

        WritingCorrectionResponse response = service.correctWriting(
                new WritingCorrectionRequest(10L, "저는 학교에 공부해요")
        );

        assertThat(response.correctedText()).isEqualTo("저는 학교에서 공부해요");
        assertThat(response.analysisStatus()).isEqualTo(WritingAnalysisStatus.ERROR_DETECTED);
        assertThat(response.errorType()).isEqualTo(WritingErrorType.PARTICLE_ERROR);
        assertThat(response.skillCode()).isEqualTo("particle_e_eseo");
        assertThat(response.confidence()).isEqualTo(0.95);
    }

    @Test
    void shouldCreateErrorEntryForParticleError() {
        Skill skill = skill(4L, "particle_e_eseo");
        prepareCorrection(skill, 101L, 201L, 1);
        ArgumentCaptor<CreateErrorEntryRequest> captor = ArgumentCaptor.forClass(CreateErrorEntryRequest.class);

        service.correctWriting(new WritingCorrectionRequest(10L, "저는 학교에 공부해요"));

        verify(errorNotebookService).recordError(captor.capture());
        assertThat(captor.getValue().sourceType()).isEqualTo(ErrorSourceType.WRITING);
        assertThat(captor.getValue().sourceId()).isEqualTo(101L);
        assertThat(captor.getValue().skillId()).isEqualTo(4L);
        assertThat(captor.getValue().errorType()).isEqualTo(ErrorType.PARTICLE_ERROR);
        assertThat(captor.getValue().severity()).isEqualTo(ErrorSeverity.MEDIUM);
        assertThat(captor.getValue().skillTags()).contains("WRITING", "GRAMMAR");
    }

    @Test
    void shouldUpdateMasteryForParticleError() {
        Skill skill = skill(4L, "particle_e_eseo");
        prepareCorrection(skill, 101L, 201L, 2);
        ArgumentCaptor<MasteryUpdateRequest> captor = ArgumentCaptor.forClass(MasteryUpdateRequest.class);

        service.correctWriting(new WritingCorrectionRequest(10L, "저는 학교에 공부해요"));

        verify(learnerProfileService).updateMastery(captor.capture());
        MasteryUpdateRequest request = captor.getValue();
        assertThat(request.sourceType()).isEqualTo(EvidenceSourceType.WRITING);
        assertThat(request.sourceId()).isEqualTo(101L);
        assertThat(request.isCorrect()).isFalse();
        assertThat(request.difficultyLevel()).isEqualTo(2);
        assertThat(request.repeatedError()).isTrue();
    }

    @Test
    void shouldCorrectPastTenseWhenYesterdayIsPresent() {
        Skill skill = skill(8L, "past_tense");
        prepareCorrection(skill, 102L, 202L, 1);

        WritingCorrectionResponse response = service.correctWriting(
                new WritingCorrectionRequest(10L, "어제 밥을 먹어요")
        );

        assertThat(response.correctedText()).isEqualTo("어제 밥을 먹었어요");
        assertThat(response.errorType()).isEqualTo(WritingErrorType.TENSE_ERROR);
        assertThat(response.skillCode()).isEqualTo("past_tense");
        assertThat(response.confidence()).isEqualTo(0.9);
    }

    @Test
    void shouldReturnUnableToAnalyzeWhenNoRuleMatches() {
        prepareNoErrorSubmission(103L);

        WritingCorrectionResponse response = service.correctWriting(
                new WritingCorrectionRequest(10L, "안녕하세요")
        );

        assertThat(response.correctedText()).isNull();
        assertThat(response.analysisStatus()).isEqualTo(WritingAnalysisStatus.UNABLE_TO_ANALYZE);
        assertThat(response.errorType()).isEqualTo(WritingErrorType.UNKNOWN);
        assertThat(response.skillId()).isNull();
        assertThat(response.errorEntryId()).isNull();
    }

    @Test
    void shouldNotCreateEvidenceOrErrorWhenAnalysisIsUncertain() {
        prepareNoErrorSubmission(103L);

        service.correctWriting(new WritingCorrectionRequest(10L, "안녕하세요"));

        verify(errorNotebookService, never()).recordError(any(CreateErrorEntryRequest.class));
        verify(learnerProfileService, never()).updateMastery(any(MasteryUpdateRequest.class));
        verify(competencyAssessmentService, never()).recordEvidence(any(), any(), any(), any(), any(Boolean.class), any(Integer.class), any(Double.class));
    }

    @Test
    void shouldMarkKnownCorrectRewriteAsEvidence() {
        Skill skill = skill(4L, "particle_e_eseo");
        when(skillRepository.findByCode(skill.getCode())).thenReturn(Optional.of(skill));
        when(submissionRepository.save(any(WritingSubmission.class)))
                .thenAnswer(invocation -> savedSubmission(invocation.getArgument(0), 104L));

        WritingCorrectionResponse response = service.correctWriting(
                new WritingCorrectionRequest(10L, "저는 학교에서 공부해요")
        );

        assertThat(response.analysisStatus()).isEqualTo(WritingAnalysisStatus.CORRECT);
        verify(learnerProfileService).updateMastery(any(MasteryUpdateRequest.class));
        verify(errorNotebookService, never()).recordError(any(CreateErrorEntryRequest.class));
    }

    @Test
    void shouldGetSubmissionHistoryNewestFirst() {
        Skill skill = skill(4L, "particle_e_eseo");
        WritingSubmission submission = savedSubmission(new WritingSubmission(
                10L,
                "저는 학교에 공부해요",
                "저는 학교에서 공부해요",
                WritingErrorType.PARTICLE_ERROR,
                skill,
                "Dùng 에서 cho nơi hành động diễn ra.",
                0.95,
                WritingCorrectionProvider.MOCK
        ), 101L);
        when(submissionRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(submission));

        List<WritingSubmissionResponse> responses = service.getSubmissionsByUser(10L);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().id()).isEqualTo(101L);
        assertThat(responses.getFirst().skillCode()).isEqualTo("particle_e_eseo");
        assertThat(responses.getFirst().provider()).isEqualTo(WritingCorrectionProvider.MOCK);
    }

    private void prepareCorrection(Skill skill, Long submissionId, Long errorEntryId, int repeatedCount) {
        when(skillRepository.findByCode(skill.getCode())).thenReturn(Optional.of(skill));
        when(submissionRepository.save(any(WritingSubmission.class)))
                .thenAnswer(invocation -> savedSubmission(invocation.getArgument(0), submissionId));
        when(errorNotebookService.recordError(any(CreateErrorEntryRequest.class)))
                .thenReturn(errorResponse(errorEntryId, skill, repeatedCount));
    }

    private void prepareNoErrorSubmission(Long submissionId) {
        when(submissionRepository.save(any(WritingSubmission.class)))
                .thenAnswer(invocation -> savedSubmission(invocation.getArgument(0), submissionId));
    }

    private ErrorEntryResponse errorResponse(Long id, Skill skill, int repeatedCount) {
        LocalDateTime now = LocalDateTime.parse("2026-07-17T00:00:00");
        return new ErrorEntryResponse(
                id,
                10L,
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                ErrorSourceType.WRITING,
                101L,
                "저는 학교에 공부해요",
                "저는 학교에서 공부해요",
                ErrorType.PARTICLE_ERROR,
                "Dùng 에서 cho nơi hành động diễn ra.",
                ErrorSeverity.MEDIUM,
                repeatedCount,
                0,
                2,
                ErrorStatus.NEED_REVIEW,
                now,
                now,
                now,
                now
        );
    }

    private WritingSubmission savedSubmission(WritingSubmission submission, Long id) {
        submission.setId(id);
        submission.setCreatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
        submission.setUpdatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
        return submission;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 2, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-17T00:00:00Z"));
        return skill;
    }
}

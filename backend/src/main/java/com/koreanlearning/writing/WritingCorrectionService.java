package com.koreanlearning.writing;

import com.koreanlearning.ai.WritingCorrectionProviderClient;
import com.koreanlearning.ai.WritingCorrectionResult;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.ErrorEntryResponse;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.learnerprofile.SkillTagTaxonomy;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import com.koreanlearning.writing.dto.WritingCorrectionResponse;
import com.koreanlearning.writing.dto.WritingSubmissionResponse;
import com.koreanlearning.writing.dto.WritingPromptResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WritingCorrectionService {

    private final WritingSubmissionRepository submissionRepository;
    private final WritingCorrectionProviderClient providerClient;
    private final SkillRepository skillRepository;
    private final ErrorNotebookService errorNotebookService;
    private final LearnerProfileService learnerProfileService;
    private final CompetencyAssessmentService competencyAssessmentService;
    private final WritingPromptService promptService;

    public WritingCorrectionService(
            WritingSubmissionRepository submissionRepository,
            WritingCorrectionProviderClient providerClient,
            SkillRepository skillRepository,
            ErrorNotebookService errorNotebookService,
            LearnerProfileService learnerProfileService,
            CompetencyAssessmentService competencyAssessmentService,
            WritingPromptService promptService
    ) {
        this.submissionRepository = submissionRepository;
        this.providerClient = providerClient;
        this.skillRepository = skillRepository;
        this.errorNotebookService = errorNotebookService;
        this.learnerProfileService = learnerProfileService;
        this.competencyAssessmentService = competencyAssessmentService;
        this.promptService = promptService;
    }

    @Transactional
    public WritingCorrectionResponse correctWriting(WritingCorrectionRequest request) {
        String originalText = request.text().trim();
        WritingCorrectionResult result = providerClient.correct(request.userId(), originalText);
        Skill skill = findSkill(result.skillCode());

        WritingSubmission submission = new WritingSubmission(
                request.userId(),
                originalText,
                result.correctedText(),
                result.errorType(),
                skill,
                result.explanationVi(),
                result.confidence(),
                result.provider()
        );
        WritingSubmission savedSubmission = submissionRepository.save(submission);

        if (result.analysisStatus() != WritingAnalysisStatus.UNABLE_TO_ANALYZE) {
            competencyAssessmentService.recordEvidence(
                    request.userId(), CompetencySkill.WRITING, EvidenceSourceType.WRITING,
                    savedSubmission.getId(), result.analysisStatus() == WritingAnalysisStatus.CORRECT,
                    2, 0.5
            );
        }

        ErrorEntryResponse errorEntry = null;
        if (result.analysisStatus() == WritingAnalysisStatus.ERROR_DETECTED) {
            List<CompetencySkill> skillTags = SkillTagTaxonomy.normalize(
                    CompetencySkill.WRITING.name(),
                    skill == null ? null : skill.getType().name(),
                    skill == null ? result.skillCode() : skill.getCode(),
                    result.errorType().name()
            );
            errorEntry = errorNotebookService.recordError(new CreateErrorEntryRequest(
                    request.userId(),
                    skill == null ? null : skill.getId(),
                    ErrorSourceType.WRITING,
                    savedSubmission.getId(),
                    originalText,
                    result.correctedText(),
                    mapErrorType(result.errorType()),
                    result.explanationVi(),
                    ErrorSeverity.MEDIUM,
                    null,
                    null,
                    SkillTagTaxonomy.toJson(skillTags),
                    SkillTagTaxonomy.topicsToJson(result.skillCode(), result.errorType().name())
            ));

            if (skill != null) {
                learnerProfileService.updateMastery(new MasteryUpdateRequest(
                        request.userId(),
                        skill.getId(),
                        EvidenceSourceType.WRITING,
                        savedSubmission.getId(),
                        false,
                        2,
                        null,
                        false,
                        errorEntry != null && errorEntry.repeatedCount() != null && errorEntry.repeatedCount() > 1
                ));
            }
        } else if (result.analysisStatus() == WritingAnalysisStatus.CORRECT && skill != null) {
            learnerProfileService.updateMastery(new MasteryUpdateRequest(
                    request.userId(),
                    skill.getId(),
                    EvidenceSourceType.WRITING,
                    savedSubmission.getId(),
                    true,
                    2,
                    null,
                    false,
                    false
            ));
        }

        return new WritingCorrectionResponse(
                savedSubmission.getId(),
                result.analysisStatus(),
                savedSubmission.getOriginalText(),
                savedSubmission.getCorrectedText(),
                savedSubmission.getErrorType(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                savedSubmission.getExplanationVi(),
                savedSubmission.getConfidence(),
                errorEntry == null ? null : errorEntry.id()
        );
    }

    public List<WritingSubmissionResponse> getSubmissionsByUser(Long userId) {
        return submissionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<WritingPromptResponse> getPrompts() {
        return promptService.getPrompts();
    }

    public WritingPromptResponse getSuggestedPrompt(Long userId, WritingTopic topic) {
        return promptService.getSuggestedPrompt(userId, topic);
    }

    private Skill findSkill(String skillCode) {
        if (skillCode == null || skillCode.isBlank()) {
            return null;
        }
        return skillRepository.findByCode(skillCode).orElse(null);
    }

    private ErrorType mapErrorType(WritingErrorType writingErrorType) {
        return switch (writingErrorType) {
            case PARTICLE_ERROR -> ErrorType.PARTICLE_ERROR;
            case TENSE_ERROR -> ErrorType.TENSE_ERROR;
            case WORD_ORDER_ERROR -> ErrorType.WORD_ORDER_ERROR;
            default -> ErrorType.UNKNOWN;
        };
    }

    private WritingSubmissionResponse toResponse(WritingSubmission submission) {
        Skill skill = submission.getSkill();
        return new WritingSubmissionResponse(
                submission.getId(),
                analysisStatus(submission.getErrorType()),
                submission.getUserId(),
                submission.getOriginalText(),
                submission.getCorrectedText(),
                submission.getErrorType(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getCode(),
                submission.getExplanationVi(),
                submission.getConfidence(),
                submission.getProvider(),
                submission.getCreatedAt(),
                submission.getUpdatedAt()
        );
    }

    private WritingAnalysisStatus analysisStatus(WritingErrorType errorType) {
        if (errorType == WritingErrorType.NO_ERROR) return WritingAnalysisStatus.CORRECT;
        if (errorType == WritingErrorType.UNKNOWN) return WritingAnalysisStatus.UNABLE_TO_ANALYZE;
        return WritingAnalysisStatus.ERROR_DETECTED;
    }
}

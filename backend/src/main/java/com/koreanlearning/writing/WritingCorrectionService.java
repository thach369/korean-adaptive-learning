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
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import com.koreanlearning.writing.dto.WritingCorrectionResponse;
import com.koreanlearning.writing.dto.WritingSubmissionResponse;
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

    public WritingCorrectionService(
            WritingSubmissionRepository submissionRepository,
            WritingCorrectionProviderClient providerClient,
            SkillRepository skillRepository,
            ErrorNotebookService errorNotebookService,
            LearnerProfileService learnerProfileService
    ) {
        this.submissionRepository = submissionRepository;
        this.providerClient = providerClient;
        this.skillRepository = skillRepository;
        this.errorNotebookService = errorNotebookService;
        this.learnerProfileService = learnerProfileService;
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

        ErrorEntryResponse errorEntry = null;
        if (result.errorType() != WritingErrorType.NO_ERROR) {
            errorEntry = errorNotebookService.recordError(new CreateErrorEntryRequest(
                    request.userId(),
                    skill == null ? null : skill.getId(),
                    ErrorSourceType.WRITING,
                    savedSubmission.getId(),
                    originalText,
                    result.correctedText(),
                    mapErrorType(result.errorType()),
                    result.explanationVi(),
                    ErrorSeverity.MEDIUM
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
        }

        return new WritingCorrectionResponse(
                savedSubmission.getId(),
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
}

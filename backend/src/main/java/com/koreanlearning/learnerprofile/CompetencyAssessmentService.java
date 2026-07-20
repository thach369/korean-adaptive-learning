package com.koreanlearning.learnerprofile;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import com.koreanlearning.learnerprofile.dto.CompetencySkillResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompetencyAssessmentService {

    private static final int ASSESSED_EVIDENCE_THRESHOLD = 3;

    private final SkillEvidenceRepository evidenceRepository;
    private final SkillRepository skillRepository;
    private final LearnerProfileService learnerProfileService;

    public CompetencyAssessmentService(
            SkillEvidenceRepository evidenceRepository,
            SkillRepository skillRepository,
            LearnerProfileService learnerProfileService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.skillRepository = skillRepository;
        this.learnerProfileService = learnerProfileService;
    }

    public CompetencyProfileResponse getProfile(Long userId) {
        List<SkillEvidence> evidence = evidenceRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<CompetencySkillResponse> all = Arrays.stream(CompetencySkill.values())
                .map(skill -> summarize(skill, evidence))
                .toList();
        List<CompetencySkillResponse> primary = all.stream()
                .filter(item -> item.category().equals("PRIMARY"))
                .toList();
        List<CompetencySkillResponse> foundation = all.stream()
                .filter(item -> item.category().equals("FOUNDATION"))
                .toList();
        boolean radarAvailable = primary.stream().filter(item -> item.score() != null).count() >= 2;
        return new CompetencyProfileResponse(primary, foundation, radarAvailable);
    }

    @Transactional
    public void recordEvidence(
            Long userId,
            CompetencySkill competency,
            EvidenceSourceType sourceType,
            Long sourceId,
            boolean correct,
            int difficulty,
            double weight
    ) {
        if (weight <= 0 || weight > 1.0) {
            throw new BadRequestException("Trọng số bằng chứng năng lực phải lớn hơn 0 và không vượt quá 1.");
        }
        Skill skill = skillRepository.findByCode(competency.skillCode())
                .orElseThrow(() -> new BadRequestException(
                        "Thiếu cấu hình skill năng lực: " + competency.skillCode()
                ));
        learnerProfileService.updateMastery(new MasteryUpdateRequest(
                userId, skill.getId(), sourceType, sourceId, correct,
                Math.max(1, Math.min(5, difficulty)), null, false, false
        ), weight);
    }

    private CompetencySkillResponse summarize(CompetencySkill competency, List<SkillEvidence> allEvidence) {
        if (competency == CompetencySkill.SPEAKING) {
            return new CompetencySkillResponse(
                    competency, competency.displayName(), competency.category(), null,
                    SkillAssessmentStatus.NOT_ASSESSED, 0, 0, null, null
            );
        }
        List<SkillEvidence> matching = allEvidence.stream()
                .filter(item -> item.getSkill() != null)
                .filter(item -> competency.skillCode().equals(item.getSkill().getCode()))
                .toList();
        if (matching.isEmpty()) {
            return new CompetencySkillResponse(
                    competency, competency.displayName(), competency.category(), null,
                    SkillAssessmentStatus.NOT_ASSESSED, 0, 0, null, null
            );
        }
        double totalWeight = matching.stream().mapToDouble(this::weight).sum();
        double correctWeight = matching.stream()
                .filter(item -> Boolean.TRUE.equals(item.getIsCorrect()))
                .mapToDouble(this::weight)
                .sum();
        long correctCount = matching.stream().filter(item -> Boolean.TRUE.equals(item.getIsCorrect())).count();
        Double score = totalWeight == 0 ? null : round(correctWeight * 100.0 / totalWeight);
        double confidence = round(Math.min(100.0, matching.size() * 100.0 / 5.0));
        LocalDateTime lastPracticed = matching.stream()
                .map(SkillEvidence::getCreatedAt)
                .filter(value -> value != null)
                .max(LocalDateTime::compareTo)
                .orElse(null);
        SkillAssessmentStatus status = matching.size() < ASSESSED_EVIDENCE_THRESHOLD
                ? SkillAssessmentStatus.LOW_CONFIDENCE
                : SkillAssessmentStatus.ASSESSED;
        return new CompetencySkillResponse(
                competency, competency.displayName(), competency.category(), score,
                status, matching.size(), correctCount, confidence, lastPracticed
        );
    }

    private double weight(SkillEvidence evidence) {
        return evidence.getEvidenceWeight() == null ? 1.0 : evidence.getEvidenceWeight();
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}

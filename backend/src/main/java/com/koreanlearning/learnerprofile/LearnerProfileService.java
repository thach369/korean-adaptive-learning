package com.koreanlearning.learnerprofile;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.learnerprofile.dto.SkillEvidenceResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LearnerProfileService {

    private static final double DEFAULT_MASTERY = 50.0;
    private static final double DEFAULT_CONFIDENCE = 0.0;

    private final LearnerSkillProfileRepository profileRepository;
    private final SkillEvidenceRepository evidenceRepository;
    private final SkillRepository skillRepository;

    public LearnerProfileService(
            LearnerSkillProfileRepository profileRepository,
            SkillEvidenceRepository evidenceRepository,
            SkillRepository skillRepository
    ) {
        this.profileRepository = profileRepository;
        this.evidenceRepository = evidenceRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public LearnerSkillProfile getOrCreateProfile(Long userId, Long skillId) {
        return profileRepository.findByUserIdAndSkillId(userId, skillId)
                .orElseGet(() -> profileRepository.save(new LearnerSkillProfile(userId, findSkill(skillId))));
    }

    public List<LearnerSkillProfileResponse> getProfilesByUser(Long userId) {
        return profileRepository.findByUserId(userId).stream()
                .map(this::toProfileResponse)
                .toList();
    }

    public LearnerSkillProfileResponse getProfileByUserAndSkill(Long userId, Long skillId) {
        return profileRepository.findByUserIdAndSkillId(userId, skillId)
                .map(this::toProfileResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Khong tim thay learner profile cua user " + userId + " va skill " + skillId
                ));
    }

    @Transactional
    public LearnerSkillProfileResponse updateMastery(MasteryUpdateRequest request) {
        return updateMastery(request, 1.0);
    }

    @Transactional
    public LearnerSkillProfileResponse updateMastery(MasteryUpdateRequest request, double evidenceWeight) {
        LearnerSkillProfile profile = getOrCreateProfile(request.userId(), request.skillId());
        Skill skill = profile.getSkill();

        double masteryBefore = valueOrDefault(profile.getMasteryScore(), DEFAULT_MASTERY);
        double confidenceBefore = valueOrDefault(profile.getConfidenceScore(), DEFAULT_CONFIDENCE);
        int attemptBefore = valueOrDefault(profile.getAttemptCount(), 0);
        int correctBefore = valueOrDefault(profile.getCorrectCount(), 0);

        boolean hintUsed = Boolean.TRUE.equals(request.hintUsed());
        boolean repeatedError = Boolean.TRUE.equals(request.repeatedError());
        double evidenceScore = calculateEvidenceScore(
                request.isCorrect(),
                request.difficultyLevel(),
                request.responseTimeSeconds(),
                hintUsed,
                repeatedError
        );
        double masteryAfter = clamp(masteryBefore * 0.8 + evidenceScore * 0.2);
        int attemptAfter = attemptBefore + 1;
        int correctAfter = correctBefore + (Boolean.TRUE.equals(request.isCorrect()) ? 1 : 0);
        double confidenceAfter = calculateConfidence(confidenceBefore, attemptAfter);

        profile.setMasteryScore(masteryAfter);
        profile.setConfidenceScore(confidenceAfter);
        profile.setAttemptCount(attemptAfter);
        profile.setCorrectCount(correctAfter);
        profile.setLastPracticedAt(LocalDateTime.now());

        LearnerSkillProfile savedProfile = profileRepository.save(profile);
        SkillEvidence evidence = new SkillEvidence(
                request.userId(),
                skill,
                request.sourceType(),
                request.sourceId(),
                request.isCorrect(),
                request.difficultyLevel(),
                request.responseTimeSeconds(),
                hintUsed,
                repeatedError,
                evidenceScore,
                masteryBefore,
                masteryAfter,
                confidenceBefore,
                confidenceAfter
        );
        evidence.setEvidenceWeight(evidenceWeight);
        evidenceRepository.save(evidence);

        return toProfileResponse(savedProfile);
    }

    public List<SkillEvidenceResponse> getEvidenceByUser(Long userId) {
        return evidenceRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toEvidenceResponse)
                .toList();
    }

    double calculateEvidenceScore(
            Boolean isCorrect,
            Integer difficultyLevel,
            Integer responseTimeSeconds,
            boolean hintUsed,
            boolean repeatedError
    ) {
        double score = 50.0;
        boolean correct = Boolean.TRUE.equals(isCorrect);

        score += correct ? 30.0 : -25.0;
        score += correct ? difficultyLevel * 5.0 : -difficultyLevel * 2.0;

        if (hintUsed) {
            score -= 10.0;
        }
        if (responseTimeSeconds != null && responseTimeSeconds > 30) {
            score -= 5.0;
        }
        if (repeatedError) {
            score -= 10.0;
        }

        return clamp(score);
    }

    private double calculateConfidence(double oldConfidence, int attemptAfter) {
        double confidence = oldConfidence + 8.0;
        if (attemptAfter >= 5) {
            confidence += 2.0;
        }
        return clamp(confidence);
    }

    private Skill findSkill(Long skillId) {
        return skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay skill voi id: " + skillId));
    }

    private LearnerSkillProfileResponse toProfileResponse(LearnerSkillProfile profile) {
        Skill skill = profile.getSkill();
        return new LearnerSkillProfileResponse(
                profile.getId(),
                profile.getUserId(),
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                profile.getMasteryScore(),
                profile.getConfidenceScore(),
                profile.getAttemptCount(),
                profile.getCorrectCount(),
                profile.getLastPracticedAt(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private SkillEvidenceResponse toEvidenceResponse(SkillEvidence evidence) {
        Skill skill = evidence.getSkill();
        return new SkillEvidenceResponse(
                evidence.getId(),
                evidence.getUserId(),
                skill.getId(),
                skill.getCode(),
                evidence.getSourceType(),
                evidence.getSourceId(),
                evidence.getIsCorrect(),
                evidence.getDifficultyLevel(),
                evidence.getResponseTimeSeconds(),
                evidence.getHintUsed(),
                evidence.getRepeatedError(),
                evidence.getEvidenceScore(),
                evidence.getMasteryBefore(),
                evidence.getMasteryAfter(),
                evidence.getConfidenceBefore(),
                evidence.getConfidenceAfter(),
                evidence.getEvidenceWeight(),
                evidence.getCreatedAt()
        );
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double valueOrDefault(Double value, double defaultValue) {
        return value == null ? defaultValue : value;
    }

    private int valueOrDefault(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }
}

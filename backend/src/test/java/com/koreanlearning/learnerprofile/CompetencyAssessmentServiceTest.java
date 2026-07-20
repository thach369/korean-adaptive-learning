package com.koreanlearning.learnerprofile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import com.koreanlearning.learnerprofile.dto.CompetencySkillResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompetencyAssessmentServiceTest {

    @Mock SkillEvidenceRepository evidenceRepository;
    @Mock SkillRepository skillRepository;
    @Mock LearnerProfileService learnerProfileService;
    CompetencyAssessmentService service;

    @BeforeEach
    void setUp() {
        service = new CompetencyAssessmentService(evidenceRepository, skillRepository, learnerProfileService);
    }

    @Test
    void newLearnerHasNullScoresInsteadOfFakeZeroes() {
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());

        CompetencyProfileResponse profile = service.getProfile(10L);

        assertThat(profile.primarySkills()).hasSize(4)
                .allSatisfy(skill -> {
                    assertThat(skill.score()).isNull();
                    assertThat(skill.status()).isEqualTo(SkillAssessmentStatus.NOT_ASSESSED);
                    assertThat(skill.evidenceCount()).isZero();
                });
        assertThat(profile.radarAvailable()).isFalse();
        assertThat(find(profile, CompetencySkill.SPEAKING).score()).isNull();
    }

    @Test
    void weightedEvidenceBuildsScoreAndLowConfidenceStatus() {
        Skill listening = skill(1L, "competency_listening", SkillType.LISTENING);
        SkillEvidence correct = evidence(listening, true, 0.8, LocalDateTime.now().minusMinutes(2));
        SkillEvidence wrong = evidence(listening, false, 0.2, LocalDateTime.now());
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(wrong, correct));

        CompetencySkillResponse result = find(service.getProfile(10L), CompetencySkill.LISTENING);

        assertThat(result.score()).isEqualTo(80.0);
        assertThat(result.evidenceCount()).isEqualTo(2);
        assertThat(result.correctCount()).isEqualTo(1);
        assertThat(result.status()).isEqualTo(SkillAssessmentStatus.LOW_CONFIDENCE);
        assertThat(result.confidenceScore()).isEqualTo(40.0);
    }

    @Test
    void threeEvidenceItemsMarkSkillAsAssessed() {
        Skill reading = skill(2L, "competency_reading", SkillType.READING);
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(
                evidence(reading, true, 1.0, LocalDateTime.now()),
                evidence(reading, true, 1.0, LocalDateTime.now()),
                evidence(reading, false, 1.0, LocalDateTime.now())
        ));

        assertThat(find(service.getProfile(10L), CompetencySkill.READING).status())
                .isEqualTo(SkillAssessmentStatus.ASSESSED);
    }

    @Test
    void radarIsAvailableWhenAtLeastTwoPrimarySkillsHaveEvidence() {
        Skill listening = skill(1L, "competency_listening", SkillType.LISTENING);
        Skill reading = skill(2L, "competency_reading", SkillType.READING);
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(
                evidence(listening, true, 1.0, LocalDateTime.now()),
                evidence(reading, false, 1.0, LocalDateTime.now())
        ));

        CompetencyProfileResponse profile = service.getProfile(10L);

        assertThat(profile.radarAvailable()).isTrue();
    }

    @Test
    void speakingPracticeDoesNotCreateAnAssessmentScore() {
        Skill speaking = skill(3L, "competency_speaking", SkillType.SPEAKING);
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(
                evidence(speaking, true, 1.0, LocalDateTime.now())
        ));

        CompetencySkillResponse result = find(service.getProfile(10L), CompetencySkill.SPEAKING);

        assertThat(result.score()).isNull();
        assertThat(result.status()).isEqualTo(SkillAssessmentStatus.NOT_ASSESSED);
        assertThat(result.evidenceCount()).isZero();
    }

    @Test
    void invalidEvidenceWeightIsRejected() {
        assertThatThrownBy(() -> service.recordEvidence(
                10L, CompetencySkill.GRAMMAR, EvidenceSourceType.LESSON, 1L, true, 1, 1.5
        )).isInstanceOf(BadRequestException.class);
    }

    private CompetencySkillResponse find(CompetencyProfileResponse profile, CompetencySkill skill) {
        return java.util.stream.Stream.concat(profile.primarySkills().stream(), profile.foundationSkills().stream())
                .filter(item -> item.skill() == skill)
                .findFirst().orElseThrow();
    }

    private Skill skill(Long id, String code, SkillType type) {
        Skill skill = new Skill(code, code, null, null, type, 1, true);
        skill.setId(id);
        return skill;
    }

    private SkillEvidence evidence(Skill skill, boolean correct, double weight, LocalDateTime createdAt) {
        SkillEvidence evidence = new SkillEvidence(
                10L, skill, EvidenceSourceType.LESSON, 1L, correct, 1,
                null, false, false, correct ? 100.0 : 0.0,
                50.0, 50.0, 0.0, 20.0
        );
        evidence.setEvidenceWeight(weight);
        evidence.setCreatedAt(createdAt);
        return evidence;
    }
}

package com.koreanlearning.learnerprofile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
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
class LearnerProfileServiceTest {

    @Mock
    private LearnerSkillProfileRepository profileRepository;

    @Mock
    private SkillEvidenceRepository evidenceRepository;

    @Mock
    private SkillRepository skillRepository;

    private LearnerProfileService learnerProfileService;

    @BeforeEach
    void setUp() {
        learnerProfileService = new LearnerProfileService(profileRepository, evidenceRepository, skillRepository);
    }

    @Test
    void shouldCreateProfileWhenUpdatingMasteryForFirstTime() {
        Skill skill = skill(1L, "particle_e_eseo");
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.empty());
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(correctRequest());

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.skillId()).isEqualTo(1L);
        assertThat(response.attemptCount()).isEqualTo(1);
        assertThat(response.correctCount()).isEqualTo(1);
        verify(evidenceRepository).save(any(SkillEvidence.class));
    }

    @Test
    void shouldIncreaseMasteryForCorrectHardQuestionWithoutHint() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile profile = profile(10L, skill, 50.0, 0.0, 0, 0);
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(correctRequest());

        assertThat(response.masteryScore()).isGreaterThan(50.0);
        assertThat(response.masteryScore()).isEqualTo(60.0);
    }

    @Test
    void shouldDecreaseMasteryForWrongEasyQuestion() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile profile = profile(10L, skill, 50.0, 0.0, 0, 0);
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(new MasteryUpdateRequest(
                10L, 1L, EvidenceSourceType.QUIZ, 500L, false, 1, null, false, false
        ));

        assertThat(response.masteryScore()).isLessThan(50.0);
        assertThat(response.masteryScore()).isEqualTo(44.6);
    }

    @Test
    void shouldLowerEvidenceScoreWhenHintIsUsed() {
        double withoutHint = learnerProfileService.calculateEvidenceScore(true, 3, null, false, false);
        double withHint = learnerProfileService.calculateEvidenceScore(true, 3, null, true, false);

        assertThat(withHint).isEqualTo(withoutHint - 10.0);
    }

    @Test
    void shouldDecreaseMasteryMoreWhenRepeatedError() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile normalProfile = profile(10L, skill, 50.0, 0.0, 0, 0);
        LearnerSkillProfile repeatedProfile = profile(10L, skill, 50.0, 0.0, 0, 0);

        when(profileRepository.findByUserIdAndSkillId(10L, 1L))
                .thenReturn(Optional.of(normalProfile))
                .thenReturn(Optional.of(repeatedProfile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse normal = learnerProfileService.updateMastery(new MasteryUpdateRequest(
                10L, 1L, EvidenceSourceType.QUIZ, 501L, false, 3, null, false, false
        ));
        LearnerSkillProfileResponse repeated = learnerProfileService.updateMastery(new MasteryUpdateRequest(
                10L, 1L, EvidenceSourceType.QUIZ, 502L, false, 3, null, false, true
        ));

        assertThat(repeated.masteryScore()).isLessThan(normal.masteryScore());
    }

    @Test
    void shouldNotLetMasteryExceedOneHundred() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile profile = profile(10L, skill, 100.0, 90.0, 20, 20);
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(correctRequest());

        assertThat(response.masteryScore()).isLessThanOrEqualTo(100.0);
    }

    @Test
    void shouldNotLetMasteryGoBelowZero() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile profile = profile(10L, skill, 0.0, 90.0, 20, 0);
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(new MasteryUpdateRequest(
                10L, 1L, EvidenceSourceType.QUIZ, 503L, false, 5, 40, true, true
        ));

        assertThat(response.masteryScore()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    void shouldIncreaseConfidenceAfterEachAttempt() {
        Skill skill = skill(1L, "particle_e_eseo");
        LearnerSkillProfile profile = profile(10L, skill, 50.0, 16.0, 2, 1);
        when(profileRepository.findByUserIdAndSkillId(10L, 1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LearnerSkillProfile.class))).thenAnswer(invocation -> savedProfile(invocation.getArgument(0), 100L));
        when(evidenceRepository.save(any(SkillEvidence.class))).thenAnswer(invocation -> savedEvidence(invocation.getArgument(0), 200L));

        LearnerSkillProfileResponse response = learnerProfileService.updateMastery(correctRequest());

        assertThat(response.confidenceScore()).isEqualTo(24.0);
    }

    @Test
    void shouldThrowNotFoundWhenSkillDoesNotExist() {
        when(profileRepository.findByUserIdAndSkillId(10L, 999L)).thenReturn(Optional.empty());
        when(skillRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> learnerProfileService.updateMastery(new MasteryUpdateRequest(
                10L, 999L, EvidenceSourceType.QUIZ, null, true, 3, null, false, false
        )))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    private MasteryUpdateRequest correctRequest() {
        return new MasteryUpdateRequest(
                10L, 1L, EvidenceSourceType.QUIZ, 500L, true, 5, 20, false, false
        );
    }

    private LearnerSkillProfile profile(
            Long userId,
            Skill skill,
            Double masteryScore,
            Double confidenceScore,
            Integer attemptCount,
            Integer correctCount
    ) {
        LearnerSkillProfile profile = new LearnerSkillProfile(userId, skill);
        profile.setId(100L);
        profile.setMasteryScore(masteryScore);
        profile.setConfidenceScore(confidenceScore);
        profile.setAttemptCount(attemptCount);
        profile.setCorrectCount(correctCount);
        profile.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        profile.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return profile;
    }

    private LearnerSkillProfile savedProfile(LearnerSkillProfile profile, Long id) {
        profile.setId(id);
        if (profile.getCreatedAt() == null) {
            profile.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        }
        profile.setUpdatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return profile;
    }

    private SkillEvidence savedEvidence(SkillEvidence evidence, Long id) {
        evidence.setId(id);
        evidence.setCreatedAt(LocalDateTime.parse("2026-07-16T00:00:00"));
        return evidence;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }
}

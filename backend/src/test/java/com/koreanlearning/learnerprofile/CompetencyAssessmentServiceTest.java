package com.koreanlearning.learnerprofile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import com.koreanlearning.learnerprofile.dto.CompetencySkillResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.Recommendation;
import com.koreanlearning.recommendation.RecommendationTargetType;
import com.koreanlearning.recommendation.RecommendationType;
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
    @Mock ErrorEntryRepository errorEntryRepository;
    @Mock RecommendationRepository recommendationRepository;
    CompetencyAssessmentService service;

    @BeforeEach
    void setUp() {
        service = new CompetencyAssessmentService(
                evidenceRepository, skillRepository, learnerProfileService,
                errorEntryRepository, recommendationRepository
        );
    }

    @Test
    void newLearnerHasNullScoresInsteadOfFakeZeroes() {
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());

        CompetencyProfileResponse profile = service.getProfile(10L);

        assertThat(profile.primarySkills()).hasSize(4)
                .allSatisfy(skill -> {
                    assertThat(skill.score()).isNull();
                    assertThat(skill.status()).isEqualTo(SkillAssessmentStatus.NOT_ASSESSED);
                    assertThat(skill.dataStatus()).isEqualTo(SkillDataStatus.NOT_ASSESSED);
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
        assertThat(result.dataStatus()).isEqualTo(SkillDataStatus.INITIAL_DATA);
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

        CompetencySkillResponse result = find(service.getProfile(10L), CompetencySkill.READING);
        assertThat(result.status()).isEqualTo(SkillAssessmentStatus.ASSESSED);
        assertThat(result.dataStatus()).isEqualTo(SkillDataStatus.SUFFICIENT_DATA);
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
    void profileIncludesWeakTopicsAndLearnerFriendlyRecommendations() {
        Skill grammar = skill(4L, "particle_e_eseo", SkillType.GRAMMAR);
        ErrorEntry error = new ErrorEntry(
                10L, grammar, ErrorSourceType.QUIZ, 20L, "학교에 공부해요",
                "학교에서 공부해요", ErrorType.PARTICLE_ERROR, "Phân biệt 에 và 에서", ErrorSeverity.MEDIUM
        );
        error.setStatus(ErrorStatus.NEED_REVIEW);
        error.setSkillTags("[\"GRAMMAR\"]");
        error.setTopicTags("[\"Trợ từ 에/에서\"]");
        Recommendation recommendation = new Recommendation(
                10L, RecommendationType.REVIEW_SKILL, RecommendationTargetType.SKILL,
                grammar.getId(), grammar, 90.0, 80.0, 20.0, 70.0, 30.0, 100.0, 0.0,
                "Bạn thường nhầm trợ từ chỉ địa điểm."
        );
        recommendation.setId(30L);
        when(evidenceRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());
        when(errorEntryRepository.findByUserId(10L)).thenReturn(List.of(error));
        when(recommendationRepository.findByUserIdAndStatusOrderByPriorityScoreDesc(
                10L, com.koreanlearning.recommendation.RecommendationStatus.PENDING
        )).thenReturn(List.of(recommendation));

        CompetencySkillResponse grammarResult = find(service.getProfile(10L), CompetencySkill.GRAMMAR);

        assertThat(grammarResult.score()).isNull();
        assertThat(grammarResult.weakTopics()).containsExactly("Trợ từ 에/에서");
        assertThat(grammarResult.relatedRecommendations()).singleElement()
                .satisfies(item -> {
                    assertThat(item.title()).contains("Ôn lại");
                    assertThat(item.actionPath()).isEqualTo("/review");
                });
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

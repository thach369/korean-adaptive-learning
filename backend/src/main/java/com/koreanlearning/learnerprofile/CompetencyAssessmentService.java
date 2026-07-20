package com.koreanlearning.learnerprofile;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import com.koreanlearning.learnerprofile.dto.CompetencySkillResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.learnerprofile.dto.RelatedSkillRecommendationResponse;
import com.koreanlearning.recommendation.Recommendation;
import com.koreanlearning.recommendation.RecommendationRepository;
import com.koreanlearning.recommendation.RecommendationStatus;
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
    private final ErrorEntryRepository errorEntryRepository;
    private final RecommendationRepository recommendationRepository;

    public CompetencyAssessmentService(
            SkillEvidenceRepository evidenceRepository,
            SkillRepository skillRepository,
            LearnerProfileService learnerProfileService,
            ErrorEntryRepository errorEntryRepository,
            RecommendationRepository recommendationRepository
    ) {
        this.evidenceRepository = evidenceRepository;
        this.skillRepository = skillRepository;
        this.learnerProfileService = learnerProfileService;
        this.errorEntryRepository = errorEntryRepository;
        this.recommendationRepository = recommendationRepository;
    }

    public CompetencyProfileResponse getProfile(Long userId) {
        List<SkillEvidence> evidence = evidenceRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<ErrorEntry> errors = errorEntryRepository.findByUserId(userId).stream()
                .filter(error -> error.getStatus() != ErrorStatus.RESOLVED && error.getStatus() != ErrorStatus.IGNORED)
                .toList();
        List<Recommendation> recommendations = recommendationRepository
                .findByUserIdAndStatusOrderByPriorityScoreDesc(userId, RecommendationStatus.PENDING);
        List<CompetencySkillResponse> all = Arrays.stream(CompetencySkill.values())
                .map(skill -> summarize(skill, evidence, errors, recommendations))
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

    private CompetencySkillResponse summarize(
            CompetencySkill competency,
            List<SkillEvidence> allEvidence,
            List<ErrorEntry> errors,
            List<Recommendation> recommendations
    ) {
        List<String> weakTopics = weakTopics(competency, errors);
        List<RelatedSkillRecommendationResponse> relatedRecommendations = relatedRecommendations(
                competency, recommendations
        );
        if (competency == CompetencySkill.SPEAKING) {
            return new CompetencySkillResponse(
                    competency, competency.displayName(), competency.category(), null,
                    SkillAssessmentStatus.NOT_ASSESSED, 0, 0, null, null,
                    SkillDataStatus.NOT_ASSESSED, SkillDataStatus.NOT_ASSESSED.displayName(),
                    categoryLabel(competency), weakTopics, relatedRecommendations
            );
        }
        List<SkillEvidence> matching = allEvidence.stream()
                .filter(item -> item.getSkill() != null)
                .filter(item -> competency.skillCode().equals(item.getSkill().getCode()))
                .toList();
        if (matching.isEmpty()) {
            return new CompetencySkillResponse(
                    competency, competency.displayName(), competency.category(), null,
                    SkillAssessmentStatus.NOT_ASSESSED, 0, 0, null, null,
                    SkillDataStatus.NOT_ASSESSED, SkillDataStatus.NOT_ASSESSED.displayName(),
                    categoryLabel(competency), weakTopics, relatedRecommendations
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
        SkillDataStatus dataStatus = matching.size() < ASSESSED_EVIDENCE_THRESHOLD
                ? SkillDataStatus.INITIAL_DATA
                : SkillDataStatus.SUFFICIENT_DATA;
        return new CompetencySkillResponse(
                competency, competency.displayName(), competency.category(), score,
                status, matching.size(), correctCount, confidence, lastPracticed,
                dataStatus, dataStatus.displayName(), categoryLabel(competency),
                weakTopics, relatedRecommendations
        );
    }

    private List<String> weakTopics(CompetencySkill competency, List<ErrorEntry> errors) {
        return errors.stream()
                .filter(error -> belongsTo(competency, error))
                .flatMap(error -> {
                    List<String> topics = SkillTagTaxonomy.readJsonStrings(error.getTopicTags());
                    if (!topics.isEmpty()) return topics.stream();
                    return error.getSkill() == null
                            ? java.util.stream.Stream.empty()
                            : java.util.stream.Stream.of(error.getSkill().getNameVi());
                })
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .limit(3)
                .toList();
    }

    private boolean belongsTo(CompetencySkill competency, ErrorEntry error) {
        if (SkillTagTaxonomy.normalize(error.getSkillTags()).contains(competency)) return true;
        return error.getSkill() != null
                && CompetencySkill.fromTag(error.getSkill().getType().name()).orElse(null) == competency;
    }

    private List<RelatedSkillRecommendationResponse> relatedRecommendations(
            CompetencySkill competency,
            List<Recommendation> recommendations
    ) {
        return recommendations.stream()
                .filter(item -> item.getSkill() != null)
                .filter(item -> CompetencySkill.fromTag(item.getSkill().getType().name()).orElse(null) == competency)
                .limit(3)
                .map(item -> new RelatedSkillRecommendationResponse(
                        item.getId(), recommendationTitle(item), item.getReasonText(), actionPath(item)
                ))
                .toList();
    }

    private String recommendationTitle(Recommendation recommendation) {
        return switch (recommendation.getType()) {
            case LEARN_SKILL -> "Học kỹ năng " + recommendation.getSkill().getNameVi();
            case REVIEW_SKILL -> "Ôn lại " + recommendation.getSkill().getNameVi();
            case PRACTICE_ERROR -> "Luyện lỗi liên quan";
            case TAKE_QUIZ -> "Làm bài luyện thích nghi";
            case STUDY_LESSON -> "Học bài được đề xuất";
        };
    }

    private String actionPath(Recommendation recommendation) {
        return switch (recommendation.getTargetType()) {
            case LESSON -> recommendation.getTargetId() == null ? "/roadmap" : "/lessons/" + recommendation.getTargetId();
            case ERROR_ENTRY -> "/errors";
            case QUIZ, QUESTION, SKILL -> "/review";
        };
    }

    private String categoryLabel(CompetencySkill competency) {
        return "PRIMARY".equals(competency.category()) ? "Kỹ năng chính" : "Năng lực nền tảng";
    }

    private double weight(SkillEvidence evidence) {
        return evidence.getEvidenceWeight() == null ? 1.0 : evidence.getEvidenceWeight();
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}

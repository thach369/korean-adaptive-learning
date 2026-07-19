package com.koreanlearning.roadmap;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.roadmap.dto.*;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoadmapQuestionService {
    private final RoadmapService roadmapService;
    private final RoadmapQuestionRepository questionRepository;
    private final RoadmapQuestionAttemptRepository attemptRepository;
    private final MiniTestResultRepository resultRepository;
    private final UserAccountRepository userRepository;
    private final ObjectMapper objectMapper;
    private final RoadmapAdaptiveIntegrationService adaptiveIntegrationService;
    private final CompetencyAssessmentService competencyAssessmentService;

    public RoadmapQuestionService(RoadmapService roadmapService, RoadmapQuestionRepository questionRepository,
            RoadmapQuestionAttemptRepository attemptRepository, MiniTestResultRepository resultRepository,
            UserAccountRepository userRepository, ObjectMapper objectMapper,
            RoadmapAdaptiveIntegrationService adaptiveIntegrationService,
            CompetencyAssessmentService competencyAssessmentService) {
        this.roadmapService = roadmapService; this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository; this.resultRepository = resultRepository;
        this.userRepository = userRepository; this.objectMapper = objectMapper;
        this.adaptiveIntegrationService = adaptiveIntegrationService;
        this.competencyAssessmentService = competencyAssessmentService;
    }

    public List<RoadmapQuestionResponse> getQuestions(Long userId, int dayNumber) {
        RoadmapDayResponse day = roadmapService.getDay(userId, dayNumber);
        RoadmapPlan plan = roadmapService.requirePlan(userId);
        List<RoadmapQuestion> questions;
        if (dayNumber == 6) {
            Map<Long, RoadmapQuestion> uniqueWrong = new LinkedHashMap<>();
            attemptRepository.findByUserIdAndRoadmapPlanIdAndCorrectFalseOrderByAttemptedAtDesc(userId, plan.getId())
                    .forEach(attempt -> {
                        RoadmapQuestion question = attempt.getQuestion();
                        if (question.getRoadmapDayTemplate().getDayNumber() <= 5) uniqueWrong.putIfAbsent(question.getId(), question);
                    });
            questions = new ArrayList<>(uniqueWrong.values().stream().limit(5).toList());
            if (questions.size() < 5) {
                questionRepository.findByRoadmapDayTemplateIdAndActiveTrueOrderByOrderIndexAsc(day.id()).stream()
                        .filter(question -> !uniqueWrong.containsKey(question.getId()))
                        .limit(5 - questions.size()).forEach(questions::add);
            }
        } else {
            questions = questionRepository.findByRoadmapDayTemplateIdAndActiveTrueOrderByOrderIndexAsc(day.id());
        }
        return questions.stream().map(this::toQuestionResponse).toList();
    }

    @Transactional
    public RoadmapAnswerFeedback answer(Long userId, int dayNumber, SubmitRoadmapAnswerRequest request) {
        if (dayNumber == 7) throw new BadRequestException("Mini Test chỉ được chấm sau khi nộp toàn bộ bài.");
        roadmapService.getDay(userId, dayNumber);
        RoadmapQuestion question = findQuestion(request.questionId());
        requireQuestionInDay(question, dayNumber);
        boolean correct = sameAnswer(request.selectedAnswer(), question.getCorrectAnswer());
        attemptRepository.save(new RoadmapQuestionAttempt(findUser(userId), roadmapService.requirePlan(userId), question,
                request.selectedAnswer().trim(), correct));
        recordCompetencyEvidence(userId, question, correct);
        if (!correct) adaptiveIntegrationService.recordWrongAnswer(userId, question, request.selectedAnswer());
        return feedback(question, request.selectedAnswer(), correct);
    }

    @Transactional
    public MiniTestResultResponse submitMiniTest(Long userId, SubmitMiniTestRequest request) {
        RoadmapDayResponse day = roadmapService.getDay(userId, 7);
        RoadmapPlan plan = roadmapService.requirePlan(userId);
        if (resultRepository.findByRoadmapPlanId(plan.getId()).isPresent())
            throw new BadRequestException("Mini Test đã được nộp trước đó.");
        List<RoadmapQuestion> questions = questionRepository.findByRoadmapDayTemplateIdAndActiveTrueOrderByOrderIndexAsc(day.id());
        Map<Long, String> answers = request.answers().stream().collect(Collectors.toMap(
                SubmitRoadmapAnswerRequest::questionId, SubmitRoadmapAnswerRequest::selectedAnswer,
                (first, duplicate) -> { throw new BadRequestException("Mỗi câu hỏi chỉ được gửi một đáp án."); }));
        if (answers.size() != questions.size() || questions.stream().anyMatch(question -> !answers.containsKey(question.getId())))
            throw new BadRequestException("Bạn cần trả lời đầy đủ " + questions.size() + " câu trước khi nộp bài.");

        UserAccount user = findUser(userId);
        List<RoadmapAnswerFeedback> feedback = new ArrayList<>();
        int listeningCorrect = 0, listeningTotal = 0, readingCorrect = 0, readingTotal = 0;
        for (RoadmapQuestion question : questions) {
            String selected = answers.get(question.getId());
            boolean correct = sameAnswer(selected, question.getCorrectAnswer());
            attemptRepository.save(new RoadmapQuestionAttempt(user, plan, question, selected.trim(), correct));
            recordCompetencyEvidence(userId, question, correct);
            if (!correct) adaptiveIntegrationService.recordWrongAnswer(userId, question, selected);
            feedback.add(feedback(question, selected, correct));
            if (question.getSection() == RoadmapQuestionSection.LISTENING) { listeningTotal++; if (correct) listeningCorrect++; }
            else { readingTotal++; if (correct) readingCorrect++; }
        }
        MiniTestResult saved = resultRepository.save(new MiniTestResult(user, plan, listeningCorrect, listeningTotal, readingCorrect, readingTotal));
        roadmapService.completeDay(userId, 7, new CompleteRoadmapDayRequest(request.studiedMinutes()));
        adaptiveIntegrationService.refreshRecommendations(userId);
        return toMiniTestResponse(saved, feedback);
    }

    public MiniTestResultResponse getMiniTestResult(Long userId) {
        RoadmapPlan plan = roadmapService.requirePlan(userId);
        MiniTestResult result = resultRepository.findByRoadmapPlanId(plan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa hoàn thành Mini Test."));
        return toMiniTestResponse(result, List.of());
    }

    private RoadmapQuestionResponse toQuestionResponse(RoadmapQuestion question) {
        return new RoadmapQuestionResponse(question.getId(), question.getType(), question.getSection(), question.getSkill(),
                question.getQuestionText(), question.getContextText(), question.getAudioText(), parseOptions(question.getOptionsJson()),
                question.getTags() == null || question.getTags().isBlank() ? List.of() : List.of(question.getTags().split(",")),
                skillTags(question), question.getDifficulty());
    }
    private void recordCompetencyEvidence(Long userId, RoadmapQuestion question, boolean correct) {
        for (SkillTagResponse tag : skillTags(question)) {
            CompetencySkill.fromTag(tag.skill()).ifPresent(skill -> competencyAssessmentService.recordEvidence(
                    userId, skill, EvidenceSourceType.ROADMAP, question.getId(), correct,
                    question.getDifficulty() == null ? 1 : question.getDifficulty(), tag.weight()
            ));
        }
    }
    private List<SkillTagResponse> skillTags(RoadmapQuestion question) {
        String json = question.getSkillTags();
        if (json != null && !json.isBlank()) {
            try {
                return objectMapper.readValue(json, new TypeReference<List<SkillTagResponse>>() {});
            } catch (Exception exception) {
                throw new BadRequestException("Dữ liệu skillTags của câu hỏi không hợp lệ.");
            }
        }
        String fallback = question.getSection() == RoadmapQuestionSection.LISTENING ? "listening" : "reading";
        return List.of(new SkillTagResponse(fallback, 1.0));
    }
    private List<String> parseOptions(String json) {
        try { return objectMapper.readValue(json, new TypeReference<>() {}); }
        catch (Exception exception) { throw new BadRequestException("Dữ liệu lựa chọn của câu hỏi không hợp lệ."); }
    }
    private MiniTestResultResponse toMiniTestResponse(MiniTestResult result, List<RoadmapAnswerFeedback> answers) {
        double listeningRate = result.getListeningTotal() == 0 ? 0 : result.getListeningCorrect() * 100.0 / result.getListeningTotal();
        double readingRate = result.getReadingTotal() == 0 ? 0 : result.getReadingCorrect() * 100.0 / result.getReadingTotal();
        List<String> strengths = new ArrayList<>(), weak = new ArrayList<>();
        (listeningRate >= 60 ? strengths : weak).add("Nghe hiểu");
        (readingRate >= 60 ? strengths : weak).add("Đọc hiểu");
        return new MiniTestResultResponse(result.getId(), result.getListeningCorrect(), result.getListeningTotal(),
                result.getReadingCorrect(), result.getReadingTotal(), result.getTotalCorrect(), result.getTotalQuestions(),
                result.getAccuracy(), result.getSubmittedAt(), strengths, weak, answers);
    }
    private RoadmapAnswerFeedback feedback(RoadmapQuestion question, String selected, boolean correct) {
        return new RoadmapAnswerFeedback(question.getId(), selected, correct, question.getCorrectAnswer(),
                question.getExplanation(), question.getSkill(), question.getType().name());
    }
    private RoadmapQuestion findQuestion(Long id) { return questionRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi " + id + ".")); }
    private UserAccount findUser(Long id) { return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng " + id + ".")); }
    private void requireQuestionInDay(RoadmapQuestion question, int day) {
        int sourceDay = question.getRoadmapDayTemplate().getDayNumber();
        boolean belongsToReview = day == 6 && sourceDay <= 6;
        if (sourceDay != day && !belongsToReview)
            throw new BadRequestException("Câu hỏi không thuộc ngày đang học.");
    }
    private boolean sameAnswer(String selected, String correct) { return selected.trim().equalsIgnoreCase(correct.trim()); }
}

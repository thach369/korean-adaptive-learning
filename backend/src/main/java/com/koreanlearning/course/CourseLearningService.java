package com.koreanlearning.course;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ForbiddenException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.course.dto.ChapterRoadmapResponse;
import com.koreanlearning.course.dto.CompleteLessonRequest;
import com.koreanlearning.course.dto.LearningLevelResponse;
import com.koreanlearning.course.dto.LessonDetailResponse;
import com.koreanlearning.course.dto.LessonProgressResponse;
import com.koreanlearning.course.dto.LessonRoadmapItemResponse;
import com.koreanlearning.course.dto.LessonStepProgressResponse;
import com.koreanlearning.course.dto.LessonStepResponse;
import com.koreanlearning.course.dto.RoadmapResponse;
import com.koreanlearning.course.dto.SelectLearningLevelRequest;
import com.koreanlearning.course.dto.UpdateLessonProgressRequest;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.goal.LearningGoal;
import com.koreanlearning.goal.LearningGoalRepository;
import com.koreanlearning.goal.TopikLevel;
import com.koreanlearning.lesson.Lesson;
import com.koreanlearning.lesson.LessonRepository;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.EvidenceSourceType;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CourseLearningService {

    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final LessonRepository lessonRepository;
    private final UserLearningPreferenceRepository preferenceRepository;
    private final UserLessonProgressRepository progressRepository;
    private final UserAccountRepository userAccountRepository;
    private final LearningGoalRepository learningGoalRepository;
    private final LessonStepRepository lessonStepRepository;
    private final UserLessonStepProgressRepository stepProgressRepository;
    private final ObjectMapper objectMapper;
    private final CompetencyAssessmentService competencyAssessmentService;
    private final ErrorNotebookService errorNotebookService;
    private final SkillRepository skillRepository;

    public CourseLearningService(
            CourseRepository courseRepository,
            ChapterRepository chapterRepository,
            LessonRepository lessonRepository,
            UserLearningPreferenceRepository preferenceRepository,
            UserLessonProgressRepository progressRepository,
            UserAccountRepository userAccountRepository,
            LearningGoalRepository learningGoalRepository,
            LessonStepRepository lessonStepRepository,
            UserLessonStepProgressRepository stepProgressRepository,
            ObjectMapper objectMapper,
            CompetencyAssessmentService competencyAssessmentService,
            ErrorNotebookService errorNotebookService,
            SkillRepository skillRepository
    ) {
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.lessonRepository = lessonRepository;
        this.preferenceRepository = preferenceRepository;
        this.progressRepository = progressRepository;
        this.userAccountRepository = userAccountRepository;
        this.learningGoalRepository = learningGoalRepository;
        this.lessonStepRepository = lessonStepRepository;
        this.stepProgressRepository = stepProgressRepository;
        this.objectMapper = objectMapper;
        this.competencyAssessmentService = competencyAssessmentService;
        this.errorNotebookService = errorNotebookService;
        this.skillRepository = skillRepository;
    }

    public LearningLevelResponse getSelectedLevel(Long userId) {
        return preferenceRepository.findByUserId(userId)
                .map(preference -> levelResponse(preference.getSelectedTopikLevel()))
                .orElseGet(() -> new LearningLevelResponse(false, null, null));
    }

    @Transactional
    public LearningLevelResponse selectLevel(Long userId, SelectLearningLevelRequest request) {
        if (request.topikLevel() != TopikLevel.TOPIK_1) {
            throw new BadRequestException("Trình độ này đang được phát triển. MVP hiện chỉ hỗ trợ TOPIK 1.");
        }
        UserAccount user = findUser(userId);
        UserLearningPreference preference = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> new UserLearningPreference(user, request.topikLevel()));
        preference.setSelectedTopikLevel(request.topikLevel());
        preferenceRepository.save(preference);
        return levelResponse(request.topikLevel());
    }

    public RoadmapResponse getRoadmap(Long userId) {
        TopikLevel selectedLevel = requireSelectedLevel(userId);
        Course course = courseRepository.findByTopikLevelAndActiveTrue(selectedLevel)
                .orElseThrow(() -> new ResourceNotFoundException("Chưa có lộ trình cho trình độ đã chọn."));
        List<Chapter> chapters = chapterRepository.findByCourseIdAndActiveTrueOrderByOrderIndexAsc(course.getId());
        Map<Long, UserLessonProgress> progressByLesson = progressMap(userId, course.getId());
        List<ChapterRoadmapResponse> chapterResponses = new ArrayList<>();
        List<LessonRoadmapItemResponse> allLessons = new ArrayList<>();

        for (Chapter chapter : chapters) {
            List<LessonRoadmapItemResponse> lessons = lessonRepository
                    .findByChapterIdAndActiveTrueOrderByOrderIndexAsc(chapter.getId())
                    .stream()
                    .map(lesson -> toRoadmapLesson(userId, lesson, progressByLesson))
                    .toList();
            allLessons.addAll(lessons);
            chapterResponses.add(new ChapterRoadmapResponse(
                    chapter.getId(), chapter.getCode(), chapter.getTitle(), chapter.getDescription(),
                    chapter.getOrderIndex(), chapter.getAccessType(), lessons
            ));
        }

        int totalLessons = allLessons.size();
        int completedLessons = (int) allLessons.stream()
                .filter(item -> item.status() == LessonRoadmapStatus.COMPLETED)
                .count();
        double progressPercent = totalLessons == 0 ? 0.0 : completedLessons * 100.0 / totalLessons;
        Long continueLessonId = allLessons.stream()
                .filter(item -> item.status() == LessonRoadmapStatus.IN_PROGRESS)
                .map(LessonRoadmapItemResponse::id)
                .findFirst()
                .orElseGet(() -> allLessons.stream()
                        .filter(item -> item.status() == LessonRoadmapStatus.AVAILABLE)
                        .map(LessonRoadmapItemResponse::id)
                        .findFirst()
                        .orElse(null));
        LearningGoal goal = learningGoalRepository.findByUserIdAndActiveTrue(userId).orElse(null);

        return new RoadmapResponse(
                course.getId(), course.getCode(), course.getTitle(), course.getDescription(), selectedLevel,
                goal == null ? null : goal.getGoalType(),
                goal == null ? null : goal.getDailyStudyMinutes(),
                completedLessons, totalLessons, progressPercent, continueLessonId, chapterResponses
        );
    }

    public LessonDetailResponse getLesson(Long userId, Long lessonId) {
        Lesson lesson = findAccessibleLesson(userId, lessonId);
        LessonProgressResponse progress = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .map(this::toProgressResponse)
                .orElse(null);
        return new LessonDetailResponse(
                lesson.getId(), lesson.getCode(), lesson.getTitle(), lesson.getDescription(), lesson.getContent(),
                lesson.getEstimatedMinutes(), lesson.getLessonKind(), progress,
                lessonStepRepository.findByLessonIdOrderByOrderIndexAsc(lessonId).stream()
                        .map(this::toStepResponse)
                        .toList()
        );
    }

    @Transactional
    public LessonProgressResponse startLesson(Long userId, Long lessonId) {
        rejectDevelopingLesson(userId, lessonId);
        Lesson lesson = findAccessibleLesson(userId, lessonId);
        UserLessonProgress progress = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> progressRepository.save(new UserLessonProgress(findUser(userId), lesson)));
        return toProgressResponse(progress);
    }

    @Transactional
    public LessonProgressResponse updateProgress(
            Long userId,
            Long lessonId,
            UpdateLessonProgressRequest request
    ) {
        validateScore(request.correctAnswers(), request.totalQuestions());
        Lesson lesson = findAccessibleLesson(userId, lessonId);
        List<LessonStep> steps = lessonStepRepository.findByLessonIdOrderByOrderIndexAsc(lessonId);
        if (!steps.isEmpty() && request.currentStep() >= steps.size()) {
            throw new BadRequestException("Bước bài học không hợp lệ.");
        }
        UserLessonProgress progress = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new UserLessonProgress(findUser(userId), lesson));
        if (progress.getStatus() == LessonProgressStatus.COMPLETED) {
            throw new BadRequestException("Bài học đã hoàn thành, không thể cập nhật tiến độ đang học.");
        }
        validateStepTransition(progress, steps, request);
        progress.update(request.currentStep(), request.correctAnswers(), request.totalQuestions());
        UserLessonProgress savedProgress = progressRepository.save(progress);
        saveStepResponse(savedProgress, lessonId, request);
        return toProgressResponse(savedProgress);
    }

    @Transactional
    public LessonProgressResponse completeLesson(
            Long userId,
            Long lessonId,
            CompleteLessonRequest request
    ) {
        validateScore(request.correctAnswers(), request.totalQuestions());
        Lesson lesson = findAccessibleLesson(userId, lessonId);
        UserLessonProgress progress = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new UserLessonProgress(findUser(userId), lesson));
        long requiredStepCount = lessonStepRepository.countByLessonIdAndRequiredTrue(lessonId);
        if (requiredStepCount > 0) {
            if (progress.getId() == null) {
                throw new BadRequestException("Bạn cần hoàn thành các hoạt động bắt buộc trước khi kết thúc bài học.");
            }
            long completedRequiredSteps = stepProgressRepository
                    .countByLessonProgressIdAndCompletedTrueAndLessonStepRequiredTrue(progress.getId());
            if (completedRequiredSteps < requiredStepCount) {
                throw new BadRequestException("Bạn cần hoàn thành các hoạt động bắt buộc trước khi kết thúc bài học.");
            }
        }
        int finalStep = Math.max(0, lessonStepRepository.findByLessonIdOrderByOrderIndexAsc(lessonId).size() - 1);
        progress.complete(finalStep, request.correctAnswers(), request.totalQuestions());
        return toProgressResponse(progressRepository.save(progress));
    }

    private Lesson findAccessibleLesson(Long userId, Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học " + lessonId + "."));
        if (lesson.getChapter() == null || lesson.getChapter().getCourse() == null) {
            throw new ResourceNotFoundException("Bài học không thuộc lộ trình TOPIK hiện tại.");
        }
        TopikLevel selectedLevel = requireSelectedLevel(userId);
        if (lesson.getChapter().getCourse().getTopikLevel() != selectedLevel) {
            throw new ForbiddenException("Bài học không thuộc trình độ bạn đã chọn.");
        }
        if (lesson.getAccessType() == LessonAccessType.PREMIUM) {
            throw new ForbiddenException("Bài học Premium chưa được mở khóa trong bản demo.");
        }
        if (!prerequisiteCompleted(userId, lesson)) {
            throw new ForbiddenException("Bạn cần hoàn thành bài học trước đó trước khi mở bài này.");
        }
        return lesson;
    }

    private void rejectDevelopingLesson(Long userId, Long lessonId) {
        if (lessonStepRepository.countByLessonId(lessonId) > 0) {
            return;
        }
        Lesson lesson = lessonRepository.findById(lessonId)
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học " + lessonId + "."));
        if (lesson.getChapter() == null || lesson.getChapter().getCourse() == null) {
            throw new ResourceNotFoundException("Bài học không thuộc lộ trình TOPIK hiện tại.");
        }
        if (lesson.getChapter().getCourse().getTopikLevel() != requireSelectedLevel(userId)) {
            throw new ForbiddenException("Bài học không thuộc trình độ bạn đã chọn.");
        }
        throw new BadRequestException("Nội dung bài học đang được phát triển.");
    }

    private LessonRoadmapItemResponse toRoadmapLesson(
            Long userId,
            Lesson lesson,
            Map<Long, UserLessonProgress> progressByLesson
    ) {
        UserLessonProgress progress = progressByLesson.get(lesson.getId());
        long stepCount = lessonStepRepository.countByLessonId(lesson.getId());
        LessonRoadmapStatus status;
        String label;
        String lockReason = null;
        if (stepCount == 0) {
            status = LessonRoadmapStatus.DEVELOPING;
            label = "Đang phát triển";
            lockReason = "Nội dung bài học đang được hoàn thiện.";
        } else if (lesson.getAccessType() == LessonAccessType.PREMIUM) {
            status = LessonRoadmapStatus.LOCKED_PREMIUM;
            label = "Premium";
            lockReason = "Mở khóa Premium để học bài này.";
        } else if (!prerequisiteCompleted(userId, lesson)) {
            status = LessonRoadmapStatus.LOCKED_PREREQUISITE;
            label = "Cần hoàn thành bài trước";
            lockReason = "Hoàn thành bài học trước đó để mở khóa.";
        } else if (progress != null && progress.getStatus() == LessonProgressStatus.COMPLETED) {
            status = LessonRoadmapStatus.COMPLETED;
            label = "Đã hoàn thành";
        } else if (progress != null) {
            status = LessonRoadmapStatus.IN_PROGRESS;
            label = "Đang học";
        } else {
            status = LessonRoadmapStatus.AVAILABLE;
            label = "Sẵn sàng";
        }
        return new LessonRoadmapItemResponse(
                lesson.getId(), lesson.getCode(), lesson.getTitle(), lesson.getDescription(), lesson.getOrderIndex(),
                lesson.getEstimatedMinutes(), lesson.getLessonKind(), lesson.getAccessType(), status, label,
                lockReason, progress == null ? 0 : progress.getCurrentStep(), stepCount
        );
    }

    private boolean prerequisiteCompleted(Long userId, Lesson lesson) {
        Lesson prerequisite = lesson.getPrerequisiteLesson();
        return prerequisite == null || progressRepository.existsByUserIdAndLessonIdAndStatus(
                userId, prerequisite.getId(), LessonProgressStatus.COMPLETED
        );
    }

    private Map<Long, UserLessonProgress> progressMap(Long userId, Long courseId) {
        Map<Long, UserLessonProgress> result = new HashMap<>();
        progressRepository.findByUserIdAndLesson_Chapter_Course_Id(userId, courseId).stream()
                .sorted(Comparator.comparing(UserLessonProgress::getId, Comparator.nullsLast(Long::compareTo)))
                .forEach(progress -> result.put(progress.getLesson().getId(), progress));
        return result;
    }

    private LessonProgressResponse toProgressResponse(UserLessonProgress progress) {
        int total = progress.getTotalQuestions() == null ? 0 : progress.getTotalQuestions();
        int correct = progress.getCorrectAnswers() == null ? 0 : progress.getCorrectAnswers();
        double accuracy = total == 0 ? 0.0 : correct * 100.0 / total;
        return new LessonProgressResponse(
                progress.getId(), progress.getLesson().getId(), progress.getStatus(), progress.getCurrentStep(),
                correct, total, accuracy, progress.getStartedAt(), progress.getCompletedAt(), progress.getUpdatedAt(),
                progress.getId() == null ? List.of() : stepProgressRepository
                        .findByLessonProgressIdOrderByLessonStepOrderIndexAsc(progress.getId()).stream()
                        .map(this::toStepProgressResponse)
                        .toList()
        );
    }

    private void saveStepResponse(
            UserLessonProgress progress,
            Long lessonId,
            UpdateLessonProgressRequest request
    ) {
        if (request.lessonStepId() == null) return;
        LessonStep step = lessonStepRepository.findByIdAndLessonId(request.lessonStepId(), lessonId)
                .orElseThrow(() -> new BadRequestException("Bước bài học không thuộc bài đang học."));
        int stepCorrect = request.stepCorrectAnswers() == null ? 0 : request.stepCorrectAnswers();
        int stepTotal = request.stepTotalQuestions() == null ? 0 : request.stepTotalQuestions();
        validateScore(stepCorrect, stepTotal);
        String responseJson = normalizeJson(request.responseJson());
        UserLessonStepProgress stepProgress = stepProgressRepository
                .findByLessonProgressIdAndLessonStepId(progress.getId(), step.getId())
                .orElseGet(() -> new UserLessonStepProgress(progress, step));
        boolean alreadyCompleted = Boolean.TRUE.equals(stepProgress.getCompleted());
        stepProgress.saveResponse(responseJson, Boolean.TRUE.equals(request.stepCompleted()), stepCorrect, stepTotal);
        stepProgressRepository.save(stepProgress);
        if (!alreadyCompleted && Boolean.TRUE.equals(request.stepCompleted())) {
            recordStepEvidence(progress.getUser().getId(), step, readJson(responseJson));
        }
    }

    private void recordStepEvidence(Long userId, LessonStep step, JsonNode response) {
        if (step.getType() == LessonStepType.SPEAKING_PRACTICE
                || step.getType() == LessonStepType.INTRO
                || step.getType() == LessonStepType.VOCABULARY
                || step.getType() == LessonStepType.SUMMARY) {
            return;
        }
        JsonNode content = readJson(step.getContentJson());
        if (step.getType() == LessonStepType.GRAMMAR) {
            JsonNode question = content.path("quickCheck");
            JsonNode tags = readJson(step.getSkillTags());
            String selected = response.path("answer").asText("");
            String correctAnswer = question.path("correctAnswer").asText("");
            boolean correct = sameText(selected, correctAnswer);
            recordForTags(userId, step.getId(), tags, correct, 1);
            if (!correct) recordLessonError(userId, step, tags, selected, correctAnswer, question);
            return;
        }
        if (step.getType() == LessonStepType.WRITING) {
            String text = response.path("text").asText("").trim();
            boolean correct = text.length() >= content.path("minimumLength").asInt(1)
                    && containsAll(text, content.path("requiredTokens"))
                    && containsAny(text, content.path("endingTokens"));
            recordForTags(userId, step.getId(), readJson(step.getSkillTags()), correct, 1);
            return;
        }
        JsonNode answers = response.path("answers");
        for (JsonNode question : content.path("questions")) {
            String selected = answers.path(question.path("id").asText()).asText("").trim();
            boolean correct = acceptedAnswer(selected, question);
            JsonNode tags = question.has("skillTags") ? question.path("skillTags") : readJson(step.getSkillTags());
            recordForTags(userId, step.getId(), tags, correct, 1);
            if (!correct) recordLessonError(userId, step, tags, selected, correctAnswer(question), question);
        }
    }

    private void recordLessonError(
            Long userId,
            LessonStep step,
            JsonNode tags,
            String selected,
            String correctAnswer,
            JsonNode question
    ) {
        errorNotebookService.recordError(new CreateErrorEntryRequest(
                userId,
                firstSkillId(tags),
                ErrorSourceType.LESSON,
                step.getLesson().getId(),
                selected == null || selected.isBlank() ? "Chưa trả lời" : selected,
                correctAnswer,
                lessonErrorType(step.getType(), tags),
                question.path("explanation").asText("Hãy xem lại kiến thức trong bài học liên quan."),
                ErrorSeverity.MEDIUM,
                step.getLesson().getId(),
                step.getId(),
                tags.toString(),
                lessonTopicTags(step, question)
        ));
    }

    private String lessonTopicTags(LessonStep step, JsonNode question) {
        if (question.path("topicTags").isArray()) {
            return question.path("topicTags").toString();
        }
        return objectMapper.createArrayNode().add(step.getCode()).toString();
    }

    private Long firstSkillId(JsonNode tags) {
        for (JsonNode tag : tags) {
            var competency = CompetencySkill.fromTag(tag.path("skill").asText());
            if (competency.isPresent()) {
                var skill = skillRepository.findByCode(competency.get().skillCode());
                if (skill.isPresent()) return skill.get().getId();
            }
        }
        return null;
    }

    private ErrorType lessonErrorType(LessonStepType stepType, JsonNode tags) {
        if (stepType == LessonStepType.LISTENING) return ErrorType.LISTENING_ERROR;
        if (stepType == LessonStepType.READING) return ErrorType.READING_ERROR;
        for (JsonNode tag : tags) {
            String skill = tag.path("skill").asText("");
            if ("grammar".equalsIgnoreCase(skill)) return ErrorType.GRAMMAR_ERROR;
            if ("vocabulary".equalsIgnoreCase(skill)) return ErrorType.VOCABULARY_ERROR;
        }
        return ErrorType.UNKNOWN;
    }

    private String correctAnswer(JsonNode question) {
        if (question.path("acceptedAnswers").isArray() && !question.path("acceptedAnswers").isEmpty()) {
            return question.path("acceptedAnswers").get(0).asText();
        }
        return question.path("correctAnswer").asText();
    }

    private void recordForTags(Long userId, Long sourceId, JsonNode tags, boolean correct, int difficulty) {
        for (JsonNode tag : tags) {
            CompetencySkill.fromTag(tag.path("skill").asText()).ifPresent(skill ->
                    competencyAssessmentService.recordEvidence(
                            userId, skill, EvidenceSourceType.LESSON, sourceId, correct,
                            difficulty, tag.path("weight").asDouble(1.0)
                    ));
        }
    }

    private boolean acceptedAnswer(String selected, JsonNode question) {
        if (question.has("acceptedAnswers")) {
            for (JsonNode accepted : question.path("acceptedAnswers")) {
                if (sameText(selected, accepted.asText())) return true;
            }
            return false;
        }
        return sameText(selected, question.path("correctAnswer").asText());
    }

    private boolean containsAll(String text, JsonNode tokens) {
        for (JsonNode token : tokens) if (!text.contains(token.asText())) return false;
        return true;
    }

    private boolean containsAny(String text, JsonNode tokens) {
        if (!tokens.isArray() || tokens.isEmpty()) return true;
        for (JsonNode token : tokens) if (text.contains(token.asText())) return true;
        return false;
    }

    private boolean sameText(String first, String second) {
        return first.trim().equalsIgnoreCase(second.trim());
    }

    private void validateStepTransition(
            UserLessonProgress progress,
            List<LessonStep> steps,
            UpdateLessonProgressRequest request
    ) {
        if (steps.isEmpty()) return;
        int currentStep = Math.min(progress.getCurrentStep(), steps.size() - 1);
        if (request.currentStep() > currentStep + 1) {
            throw new BadRequestException("Không thể bỏ qua bước học bắt buộc.");
        }
        if (request.currentStep() == currentStep + 1) {
            LessonStep stepBeingCompleted = steps.get(currentStep);
            if (Boolean.TRUE.equals(stepBeingCompleted.getRequired())
                    && (!stepBeingCompleted.getId().equals(request.lessonStepId())
                    || !Boolean.TRUE.equals(request.stepCompleted()))) {
                throw new BadRequestException("Hãy hoàn thành hoạt động hiện tại trước khi tiếp tục.");
            }
        }
    }

    private LessonStepResponse toStepResponse(LessonStep step) {
        return new LessonStepResponse(
                step.getId(), step.getCode(), step.getType(), step.getTitle(), step.getOrderIndex(),
                step.getRequired(), readJson(step.getSkillTags()), readJson(step.getContentJson())
        );
    }

    private LessonStepProgressResponse toStepProgressResponse(UserLessonStepProgress progress) {
        return new LessonStepProgressResponse(
                progress.getId(), progress.getLessonStep().getId(), progress.getCompleted(),
                progress.getCorrectAnswers(), progress.getTotalQuestions(), readJson(progress.getResponseJson()),
                progress.getStartedAt(), progress.getCompletedAt(), progress.getUpdatedAt()
        );
    }

    private String normalizeJson(String value) {
        if (value == null || value.isBlank()) return "{}";
        try {
            return objectMapper.writeValueAsString(objectMapper.readTree(value));
        } catch (Exception exception) {
            throw new BadRequestException("Dữ liệu trả lời của bước học không hợp lệ.");
        }
    }

    private JsonNode readJson(String value) {
        try {
            return objectMapper.readTree(value == null || value.isBlank() ? "{}" : value);
        } catch (Exception exception) {
            throw new BadRequestException("Dữ liệu nội dung bài học không hợp lệ.");
        }
    }

    private TopikLevel requireSelectedLevel(Long userId) {
        return preferenceRepository.findByUserId(userId)
                .map(UserLearningPreference::getSelectedTopikLevel)
                .orElseThrow(() -> new BadRequestException("Bạn cần chọn trình độ trước khi xem lộ trình."));
    }

    private UserAccount findUser(Long userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng " + userId + "."));
    }

    private void validateScore(Integer correctAnswers, Integer totalQuestions) {
        if (correctAnswers > totalQuestions) {
            throw new BadRequestException("Số câu đúng không thể lớn hơn tổng số câu hỏi.");
        }
    }

    private LearningLevelResponse levelResponse(TopikLevel level) {
        return new LearningLevelResponse(true, level, level == TopikLevel.TOPIK_1 ? "TOPIK I – Cấp 1" : level.name());
    }
}

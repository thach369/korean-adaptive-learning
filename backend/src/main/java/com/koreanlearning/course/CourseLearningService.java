package com.koreanlearning.course;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ForbiddenException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.course.dto.ChapterRoadmapResponse;
import com.koreanlearning.course.dto.CompleteLessonRequest;
import com.koreanlearning.course.dto.LearningLevelResponse;
import com.koreanlearning.course.dto.LessonDetailResponse;
import com.koreanlearning.course.dto.LessonProgressResponse;
import com.koreanlearning.course.dto.LessonRoadmapItemResponse;
import com.koreanlearning.course.dto.RoadmapResponse;
import com.koreanlearning.course.dto.SelectLearningLevelRequest;
import com.koreanlearning.course.dto.UpdateLessonProgressRequest;
import com.koreanlearning.goal.LearningGoal;
import com.koreanlearning.goal.LearningGoalRepository;
import com.koreanlearning.goal.TopikLevel;
import com.koreanlearning.lesson.Lesson;
import com.koreanlearning.lesson.LessonRepository;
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

    public CourseLearningService(
            CourseRepository courseRepository,
            ChapterRepository chapterRepository,
            LessonRepository lessonRepository,
            UserLearningPreferenceRepository preferenceRepository,
            UserLessonProgressRepository progressRepository,
            UserAccountRepository userAccountRepository,
            LearningGoalRepository learningGoalRepository
    ) {
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.lessonRepository = lessonRepository;
        this.preferenceRepository = preferenceRepository;
        this.progressRepository = progressRepository;
        this.userAccountRepository = userAccountRepository;
        this.learningGoalRepository = learningGoalRepository;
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
                lesson.getEstimatedMinutes(), lesson.getLessonKind(), progress
        );
    }

    @Transactional
    public LessonProgressResponse startLesson(Long userId, Long lessonId) {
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
        UserLessonProgress progress = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new UserLessonProgress(findUser(userId), lesson));
        if (progress.getStatus() == LessonProgressStatus.COMPLETED) {
            throw new BadRequestException("Bài học đã hoàn thành, không thể cập nhật tiến độ đang học.");
        }
        progress.update(request.currentStep(), request.correctAnswers(), request.totalQuestions());
        return toProgressResponse(progressRepository.save(progress));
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
        progress.complete(request.correctAnswers(), request.totalQuestions());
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

    private LessonRoadmapItemResponse toRoadmapLesson(
            Long userId,
            Lesson lesson,
            Map<Long, UserLessonProgress> progressByLesson
    ) {
        UserLessonProgress progress = progressByLesson.get(lesson.getId());
        LessonRoadmapStatus status;
        String label;
        String lockReason = null;
        if (lesson.getAccessType() == LessonAccessType.PREMIUM) {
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
            label = "Có thể học";
        }
        return new LessonRoadmapItemResponse(
                lesson.getId(), lesson.getCode(), lesson.getTitle(), lesson.getDescription(), lesson.getOrderIndex(),
                lesson.getEstimatedMinutes(), lesson.getLessonKind(), lesson.getAccessType(), status, label,
                lockReason, progress == null ? 0 : progress.getCurrentStep()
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
                correct, total, accuracy, progress.getStartedAt(), progress.getCompletedAt(), progress.getUpdatedAt()
        );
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

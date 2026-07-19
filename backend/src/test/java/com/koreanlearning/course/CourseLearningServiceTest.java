package com.koreanlearning.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ForbiddenException;
import com.koreanlearning.course.dto.CompleteLessonRequest;
import com.koreanlearning.course.dto.LearningLevelResponse;
import com.koreanlearning.course.dto.LessonProgressResponse;
import com.koreanlearning.course.dto.RoadmapResponse;
import com.koreanlearning.course.dto.SelectLearningLevelRequest;
import com.koreanlearning.goal.LearningGoalRepository;
import com.koreanlearning.goal.TopikLevel;
import com.koreanlearning.lesson.Lesson;
import com.koreanlearning.lesson.LessonRepository;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseLearningServiceTest {

    @Mock private CourseRepository courseRepository;
    @Mock private ChapterRepository chapterRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private UserLearningPreferenceRepository preferenceRepository;
    @Mock private UserLessonProgressRepository progressRepository;
    @Mock private UserAccountRepository userAccountRepository;
    @Mock private LearningGoalRepository learningGoalRepository;

    private CourseLearningService service;
    private UserAccount user;
    private Course course;
    private Chapter chapter;

    @BeforeEach
    void setUp() {
        service = new CourseLearningService(
                courseRepository,
                chapterRepository,
                lessonRepository,
                preferenceRepository,
                progressRepository,
                userAccountRepository,
                learningGoalRepository
        );
        user = new UserAccount("learner@example.com", "hash", "Learner");
        user.setId(10L);
        course = new Course("topik_1", "TOPIK I – Cấp 1", "Demo", TopikLevel.TOPIK_1);
        course.setId(100L);
        chapter = new Chapter(course, "chapter_1", "Chương 1", "Demo", 1);
        chapter.setId(200L);
    }

    @Test
    void shouldSelectTopikOne() {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user));
        when(preferenceRepository.findByUserId(10L)).thenReturn(Optional.empty());
        when(preferenceRepository.save(any(UserLearningPreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LearningLevelResponse response = service.selectLevel(
                10L,
                new SelectLearningLevelRequest(TopikLevel.TOPIK_1)
        );

        assertThat(response.selected()).isTrue();
        assertThat(response.selectedTopikLevel()).isEqualTo(TopikLevel.TOPIK_1);
        verify(preferenceRepository).save(any(UserLearningPreference.class));
    }

    @Test
    void shouldRejectUnavailableTopikLevel() {
        assertThatThrownBy(() -> service.selectLevel(
                10L,
                new SelectLearningLevelRequest(TopikLevel.TOPIK_2)
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("chỉ hỗ trợ TOPIK 1");
    }

    @Test
    void shouldBlockPremiumLessonOnBackend() {
        Lesson premiumLesson = lesson(2L, "premium", LessonAccessType.PREMIUM, 2);
        mockSelectedLevel();
        when(lessonRepository.findById(2L)).thenReturn(Optional.of(premiumLesson));

        assertThatThrownBy(() -> service.getLesson(10L, 2L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Premium");
    }

    @Test
    void shouldStartFreeLessonAndPersistProgress() {
        Lesson freeLesson = lesson(1L, "free", LessonAccessType.FREE, 1);
        mockSelectedLevel();
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(freeLesson));
        when(progressRepository.findByUserIdAndLessonId(10L, 1L)).thenReturn(Optional.empty());
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user));
        when(progressRepository.save(any(UserLessonProgress.class))).thenAnswer(invocation -> {
            UserLessonProgress progress = invocation.getArgument(0);
            progress.setId(300L);
            return progress;
        });

        LessonProgressResponse response = service.startLesson(10L, 1L);

        assertThat(response.progressId()).isEqualTo(300L);
        assertThat(response.status()).isEqualTo(LessonProgressStatus.IN_PROGRESS);
        verify(progressRepository).save(any(UserLessonProgress.class));
    }

    @Test
    void shouldCompleteLessonAndReflectItInRoadmap() {
        Lesson freeLesson = lesson(1L, "free", LessonAccessType.FREE, 1);
        UserLessonProgress progress = new UserLessonProgress(user, freeLesson);
        progress.setId(300L);
        mockSelectedLevel();
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(freeLesson));
        when(progressRepository.findByUserIdAndLessonId(10L, 1L)).thenReturn(Optional.of(progress));
        when(progressRepository.save(progress)).thenReturn(progress);

        LessonProgressResponse completed = service.completeLesson(
                10L,
                1L,
                new CompleteLessonRequest(4, 5)
        );

        assertThat(completed.status()).isEqualTo(LessonProgressStatus.COMPLETED);
        assertThat(completed.accuracyPercent()).isEqualTo(80.0);

        when(courseRepository.findByTopikLevelAndActiveTrue(TopikLevel.TOPIK_1))
                .thenReturn(Optional.of(course));
        when(chapterRepository.findByCourseIdAndActiveTrueOrderByOrderIndexAsc(100L))
                .thenReturn(List.of(chapter));
        when(lessonRepository.findByChapterIdAndActiveTrueOrderByOrderIndexAsc(200L))
                .thenReturn(List.of(freeLesson));
        when(progressRepository.findByUserIdAndLesson_Chapter_Course_Id(10L, 100L))
                .thenReturn(List.of(progress));
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());

        RoadmapResponse roadmap = service.getRoadmap(10L);

        assertThat(roadmap.completedLessons()).isEqualTo(1);
        assertThat(roadmap.progressPercent()).isEqualTo(100.0);
        assertThat(roadmap.chapters().getFirst().lessons().getFirst().status())
                .isEqualTo(LessonRoadmapStatus.COMPLETED);
    }

    @Test
    void shouldShowPremiumStatusBeforePrerequisiteStatus() {
        Lesson prerequisite = lesson(1L, "free", LessonAccessType.FREE, 1);
        Lesson premiumLesson = lesson(2L, "premium", LessonAccessType.PREMIUM, 2);
        premiumLesson.setPrerequisiteLesson(prerequisite);
        mockSelectedLevel();
        when(courseRepository.findByTopikLevelAndActiveTrue(TopikLevel.TOPIK_1))
                .thenReturn(Optional.of(course));
        when(chapterRepository.findByCourseIdAndActiveTrueOrderByOrderIndexAsc(100L))
                .thenReturn(List.of(chapter));
        when(lessonRepository.findByChapterIdAndActiveTrueOrderByOrderIndexAsc(200L))
                .thenReturn(List.of(prerequisite, premiumLesson));
        when(progressRepository.findByUserIdAndLesson_Chapter_Course_Id(10L, 100L))
                .thenReturn(List.of());
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());

        RoadmapResponse roadmap = service.getRoadmap(10L);

        assertThat(roadmap.chapters().getFirst().lessons().get(1).status())
                .isEqualTo(LessonRoadmapStatus.LOCKED_PREMIUM);
    }

    @Test
    void shouldKeepNextFreeLessonLockedUntilPrerequisiteIsCompleted() {
        Lesson firstLesson = lesson(1L, "lesson_1", LessonAccessType.FREE, 1);
        Lesson secondLesson = lesson(2L, "lesson_2", LessonAccessType.FREE, 2);
        secondLesson.setPrerequisiteLesson(firstLesson);
        mockSelectedLevel();
        when(courseRepository.findByTopikLevelAndActiveTrue(TopikLevel.TOPIK_1))
                .thenReturn(Optional.of(course));
        when(chapterRepository.findByCourseIdAndActiveTrueOrderByOrderIndexAsc(100L))
                .thenReturn(List.of(chapter));
        when(lessonRepository.findByChapterIdAndActiveTrueOrderByOrderIndexAsc(200L))
                .thenReturn(List.of(firstLesson, secondLesson));
        when(progressRepository.findByUserIdAndLesson_Chapter_Course_Id(10L, 100L))
                .thenReturn(List.of());
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());

        RoadmapResponse courseResponse = service.getRoadmap(10L);

        assertThat(courseResponse.chapters().getFirst().lessons().getFirst().status())
                .isEqualTo(LessonRoadmapStatus.AVAILABLE);
        assertThat(courseResponse.chapters().getFirst().lessons().get(1).status())
                .isEqualTo(LessonRoadmapStatus.LOCKED_PREREQUISITE);
    }

    private void mockSelectedLevel() {
        when(preferenceRepository.findByUserId(10L))
                .thenReturn(Optional.of(new UserLearningPreference(user, TopikLevel.TOPIK_1)));
    }

    private Lesson lesson(Long id, String code, LessonAccessType accessType, int orderIndex) {
        Lesson lesson = new Lesson(code, "Bài học", "Mô tả", "Nội dung", "TOPIK_1", orderIndex, true);
        lesson.setId(id);
        lesson.setChapter(chapter);
        lesson.setAccessType(accessType);
        lesson.setLessonKind(LessonKind.LESSON);
        lesson.setEstimatedMinutes(10);
        return lesson;
    }
}

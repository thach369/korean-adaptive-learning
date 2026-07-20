package com.koreanlearning.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.goal.LearningGoalRepository;
import com.koreanlearning.goal.TopikLevel;
import com.koreanlearning.lesson.Lesson;
import com.koreanlearning.lesson.LessonRepository;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.skill.SkillRepository;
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
class CourseLearningDevelopingLessonTest {

    @Mock private CourseRepository courseRepository;
    @Mock private ChapterRepository chapterRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private UserLearningPreferenceRepository preferenceRepository;
    @Mock private UserLessonProgressRepository progressRepository;
    @Mock private UserAccountRepository userAccountRepository;
    @Mock private LearningGoalRepository learningGoalRepository;
    @Mock private LessonStepRepository lessonStepRepository;
    @Mock private UserLessonStepProgressRepository stepProgressRepository;
    @Mock private CompetencyAssessmentService competencyAssessmentService;
    @Mock private ErrorNotebookService errorNotebookService;
    @Mock private SkillRepository skillRepository;

    private CourseLearningService service;
    private UserAccount user;
    private Course course;
    private Chapter chapter;
    private Lesson lesson;

    @BeforeEach
    void setUp() {
        service = new CourseLearningService(
                courseRepository, chapterRepository, lessonRepository, preferenceRepository,
                progressRepository, userAccountRepository, learningGoalRepository, lessonStepRepository,
                stepProgressRepository, new ObjectMapper(), competencyAssessmentService,
                errorNotebookService, skillRepository
        );
        user = new UserAccount("learner@example.com", "hash", "Learner");
        user.setId(10L);
        course = new Course("topik_1", "TOPIK I", "Demo", TopikLevel.TOPIK_1);
        course.setId(100L);
        chapter = new Chapter(course, "chapter_1", "Chương 1", "Demo", 1);
        chapter.setId(200L);
        lesson = new Lesson("developing", "Bài đang phát triển", "Mô tả", "", "TOPIK_1", 2, true);
        lesson.setId(2L);
        lesson.setChapter(chapter);
        lesson.setAccessType(LessonAccessType.FREE);
        lesson.setLessonKind(LessonKind.LESSON);
        lesson.setEstimatedMinutes(10);
        when(preferenceRepository.findByUserId(10L))
                .thenReturn(Optional.of(new UserLearningPreference(user, TopikLevel.TOPIK_1)));
    }

    @Test
    void startDoesNotCreateProgressWhenLessonHasNoSteps() {
        when(lessonRepository.findById(2L)).thenReturn(Optional.of(lesson));
        when(lessonStepRepository.countByLessonId(2L)).thenReturn(0L);

        assertThatThrownBy(() -> service.startLesson(10L, 2L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đang được phát triển");
        verify(progressRepository, never()).save(any(UserLessonProgress.class));
    }

    @Test
    void roadmapIgnoresStaleProgressAndShowsDevelopingStatus() {
        UserLessonProgress staleProgress = new UserLessonProgress(user, lesson);
        staleProgress.setId(301L);
        when(courseRepository.findByTopikLevelAndActiveTrue(TopikLevel.TOPIK_1)).thenReturn(Optional.of(course));
        when(chapterRepository.findByCourseIdAndActiveTrueOrderByOrderIndexAsc(100L)).thenReturn(List.of(chapter));
        when(lessonRepository.findByChapterIdAndActiveTrueOrderByOrderIndexAsc(200L)).thenReturn(List.of(lesson));
        when(progressRepository.findByUserIdAndLesson_Chapter_Course_Id(10L, 100L)).thenReturn(List.of(staleProgress));
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());
        when(lessonStepRepository.countByLessonId(2L)).thenReturn(0L);

        var item = service.getRoadmap(10L).chapters().getFirst().lessons().getFirst();

        assertThat(item.status()).isEqualTo(LessonRoadmapStatus.DEVELOPING);
        assertThat(item.statusLabel()).isEqualTo("Đang phát triển");
        assertThat(item.stepCount()).isZero();
    }
}

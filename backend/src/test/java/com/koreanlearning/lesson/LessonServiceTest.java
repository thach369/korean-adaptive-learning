package com.koreanlearning.lesson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.lesson.dto.AddLessonSkillRequest;
import com.koreanlearning.lesson.dto.CreateLessonRequest;
import com.koreanlearning.lesson.dto.LessonResponse;
import com.koreanlearning.lesson.dto.LessonSkillResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonSkillRepository lessonSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    private LessonService lessonService;

    @BeforeEach
    void setUp() {
        lessonService = new LessonService(lessonRepository, lessonSkillRepository, skillRepository);
    }

    @Test
    void shouldCreateLessonSuccessfully() {
        CreateLessonRequest request = new CreateLessonRequest(
                "lesson_particle_e_eseo",
                "Phan biet e va eseo",
                "Mo ta",
                "Noi dung",
                "BEGINNER",
                1,
                true
        );
        when(lessonRepository.existsByCode("lesson_particle_e_eseo")).thenReturn(false);
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> {
            Lesson lesson = invocation.getArgument(0);
            lesson.setId(1L);
            lesson.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            lesson.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            return lesson;
        });

        LessonResponse response = lessonService.createLesson(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("lesson_particle_e_eseo");
        assertThat(response.level()).isEqualTo("BEGINNER");
    }

    @Test
    void shouldRejectDuplicateLessonCode() {
        CreateLessonRequest request = new CreateLessonRequest(
                "lesson_particle_e_eseo", "Ten", null, null, "BEGINNER", 1, true
        );
        when(lessonRepository.existsByCode("lesson_particle_e_eseo")).thenReturn(true);

        assertThatThrownBy(() -> lessonService.createLesson(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("da ton tai");
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void shouldAddSkillToLessonSuccessfully() {
        Lesson lesson = lesson(1L, "lesson_particle_e_eseo");
        Skill skill = skill(2L, "particle_e_eseo");
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(lesson));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(lessonSkillRepository.existsByLessonIdAndSkillId(1L, 2L)).thenReturn(false);
        when(lessonSkillRepository.save(any(LessonSkill.class))).thenAnswer(invocation -> {
            LessonSkill relation = invocation.getArgument(0);
            relation.setId(10L);
            relation.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            return relation;
        });

        LessonSkillResponse response =
                lessonService.addSkillToLesson(1L, new AddLessonSkillRequest(2L, null, true));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.skillCode()).isEqualTo("particle_e_eseo");
        assertThat(response.weight()).isEqualTo(1.0);
        assertThat(response.primarySkill()).isTrue();
    }

    @Test
    void shouldRejectDuplicateLessonSkill() {
        Lesson lesson = lesson(1L, "lesson_particle_e_eseo");
        Skill skill = skill(2L, "particle_e_eseo");
        when(lessonRepository.findById(1L)).thenReturn(Optional.of(lesson));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(lessonSkillRepository.existsByLessonIdAndSkillId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> lessonService.addSkillToLesson(1L, new AddLessonSkillRequest(2L, 1.0, true)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("da duoc gan");
        verify(lessonSkillRepository, never()).save(any());
    }

    private Lesson lesson(Long id, String code) {
        Lesson lesson = new Lesson(code, code, null, null, "BEGINNER", 1, true);
        lesson.setId(id);
        lesson.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        lesson.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return lesson;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }
}

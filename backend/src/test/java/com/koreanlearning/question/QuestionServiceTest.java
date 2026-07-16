package com.koreanlearning.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.question.dto.AddQuestionSkillRequest;
import com.koreanlearning.question.dto.CreateQuestionRequest;
import com.koreanlearning.question.dto.QuestionOptionRequest;
import com.koreanlearning.question.dto.QuestionResponse;
import com.koreanlearning.question.dto.QuestionSkillResponse;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import com.koreanlearning.skill.SkillType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuestionSkillRepository questionSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        questionService = new QuestionService(questionRepository, questionSkillRepository, skillRepository);
    }

    @Test
    void shouldCreateQuestionSuccessfully() {
        CreateQuestionRequest request = new CreateQuestionRequest(
                "q_particle_e_eseo_01",
                "Chon tro tu dung",
                QuestionType.MULTIPLE_CHOICE,
                2,
                "에서",
                "Dung eseo cho noi dien ra hanh dong.",
                true,
                List.of(
                        new QuestionOptionRequest("A", "에", false, 1),
                        new QuestionOptionRequest("B", "에서", true, 2)
                )
        );
        when(questionRepository.existsByCode("q_particle_e_eseo_01")).thenReturn(false);
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
            Question question = invocation.getArgument(0);
            question.setId(1L);
            question.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            question.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            long optionId = 100L;
            for (QuestionOption option : question.getOptions()) {
                option.setId(optionId++);
            }
            return question;
        });

        QuestionResponse response = questionService.createQuestion(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("q_particle_e_eseo_01");
        assertThat(response.options()).hasSize(2);
        assertThat(response.options().get(1).correct()).isTrue();
    }

    @Test
    void shouldRejectDuplicateQuestionCode() {
        CreateQuestionRequest request = new CreateQuestionRequest(
                "q_particle_e_eseo_01", "Noi dung", QuestionType.SHORT_ANSWER, 2, "Dap an", null, true, List.of()
        );
        when(questionRepository.existsByCode("q_particle_e_eseo_01")).thenReturn(true);

        assertThatThrownBy(() -> questionService.createQuestion(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("da ton tai");
        verify(questionRepository, never()).save(any());
    }

    @Test
    void shouldAddSkillToQuestionSuccessfully() {
        Question question = question(1L, "q_particle_e_eseo_01");
        Skill skill = skill(2L, "particle_e_eseo");
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(questionSkillRepository.existsByQuestionIdAndSkillId(1L, 2L)).thenReturn(false);
        when(questionSkillRepository.save(any(QuestionSkill.class))).thenAnswer(invocation -> {
            QuestionSkill relation = invocation.getArgument(0);
            relation.setId(10L);
            relation.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            return relation;
        });

        QuestionSkillResponse response =
                questionService.addSkillToQuestion(1L, new AddQuestionSkillRequest(2L, null, true));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.skillCode()).isEqualTo("particle_e_eseo");
        assertThat(response.weight()).isEqualTo(1.0);
        assertThat(response.primarySkill()).isTrue();
    }

    @Test
    void shouldRejectDuplicateQuestionSkill() {
        Question question = question(1L, "q_particle_e_eseo_01");
        Skill skill = skill(2L, "particle_e_eseo");
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(questionSkillRepository.existsByQuestionIdAndSkillId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> questionService.addSkillToQuestion(1L, new AddQuestionSkillRequest(2L, 1.0, true)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("da duoc gan");
        verify(questionSkillRepository, never()).save(any());
    }

    private Question question(Long id, String code) {
        Question question = new Question(code, code, QuestionType.MULTIPLE_CHOICE, 2, "A", null, true);
        question.setId(id);
        question.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        question.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return question;
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }
}

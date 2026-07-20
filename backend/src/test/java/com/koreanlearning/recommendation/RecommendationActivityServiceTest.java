package com.koreanlearning.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.question.Question;
import com.koreanlearning.question.QuestionSkill;
import com.koreanlearning.question.QuestionSkillRepository;
import com.koreanlearning.question.QuestionType;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillType;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecommendationActivityServiceTest {

    @Mock
    private QuestionSkillRepository questionSkillRepository;

    @Mock
    private ErrorEntryRepository errorEntryRepository;

    private RecommendationActivityService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationActivityService(questionSkillRepository, errorEntryRepository);
    }

    @Test
    void shouldAcceptSkillWithActiveQuestion() {
        Skill skill = skill(1L, SkillType.GRAMMAR);
        Question question = new Question("q1", "Chọn đáp án", QuestionType.MULTIPLE_CHOICE, 1, "A", null, true);
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(1L))
                .thenReturn(List.of(new QuestionSkill(question, skill, 1.0, true)));

        assertThat(service.isAvailable(skill)).isTrue();
    }

    @Test
    void shouldRejectSkillWithoutAnyActiveQuestion() {
        Skill skill = skill(1L, SkillType.GRAMMAR);
        Question inactive = new Question("q1", "Chọn đáp án", QuestionType.MULTIPLE_CHOICE, 1, "A", null, false);
        when(questionSkillRepository.findAllBySkillIdOrderByIdAsc(1L))
                .thenReturn(List.of(new QuestionSkill(inactive, skill, 1.0, true)));
        when(questionSkillRepository.findAll()).thenReturn(List.of());

        assertThat(service.isAvailable(skill)).isFalse();
    }

    private Skill skill(Long id, SkillType type) {
        Skill skill = new Skill("skill_" + id, "Kỹ năng " + id, null, null, type, 1, true);
        skill.setId(id);
        return skill;
    }
}

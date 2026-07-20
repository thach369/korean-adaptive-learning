package com.koreanlearning.writing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillType;
import com.koreanlearning.writing.dto.WritingPromptResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WritingPromptServiceTest {

    @Mock private ErrorEntryRepository errorEntryRepository;
    @Mock private LearnerSkillProfileRepository profileRepository;
    private WritingPromptService service;

    @BeforeEach
    void setUp() {
        service = new WritingPromptService(errorEntryRepository, profileRepository);
    }

    @Test
    void shouldContainAllMvpTopicsWithoutCompleteAnswer() {
        List<WritingPromptResponse> prompts = service.getPrompts();

        assertThat(prompts).hasSize(7);
        assertThat(prompts).extracting(WritingPromptResponse::topic)
                .containsExactlyInAnyOrder(WritingTopic.values());
        assertThat(prompts).allSatisfy(prompt -> {
            assertThat(prompt.prompt()).isNotBlank();
            assertThat(prompt.suggestedWords()).hasSizeGreaterThanOrEqualTo(3);
            assertThat(prompt.prompt()).doesNotContain("저는 학교에서 공부해요");
        });
    }

    @Test
    void shouldPrioritizePromptRelatedToRecentError() {
        Skill skill = new Skill("particle_e_eseo", "Trợ từ 에/에서", null, null, SkillType.GRAMMAR, 2, true);
        skill.setId(4L);
        ErrorEntry error = new ErrorEntry(
                10L, skill, ErrorSourceType.WRITING, 1L,
                "저는 학교에 공부해요", "저는 학교에서 공부해요",
                ErrorType.PARTICLE_ERROR, "Dùng 에서.", ErrorSeverity.MEDIUM
        );
        when(errorEntryRepository.findByUserIdOrderByLastOccurredAtDesc(10L)).thenReturn(List.of(error));

        WritingPromptResponse prompt = service.getSuggestedPrompt(10L, null);

        assertThat(prompt.topic()).isEqualTo(WritingTopic.SCHOOL);
        assertThat(prompt.grammarTags()).contains("PARTICLE_E_ESEO");
    }

    @Test
    void shouldReturnPromptForSelectedTopic() {
        WritingPromptResponse prompt = service.getSuggestedPrompt(10L, WritingTopic.HOBBY);

        assertThat(prompt.topic()).isEqualTo(WritingTopic.HOBBY);
    }
}

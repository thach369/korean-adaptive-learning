package com.koreanlearning.skill;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.skill.dto.AddPrerequisiteRequest;
import com.koreanlearning.skill.dto.CreateSkillRequest;
import com.koreanlearning.skill.dto.SkillPrerequisiteResponse;
import com.koreanlearning.skill.dto.SkillResponse;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SkillServiceTest {

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillPrerequisiteRepository prerequisiteRepository;

    private SkillService skillService;

    @BeforeEach
    void setUp() {
        skillService = new SkillService(skillRepository, prerequisiteRepository);
    }

    @Test
    void shouldCreateSkillSuccessfully() {
        CreateSkillRequest request = new CreateSkillRequest(
                "particle_e_eseo",
                "Phân biệt 에 và 에서",
                "에/에서",
                "Mô tả",
                SkillType.GRAMMAR,
                2,
                true
        );
        when(skillRepository.existsByCode("particle_e_eseo")).thenReturn(false);
        when(skillRepository.save(any(Skill.class))).thenAnswer(invocation -> {
            Skill skill = invocation.getArgument(0);
            skill.setId(1L);
            skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            return skill;
        });

        SkillResponse response = skillService.createSkill(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("particle_e_eseo");
        assertThat(response.type()).isEqualTo(SkillType.GRAMMAR);
    }

    @Test
    void shouldRejectDuplicateSkillCode() {
        CreateSkillRequest request = new CreateSkillRequest(
                "particle_e_eseo", "Tên", null, null, SkillType.GRAMMAR, 2, true
        );
        when(skillRepository.existsByCode("particle_e_eseo")).thenReturn(true);

        assertThatThrownBy(() -> skillService.createSkill(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đã tồn tại");
        verify(skillRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenSkillDoesNotExist() {
        when(skillRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> skillService.getSkillById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void shouldAddPrerequisiteSuccessfully() {
        Skill skill = skill(2L, "particle_e_eseo");
        Skill prerequisite = skill(1L, "location_vocabulary");
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(skillRepository.findById(1L)).thenReturn(Optional.of(prerequisite));
        when(prerequisiteRepository.existsBySkillIdAndPrerequisiteSkillId(2L, 1L)).thenReturn(false);
        when(prerequisiteRepository.findAllBySkillId(1L)).thenReturn(List.of());
        when(prerequisiteRepository.save(any(SkillPrerequisite.class))).thenAnswer(invocation -> {
            SkillPrerequisite relation = invocation.getArgument(0);
            relation.setId(10L);
            relation.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
            return relation;
        });

        SkillPrerequisiteResponse response =
                skillService.addPrerequisite(2L, new AddPrerequisiteRequest(1L, null));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.weight()).isEqualTo(1.0);
        assertThat(response.prerequisiteCode()).isEqualTo("location_vocabulary");
    }

    @Test
    void shouldRejectSelfPrerequisite() {
        Skill skill = skill(1L, "present_tense");
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));

        assertThatThrownBy(() ->
                skillService.addPrerequisite(1L, new AddPrerequisiteRequest(1L, 1.0))
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("chính nó");
    }

    @Test
    void shouldRejectDuplicatePrerequisite() {
        Skill skill = skill(2L, "past_tense");
        Skill prerequisite = skill(1L, "present_tense");
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(skillRepository.findById(1L)).thenReturn(Optional.of(prerequisite));
        when(prerequisiteRepository.existsBySkillIdAndPrerequisiteSkillId(2L, 1L)).thenReturn(true);

        assertThatThrownBy(() ->
                skillService.addPrerequisite(2L, new AddPrerequisiteRequest(1L, 1.0))
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đã tồn tại");
        verify(prerequisiteRepository, never()).save(any());
    }

    private Skill skill(Long id, String code) {
        Skill skill = new Skill(code, code, null, null, SkillType.GRAMMAR, 1, true);
        skill.setId(id);
        skill.setCreatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        skill.setUpdatedAt(Instant.parse("2026-07-16T00:00:00Z"));
        return skill;
    }
}

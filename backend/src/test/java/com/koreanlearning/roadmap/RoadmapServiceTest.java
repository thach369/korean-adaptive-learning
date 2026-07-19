package com.koreanlearning.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.ForbiddenException;
import com.koreanlearning.roadmap.dto.CompleteRoadmapDayRequest;
import com.koreanlearning.roadmap.dto.RoadmapOverviewResponse;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoadmapServiceTest {
    @Mock RoadmapTemplateRepository templateRepository;
    @Mock RoadmapDayTemplateRepository dayTemplateRepository;
    @Mock RoadmapTaskTemplateRepository taskTemplateRepository;
    @Mock RoadmapPlanRepository planRepository;
    @Mock RoadmapDayProgressRepository dayProgressRepository;
    @Mock UserAccountRepository userRepository;
    RoadmapService service;
    RoadmapTemplate template;
    UserAccount user;
    List<RoadmapDayTemplate> days;

    @BeforeEach
    void setUp() {
        service = new RoadmapService(templateRepository, dayTemplateRepository, taskTemplateRepository,
                planRepository, dayProgressRepository, userRepository);
        template = new RoadmapTemplate("topik_i_7_day", "7 ngày", "Demo", "TOPIK_I", 7, 20);
        template.setId(1L);
        user = new UserAccount("roadmap@example.com", "hash", "Learner");
        user.setId(10L);
        days = IntStream.rangeClosed(1, 7).mapToObj(number -> {
            var day = new RoadmapDayTemplate(template, number, "Ngày " + number, "Demo", "Skill", 20);
            day.setId((long) number);
            return day;
        }).toList();
    }

    @Test
    void startCreatesSevenProgressRecordsAndOnlyUnlocksDayOne() {
        mockTemplate();
        when(planRepository.findByUserIdAndRoadmapTemplateId(10L, 1L)).thenReturn(Optional.empty());
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(planRepository.save(any(RoadmapPlan.class))).thenAnswer(invocation -> {
            RoadmapPlan plan = invocation.getArgument(0); plan.setId(20L); return plan;
        });
        when(dayProgressRepository.findByRoadmapPlanIdOrderByRoadmapDayTemplateDayNumberAsc(20L)).thenReturn(List.of());

        RoadmapOverviewResponse response = service.start(10L);

        @SuppressWarnings("unchecked") ArgumentCaptor<List<RoadmapDayProgress>> captor = ArgumentCaptor.forClass(List.class);
        verify(dayProgressRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(7);
        assertThat(captor.getValue().getFirst().getStatus()).isEqualTo(RoadmapDayStatus.AVAILABLE);
        assertThat(captor.getValue().subList(1, 7)).allMatch(item -> item.getStatus() == RoadmapDayStatus.LOCKED_PREREQUISITE);
        assertThat(response.plan().currentDay()).isEqualTo(1);
    }

    @Test
    void lockedDayCannotBeAccessedDirectly() {
        RoadmapPlan plan = plan();
        RoadmapDayProgress locked = new RoadmapDayProgress(plan, days.get(1), RoadmapDayStatus.LOCKED_PREREQUISITE);
        when(templateRepository.findByCodeAndActiveTrue(RoadmapService.TOPIK_I_SEVEN_DAY_CODE)).thenReturn(Optional.of(template));
        when(planRepository.findByUserIdAndRoadmapTemplateId(10L, 1L)).thenReturn(Optional.of(plan));
        when(dayProgressRepository.findByRoadmapPlanIdAndRoadmapDayTemplateDayNumber(20L, 2)).thenReturn(Optional.of(locked));

        assertThatThrownBy(() -> service.getDay(10L, 2))
                .isInstanceOf(ForbiddenException.class).hasMessageContaining("ngày trước");
    }

    @Test
    void completingDayUnlocksTheNextDayAndAdvancesPlan() {
        RoadmapPlan plan = plan();
        RoadmapDayProgress current = new RoadmapDayProgress(plan, days.getFirst(), RoadmapDayStatus.AVAILABLE);
        RoadmapDayProgress next = new RoadmapDayProgress(plan, days.get(1), RoadmapDayStatus.LOCKED_PREREQUISITE);
        mockPlan(plan);
        when(dayProgressRepository.findByRoadmapPlanIdAndRoadmapDayTemplateDayNumber(20L, 1)).thenReturn(Optional.of(current));
        when(dayProgressRepository.findByRoadmapPlanIdAndRoadmapDayTemplateDayNumber(20L, 2)).thenReturn(Optional.of(next));
        when(dayProgressRepository.save(any(RoadmapDayProgress.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(planRepository.save(plan)).thenReturn(plan);
        when(dayProgressRepository.findByRoadmapPlanIdOrderByRoadmapDayTemplateDayNumberAsc(20L)).thenReturn(List.of(current, next));

        RoadmapOverviewResponse response = service.completeDay(10L, 1, new CompleteRoadmapDayRequest(18));

        assertThat(current.getStatus()).isEqualTo(RoadmapDayStatus.COMPLETED);
        assertThat(next.getStatus()).isEqualTo(RoadmapDayStatus.AVAILABLE);
        assertThat(response.plan().currentDay()).isEqualTo(2);
        assertThat(response.plan().totalStudiedMinutes()).isEqualTo(18);
    }

    @Test
    void startingAnExistingPlanIsIdempotent() {
        RoadmapPlan plan = plan();
        mockTemplate();
        when(planRepository.findByUserIdAndRoadmapTemplateId(10L, 1L)).thenReturn(Optional.of(plan));
        when(dayProgressRepository.findByRoadmapPlanIdOrderByRoadmapDayTemplateDayNumberAsc(20L)).thenReturn(List.of());

        assertThat(service.start(10L).plan().id()).isEqualTo(20L);
    }

    private RoadmapPlan plan() { RoadmapPlan plan = new RoadmapPlan(user, template); plan.setId(20L); return plan; }
    private void mockTemplate() {
        when(templateRepository.findByCodeAndActiveTrue(RoadmapService.TOPIK_I_SEVEN_DAY_CODE)).thenReturn(Optional.of(template));
        when(dayTemplateRepository.findByRoadmapTemplateIdAndActiveTrueOrderByDayNumberAsc(1L)).thenReturn(days);
        days.forEach(day -> when(taskTemplateRepository.findByRoadmapDayTemplateIdOrderByOrderIndexAsc(day.getId())).thenReturn(List.of()));
    }
    private void mockPlan(RoadmapPlan plan) {
        when(templateRepository.findByCodeAndActiveTrue(RoadmapService.TOPIK_I_SEVEN_DAY_CODE)).thenReturn(Optional.of(template));
        when(planRepository.findByUserIdAndRoadmapTemplateId(10L, 1L)).thenReturn(Optional.of(plan));
        when(dayTemplateRepository.findByRoadmapTemplateIdAndActiveTrueOrderByDayNumberAsc(1L)).thenReturn(days);
        days.forEach(day -> when(taskTemplateRepository.findByRoadmapDayTemplateIdOrderByOrderIndexAsc(day.getId())).thenReturn(List.of()));
    }
}

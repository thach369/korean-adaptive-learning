package com.koreanlearning.roadmap;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ForbiddenException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.roadmap.dto.*;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoadmapService {
    public static final String TOPIK_I_SEVEN_DAY_CODE = "topik_i_7_day";

    private final RoadmapTemplateRepository templateRepository;
    private final RoadmapDayTemplateRepository dayTemplateRepository;
    private final RoadmapTaskTemplateRepository taskTemplateRepository;
    private final RoadmapPlanRepository planRepository;
    private final RoadmapDayProgressRepository dayProgressRepository;
    private final UserAccountRepository userRepository;

    public RoadmapService(
            RoadmapTemplateRepository templateRepository,
            RoadmapDayTemplateRepository dayTemplateRepository,
            RoadmapTaskTemplateRepository taskTemplateRepository,
            RoadmapPlanRepository planRepository,
            RoadmapDayProgressRepository dayProgressRepository,
            UserAccountRepository userRepository
    ) {
        this.templateRepository = templateRepository;
        this.dayTemplateRepository = dayTemplateRepository;
        this.taskTemplateRepository = taskTemplateRepository;
        this.planRepository = planRepository;
        this.dayProgressRepository = dayProgressRepository;
        this.userRepository = userRepository;
    }

    public RoadmapOverviewResponse getOverview(Long userId) {
        RoadmapTemplate template = findTemplate();
        RoadmapPlan plan = planRepository.findByUserIdAndRoadmapTemplateId(userId, template.getId()).orElse(null);
        return toOverview(template, plan);
    }

    @Transactional
    public RoadmapOverviewResponse start(Long userId) {
        RoadmapTemplate template = findTemplate();
        RoadmapPlan existing = planRepository.findByUserIdAndRoadmapTemplateId(userId, template.getId()).orElse(null);
        if (existing != null) return toOverview(template, existing);
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng " + userId + "."));
        List<RoadmapDayTemplate> days = findDays(template);
        if (days.size() != template.getDurationDays()) {
            throw new BadRequestException("Mẫu lộ trình chưa được cấu hình đủ số ngày.");
        }
        RoadmapPlan plan = planRepository.save(new RoadmapPlan(user, template));
        dayProgressRepository.saveAll(days.stream()
                .map(day -> new RoadmapDayProgress(plan, day,
                        day.getDayNumber() == 1 ? RoadmapDayStatus.AVAILABLE : RoadmapDayStatus.LOCKED_PREREQUISITE))
                .toList());
        return toOverview(template, plan);
    }

    public RoadmapOverviewResponse getCurrent(Long userId) {
        RoadmapPlan plan = planRepository.findFirstByUserIdOrderByStartedAtDesc(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa bắt đầu lộ trình nào."));
        return toOverview(plan.getRoadmapTemplate(), plan);
    }

    public RoadmapDayResponse getDay(Long userId, int dayNumber) {
        RoadmapPlan plan = requirePlan(userId);
        RoadmapDayProgress progress = requireDayProgress(plan, dayNumber);
        ensureAccessible(progress);
        return toDay(progress.getRoadmapDayTemplate(), progress);
    }

    @Transactional
    public RoadmapDayResponse startDay(Long userId, int dayNumber) {
        RoadmapPlan plan = requirePlan(userId);
        RoadmapDayProgress progress = requireDayProgress(plan, dayNumber);
        ensureAccessible(progress);
        progress.start();
        return toDay(progress.getRoadmapDayTemplate(), dayProgressRepository.save(progress));
    }

    @Transactional
    public RoadmapOverviewResponse completeDay(Long userId, int dayNumber, CompleteRoadmapDayRequest request) {
        RoadmapPlan plan = requirePlan(userId);
        RoadmapDayProgress progress = requireDayProgress(plan, dayNumber);
        ensureAccessible(progress);
        progress.complete(request.studiedMinutes());
        dayProgressRepository.save(progress);

        int lastDay = plan.getRoadmapTemplate().getDurationDays();
        if (dayNumber < lastDay) {
            RoadmapDayProgress next = requireDayProgress(plan, dayNumber + 1);
            next.unlock();
            dayProgressRepository.save(next);
            plan.advanceTo(dayNumber + 1);
        } else {
            plan.complete();
        }
        planRepository.save(plan);
        return toOverview(plan.getRoadmapTemplate(), plan);
    }

    private RoadmapOverviewResponse toOverview(RoadmapTemplate template, RoadmapPlan plan) {
        List<RoadmapDayTemplate> templates = findDays(template);
        Map<Long, RoadmapDayProgress> progressByDay = plan == null ? Collections.emptyMap() :
                dayProgressRepository.findByRoadmapPlanIdOrderByRoadmapDayTemplateDayNumberAsc(plan.getId()).stream()
                        .collect(Collectors.toMap(item -> item.getRoadmapDayTemplate().getId(), Function.identity()));
        List<RoadmapDayResponse> days = templates.stream().map(day -> {
            RoadmapDayProgress progress = progressByDay.get(day.getId());
            return toDay(day, progress);
        }).toList();
        return new RoadmapOverviewResponse(
                template.getId(), template.getCode(), template.getTitle(), template.getDescription(),
                template.getExamType(), template.getDurationDays(), template.getEstimatedDailyMinutes(),
                plan == null ? null : toPlan(plan, days), days
        );
    }

    private RoadmapPlanResponse toPlan(RoadmapPlan plan, List<RoadmapDayResponse> days) {
        int completed = (int) days.stream().filter(day -> day.status() == RoadmapDayStatus.COMPLETED).count();
        int total = days.size();
        int studied = days.stream().mapToInt(day -> day.studiedMinutes() == null ? 0 : day.studiedMinutes()).sum();
        return new RoadmapPlanResponse(plan.getId(), plan.getStatus(), plan.getCurrentDay(), completed, total,
                total == 0 ? 0.0 : completed * 100.0 / total, studied, plan.getStartedAt(), plan.getCompletedAt());
    }

    private RoadmapDayResponse toDay(RoadmapDayTemplate day, RoadmapDayProgress progress) {
        RoadmapDayStatus status = progress == null
                ? (day.getDayNumber() == 1 ? RoadmapDayStatus.AVAILABLE : RoadmapDayStatus.LOCKED_PREREQUISITE)
                : progress.getStatus();
        List<RoadmapTaskResponse> tasks = taskTemplateRepository
                .findByRoadmapDayTemplateIdOrderByOrderIndexAsc(day.getId()).stream()
                .map(task -> new RoadmapTaskResponse(task.getId(), task.getType(), task.getTitle(), task.getOrderIndex()))
                .toList();
        return new RoadmapDayResponse(day.getId(), day.getDayNumber(), day.getTitle(), day.getDescription(),
                day.getSkill(), day.getEstimatedMinutes(), status,
                progress == null ? 0 : progress.getStudiedMinutes(),
                progress == null ? null : progress.getStartedAt(), progress == null ? null : progress.getCompletedAt(), tasks);
    }

    private RoadmapTemplate findTemplate() {
        return templateRepository.findByCodeAndActiveTrue(TOPIK_I_SEVEN_DAY_CODE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lộ trình TOPIK I 7 ngày."));
    }
    private List<RoadmapDayTemplate> findDays(RoadmapTemplate template) {
        return dayTemplateRepository.findByRoadmapTemplateIdAndActiveTrueOrderByDayNumberAsc(template.getId());
    }
    private RoadmapPlan requirePlan(Long userId) {
        RoadmapTemplate template = findTemplate();
        return planRepository.findByUserIdAndRoadmapTemplateId(userId, template.getId())
                .orElseThrow(() -> new BadRequestException("Bạn cần bắt đầu lộ trình trước."));
    }
    private RoadmapDayProgress requireDayProgress(RoadmapPlan plan, int dayNumber) {
        if (dayNumber < 1 || dayNumber > plan.getRoadmapTemplate().getDurationDays())
            throw new ResourceNotFoundException("Không tìm thấy ngày " + dayNumber + " trong lộ trình.");
        return dayProgressRepository.findByRoadmapPlanIdAndRoadmapDayTemplateDayNumber(plan.getId(), dayNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tiến độ Ngày " + dayNumber + "."));
    }
    private void ensureAccessible(RoadmapDayProgress progress) {
        if (progress.getStatus() == RoadmapDayStatus.LOCKED_PREREQUISITE)
            throw new ForbiddenException("Bạn cần hoàn thành ngày trước đó để mở khóa ngày này.");
    }
}

package com.koreanlearning.goal;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.goal.dto.CreateLearningGoalRequest;
import com.koreanlearning.goal.dto.LearningGoalResponse;
import com.koreanlearning.goal.dto.UpdateLearningGoalRequest;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LearningGoalService {

    private final LearningGoalRepository learningGoalRepository;
    private final UserAccountRepository userAccountRepository;

    public LearningGoalService(
            LearningGoalRepository learningGoalRepository,
            UserAccountRepository userAccountRepository
    ) {
        this.learningGoalRepository = learningGoalRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public LearningGoalResponse createGoal(Long userId, CreateLearningGoalRequest request) {
        UserAccount user = findUser(userId);
        validateDailyStudyMinutes(request.dailyStudyMinutes());
        validateTargetDate(request.targetDate());

        learningGoalRepository.findByUserIdAndActiveTrue(userId).ifPresent(activeGoal -> {
            activeGoal.setActive(false);
            learningGoalRepository.save(activeGoal);
            learningGoalRepository.flush();
        });

        LearningGoal goal = new LearningGoal(
                user,
                request.goalType(),
                request.currentLevel(),
                request.targetLevel(),
                request.targetTopikLevel(),
                request.dailyStudyMinutes(),
                request.targetDate(),
                request.focusSkill()
        );
        return toResponse(learningGoalRepository.save(goal));
    }

    public LearningGoalResponse getActiveGoal(Long userId) {
        return learningGoalRepository.findByUserIdAndActiveTrue(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy mục tiêu học đang hoạt động của user: " + userId
                ));
    }

    public List<LearningGoalResponse> getGoalsByUser(Long userId) {
        findUser(userId);
        return learningGoalRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LearningGoalResponse updateGoal(Long userId, Long goalId, UpdateLearningGoalRequest request) {
        LearningGoal goal = findOwnedGoal(userId, goalId);
        validateDailyStudyMinutes(request.dailyStudyMinutes());
        validateTargetDate(request.targetDate());

        if (request.goalType() != null) goal.setGoalType(request.goalType());
        if (request.currentLevel() != null) goal.setCurrentLevel(request.currentLevel());
        if (request.targetLevel() != null) goal.setTargetLevel(request.targetLevel());
        if (request.targetTopikLevel() != null) goal.setTargetTopikLevel(request.targetTopikLevel());
        if (request.dailyStudyMinutes() != null) goal.setDailyStudyMinutes(request.dailyStudyMinutes());
        if (request.targetDate() != null) goal.setTargetDate(request.targetDate());
        if (request.focusSkill() != null) goal.setFocusSkill(request.focusSkill());

        if (Boolean.TRUE.equals(request.active()) && !Boolean.TRUE.equals(goal.getActive())) {
            learningGoalRepository.findByUserIdAndActiveTrue(userId)
                    .filter(activeGoal -> !activeGoal.getId().equals(goalId))
                    .ifPresent(activeGoal -> {
                        activeGoal.setActive(false);
                        learningGoalRepository.save(activeGoal);
                        learningGoalRepository.flush();
                    });
        }
        if (request.active() != null) goal.setActive(request.active());

        return toResponse(learningGoalRepository.save(goal));
    }

    @Transactional
    public LearningGoalResponse deactivateGoal(Long userId, Long goalId) {
        LearningGoal goal = findOwnedGoal(userId, goalId);
        goal.setActive(false);
        return toResponse(learningGoalRepository.save(goal));
    }

    private LearningGoal findOwnedGoal(Long userId, Long goalId) {
        LearningGoal goal = learningGoalRepository.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy learning goal với id: " + goalId));
        if (!goal.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền thay đổi mục tiêu học của user khác.");
        }
        return goal;
    }

    private UserAccount findUser(Long userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy user với id: " + userId));
    }

    private void validateDailyStudyMinutes(Integer minutes) {
        if (minutes != null && (minutes < 5 || minutes > 240)) {
            throw new BadRequestException("Thời gian học mỗi ngày phải từ 5 đến 240 phút.");
        }
    }

    private void validateTargetDate(LocalDate targetDate) {
        if (targetDate != null && targetDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Ngày mục tiêu không được nằm trong quá khứ.");
        }
    }

    private LearningGoalResponse toResponse(LearningGoal goal) {
        return new LearningGoalResponse(
                goal.getId(),
                goal.getUser().getId(),
                goal.getGoalType(),
                goal.getCurrentLevel(),
                goal.getTargetLevel(),
                goal.getTargetTopikLevel(),
                goal.getDailyStudyMinutes(),
                goal.getTargetDate(),
                goal.getFocusSkill(),
                goal.getActive(),
                goal.getCreatedAt(),
                goal.getUpdatedAt()
        );
    }
}

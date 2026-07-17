package com.koreanlearning.goal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.goal.dto.CreateLearningGoalRequest;
import com.koreanlearning.goal.dto.LearningGoalResponse;
import com.koreanlearning.goal.dto.UpdateLearningGoalRequest;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class LearningGoalServiceTest {

    @Mock private LearningGoalRepository learningGoalRepository;
    @Mock private UserAccountRepository userAccountRepository;

    private LearningGoalService learningGoalService;

    @BeforeEach
    void setUp() {
        learningGoalService = new LearningGoalService(learningGoalRepository, userAccountRepository);
    }

    @Test
    void shouldCreateGoalSuccessfully() {
        UserAccount user = user(10L);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user));
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.empty());
        mockSave();

        LearningGoalResponse response = learningGoalService.createGoal(10L, createRequest(30, LocalDate.now().plusMonths(3)));

        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.goalType()).isEqualTo(GoalType.TOPIK);
        assertThat(response.active()).isTrue();
        assertThat(response.dailyStudyMinutes()).isEqualTo(30);
    }

    @Test
    void shouldDeactivateOldActiveGoalBeforeCreatingNewOne() {
        UserAccount user = user(10L);
        LearningGoal oldGoal = goal(1L, user, GoalType.GENERAL, FocusSkill.BALANCED);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user));
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.of(oldGoal));
        mockSave();

        LearningGoalResponse response = learningGoalService.createGoal(10L, createRequest(30, null));

        assertThat(oldGoal.getActive()).isFalse();
        assertThat(response.id()).isNotEqualTo(oldGoal.getId());
        verify(learningGoalRepository).flush();
        verify(learningGoalRepository, times(2)).save(any(LearningGoal.class));
    }

    @Test
    void shouldRejectTargetDateInPast() {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user(10L)));

        assertThatThrownBy(() -> learningGoalService.createGoal(
                10L,
                createRequest(30, LocalDate.now().minusDays(1))
        )).isInstanceOf(BadRequestException.class).hasMessageContaining("quá khứ");
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 241})
    void shouldRejectDailyStudyMinutesOutsideAllowedRange(int minutes) {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(user(10L)));

        assertThatThrownBy(() -> learningGoalService.createGoal(10L, createRequest(minutes, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("5 đến 240");
    }

    @Test
    void shouldUpdateGoalOwnedByUser() {
        UserAccount user = user(10L);
        LearningGoal goal = goal(1L, user, GoalType.GENERAL, FocusSkill.BALANCED);
        when(learningGoalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(learningGoalRepository.save(goal)).thenReturn(goal);

        LearningGoalResponse response = learningGoalService.updateGoal(
                10L,
                1L,
                new UpdateLearningGoalRequest(
                        GoalType.COMMUNICATION,
                        null,
                        null,
                        null,
                        45,
                        LocalDate.now().plusMonths(2),
                        FocusSkill.SPEAKING,
                        null
                )
        );

        assertThat(response.goalType()).isEqualTo(GoalType.COMMUNICATION);
        assertThat(response.dailyStudyMinutes()).isEqualTo(45);
        assertThat(response.focusSkill()).isEqualTo(FocusSkill.SPEAKING);
    }

    @Test
    void shouldRejectUpdateByDifferentUser() {
        LearningGoal goal = goal(1L, user(20L), GoalType.GENERAL, FocusSkill.BALANCED);
        when(learningGoalRepository.findById(1L)).thenReturn(Optional.of(goal));

        assertThatThrownBy(() -> learningGoalService.updateGoal(
                10L,
                1L,
                new UpdateLearningGoalRequest(null, null, null, null, 30, null, null, null)
        )).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldDeactivateGoal() {
        LearningGoal goal = goal(1L, user(10L), GoalType.TOPIK, FocusSkill.GRAMMAR);
        when(learningGoalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(learningGoalRepository.save(goal)).thenReturn(goal);

        LearningGoalResponse response = learningGoalService.deactivateGoal(10L, 1L);

        assertThat(response.active()).isFalse();
    }

    @Test
    void shouldReturnActiveGoal() {
        LearningGoal goal = goal(1L, user(10L), GoalType.TOPIK, FocusSkill.GRAMMAR);
        when(learningGoalRepository.findByUserIdAndActiveTrue(10L)).thenReturn(Optional.of(goal));

        LearningGoalResponse response = learningGoalService.getActiveGoal(10L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.goalType()).isEqualTo(GoalType.TOPIK);
        assertThat(response.active()).isTrue();
    }

    private CreateLearningGoalRequest createRequest(Integer minutes, LocalDate targetDate) {
        return new CreateLearningGoalRequest(
                GoalType.TOPIK,
                KoreanLevel.BEGINNER,
                KoreanLevel.ELEMENTARY,
                TopikLevel.TOPIK_2,
                minutes,
                targetDate,
                FocusSkill.GRAMMAR
        );
    }

    private void mockSave() {
        AtomicLong ids = new AtomicLong(100L);
        when(learningGoalRepository.save(any(LearningGoal.class))).thenAnswer(invocation -> {
            LearningGoal goal = invocation.getArgument(0);
            if (goal.getId() == null) goal.setId(ids.getAndIncrement());
            if (goal.getCreatedAt() == null) goal.setCreatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
            goal.setUpdatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
            return goal;
        });
    }

    private LearningGoal goal(Long id, UserAccount user, GoalType goalType, FocusSkill focusSkill) {
        LearningGoal goal = new LearningGoal(
                user,
                goalType,
                KoreanLevel.BEGINNER,
                KoreanLevel.ELEMENTARY,
                null,
                30,
                null,
                focusSkill
        );
        goal.setId(id);
        goal.setActive(true);
        goal.setCreatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
        goal.setUpdatedAt(LocalDateTime.parse("2026-07-17T00:00:00"));
        return goal;
    }

    private UserAccount user(Long id) {
        UserAccount user = new UserAccount("student" + id + "@example.com", "hash", "Nguyễn Minh");
        user.setId(id);
        return user;
    }
}

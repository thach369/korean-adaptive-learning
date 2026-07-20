package com.koreanlearning.roadmap;

import static org.assertj.core.api.Assertions.assertThat;

import com.koreanlearning.user.UserAccount;
import org.junit.jupiter.api.Test;

class RoadmapDayProgressTest {

    @Test
    void availableDayOnlyBecomesInProgressAfterExplicitStart() {
        UserAccount user = new UserAccount("roadmap-state@example.com", "hash", "Learner");
        RoadmapTemplate template = new RoadmapTemplate("topik_i_7_day", "7 ngày", "Demo", "TOPIK_I", 7, 20);
        RoadmapPlan plan = new RoadmapPlan(user, template);
        RoadmapDayTemplate day = new RoadmapDayTemplate(template, 1, "Ngày 1", "Demo", "Nghe", 20);
        RoadmapDayProgress progress = new RoadmapDayProgress(plan, day, RoadmapDayStatus.AVAILABLE);

        assertThat(progress.getStatus()).isEqualTo(RoadmapDayStatus.AVAILABLE);

        progress.start();

        assertThat(progress.getStatus()).isEqualTo(RoadmapDayStatus.IN_PROGRESS);
        assertThat(progress.getStartedAt()).isNotNull();
    }
}

package com.koreanlearning.writing;

import com.koreanlearning.errornotebook.ErrorEntry;
import com.koreanlearning.errornotebook.ErrorEntryRepository;
import com.koreanlearning.learnerprofile.LearnerSkillProfileRepository;
import com.koreanlearning.writing.dto.WritingPromptResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WritingPromptService {

    private static final List<WritingPromptResponse> PROMPTS = List.of(
            prompt("self-intro-1", WritingTopic.SELF_INTRODUCTION, "Giới thiệu bản thân", List.of("PRESENT_TENSE"), "Viết một câu giới thiệu tên hoặc nghề nghiệp của bạn.", "저", "이름", "학생"),
            prompt("family-1", WritingTopic.FAMILY, "Gia đình", List.of("PARTICLE_EUN_NEUN"), "Viết một câu giới thiệu một người trong gia đình.", "가족", "어머니", "아버지"),
            prompt("school-1", WritingTopic.SCHOOL, "Trường học", List.of("PARTICLE_E_ESEO"), "Viết một câu nói bạn học ở đâu.", "저", "학교", "공부하다"),
            prompt("work-1", WritingTopic.WORK, "Công việc", List.of("PRESENT_TENSE"), "Viết một câu nói bạn hoặc người quen làm việc ở đâu.", "회사", "일하다", "친구"),
            prompt("daily-life-1", WritingTopic.DAILY_LIFE, "Sinh hoạt hằng ngày", List.of("PRESENT_TENSE"), "Viết một câu về hoạt động bạn thường làm mỗi ngày.", "매일", "아침", "운동하다"),
            prompt("hobby-1", WritingTopic.HOBBY, "Sở thích", List.of("PARTICLE_EUL_REUL"), "Viết một câu nói về sở thích của bạn.", "취미", "좋아하다", "음악"),
            prompt("food-1", WritingTopic.FOOD, "Ăn uống", List.of("PAST_TENSE"), "Viết một câu về món bạn đã ăn hôm qua.", "어제", "음식", "먹다")
    );

    private final ErrorEntryRepository errorEntryRepository;
    private final LearnerSkillProfileRepository profileRepository;

    public WritingPromptService(
            ErrorEntryRepository errorEntryRepository,
            LearnerSkillProfileRepository profileRepository
    ) {
        this.errorEntryRepository = errorEntryRepository;
        this.profileRepository = profileRepository;
    }

    public List<WritingPromptResponse> getPrompts() {
        return PROMPTS;
    }

    public WritingPromptResponse getSuggestedPrompt(Long userId, WritingTopic topic) {
        if (topic != null) {
            return PROMPTS.stream().filter(item -> item.topic() == topic).findFirst().orElse(PROMPTS.getFirst());
        }

        WritingPromptResponse fromError = errorEntryRepository.findByUserIdOrderByLastOccurredAtDesc(userId).stream()
                .map(this::promptForError)
                .filter(item -> item != null)
                .findFirst()
                .orElse(null);
        if (fromError != null) return fromError;

        WritingPromptResponse fromWeakSkill = profileRepository.findByUserId(userId).stream()
                .filter(profile -> profile.getSkill() != null)
                .sorted((left, right) -> Double.compare(score(left.getMasteryScore()), score(right.getMasteryScore())))
                .map(profile -> promptForSkillCode(profile.getSkill().getCode()))
                .filter(item -> item != null)
                .findFirst()
                .orElse(null);
        if (fromWeakSkill != null) return fromWeakSkill;

        return PROMPTS.get(Math.floorMod(LocalDate.now().getDayOfYear(), PROMPTS.size()));
    }

    private WritingPromptResponse promptForError(ErrorEntry error) {
        return error.getSkill() == null ? null : promptForSkillCode(error.getSkill().getCode());
    }

    private WritingPromptResponse promptForSkillCode(String skillCode) {
        if (skillCode == null) return null;
        String tag = skillCode.trim().toUpperCase(Locale.ROOT);
        return PROMPTS.stream().filter(item -> item.grammarTags().contains(tag)).findFirst().orElse(null);
    }

    private double score(Double value) {
        return value == null ? 50.0 : value;
    }

    private static WritingPromptResponse prompt(
            String id,
            WritingTopic topic,
            String topicLabel,
            List<String> grammarTags,
            String prompt,
            String... suggestedWords
    ) {
        return new WritingPromptResponse(id, topic, topicLabel, "TOPIK_1", grammarTags, prompt, List.of(suggestedWords));
    }
}

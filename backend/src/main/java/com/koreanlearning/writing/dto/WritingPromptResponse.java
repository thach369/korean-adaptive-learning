package com.koreanlearning.writing.dto;

import com.koreanlearning.writing.WritingTopic;
import java.util.List;

public record WritingPromptResponse(
        String id,
        WritingTopic topic,
        String topicLabel,
        String level,
        List<String> grammarTags,
        String prompt,
        List<String> suggestedWords
) {
}

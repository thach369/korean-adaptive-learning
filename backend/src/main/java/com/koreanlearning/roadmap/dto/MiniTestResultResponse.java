package com.koreanlearning.roadmap.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MiniTestResultResponse(
        Long id, int listeningCorrect, int listeningTotal, int readingCorrect, int readingTotal,
        int totalCorrect, int totalQuestions, double accuracy, LocalDateTime submittedAt,
        List<String> strengths, List<String> needsImprovement, List<RoadmapAnswerFeedback> answers
) {}

package com.koreanlearning.roadmap.dto;

public record RoadmapAnswerFeedback(
        Long questionId, String selectedAnswer, boolean correct, String correctAnswer,
        String explanation, String skill, String questionType
) {}

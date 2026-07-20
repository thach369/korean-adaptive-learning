package com.koreanlearning.recommendation;

import org.springframework.stereotype.Component;

@Component
public class RecommendationActionResolver {

    public RecommendationAction resolve(Recommendation recommendation) {
        String label = recommendation.getType() == RecommendationType.PRACTICE_ERROR
                ? "Luyện lỗi này"
                : "Luyện ngay";
        String path = "/practice/session?source=recommendation&recommendationId=" + recommendation.getId();
        return new RecommendationAction(label, path, 5);
    }

    public record RecommendationAction(String label, String path, Integer estimatedMinutes) {
    }
}

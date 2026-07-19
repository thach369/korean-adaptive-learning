package com.koreanlearning.learnerprofile;

import java.util.Locale;
import java.util.Optional;

public enum CompetencySkill {
    LISTENING("Nghe", "PRIMARY"),
    SPEAKING("Nói", "PRIMARY"),
    READING("Đọc", "PRIMARY"),
    WRITING("Viết", "PRIMARY"),
    VOCABULARY("Từ vựng", "FOUNDATION"),
    GRAMMAR("Ngữ pháp", "FOUNDATION"),
    PRONUNCIATION("Phát âm", "FOUNDATION");

    private final String displayName;
    private final String category;

    CompetencySkill(String displayName, String category) {
        this.displayName = displayName;
        this.category = category;
    }

    public String displayName() { return displayName; }
    public String category() { return category; }
    public String skillCode() { return "competency_" + name().toLowerCase(Locale.ROOT); }

    public static Optional<CompetencySkill> fromTag(String tag) {
        if (tag == null || tag.isBlank()) return Optional.empty();
        try {
            return Optional.of(valueOf(tag.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}

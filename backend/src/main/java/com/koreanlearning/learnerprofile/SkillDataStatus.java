package com.koreanlearning.learnerprofile;

public enum SkillDataStatus {
    NOT_ASSESSED("Chưa được đánh giá"),
    INITIAL_DATA("Dữ liệu ban đầu"),
    SUFFICIENT_DATA("Đủ dữ liệu đánh giá");

    private final String displayName;

    SkillDataStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}

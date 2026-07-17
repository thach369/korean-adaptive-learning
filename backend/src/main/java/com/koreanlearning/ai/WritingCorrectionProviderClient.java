package com.koreanlearning.ai;

public interface WritingCorrectionProviderClient {

    WritingCorrectionResult correct(Long userId, String text);
}

package com.koreanlearning.ai;

import com.koreanlearning.writing.WritingCorrectionProvider;
import com.koreanlearning.writing.WritingErrorType;
import com.koreanlearning.writing.WritingAnalysisStatus;
import org.springframework.stereotype.Component;

@Component
public class MockWritingCorrectionProviderClient implements WritingCorrectionProviderClient {

    private static final String LOCATION_ERROR = "학교에 공부";
    private static final String LOCATION_CORRECTION = "학교에서 공부";
    private static final String YESTERDAY = "어제";
    private static final String PRESENT_EAT = "먹어요";
    private static final String PAST_EAT = "먹었어요";

    @Override
    public WritingCorrectionResult correct(Long userId, String text) {
        if (text.contains(LOCATION_ERROR)) {
            return new WritingCorrectionResult(
                    text.replace(LOCATION_ERROR, LOCATION_CORRECTION),
                    WritingAnalysisStatus.ERROR_DETECTED,
                    WritingErrorType.PARTICLE_ERROR,
                    "particle_e_eseo",
                    "Khi hành động diễn ra tại một địa điểm, tiếng Hàn thường dùng 에서 thay vì 에.",
                    0.95,
                    WritingCorrectionProvider.MOCK
            );
        }

        if (text.contains(YESTERDAY) && text.contains(PRESENT_EAT)) {
            return new WritingCorrectionResult(
                    text.replace(PRESENT_EAT, PAST_EAT),
                    WritingAnalysisStatus.ERROR_DETECTED,
                    WritingErrorType.TENSE_ERROR,
                    "past_tense",
                    "어제 là dấu hiệu thời gian quá khứ, nên động từ cần chia ở thì quá khứ.",
                    0.9,
                    WritingCorrectionProvider.MOCK
            );
        }

        if (text.contains(LOCATION_CORRECTION)) {
            return new WritingCorrectionResult(
                    text,
                    WritingAnalysisStatus.CORRECT,
                    WritingErrorType.NO_ERROR,
                    "particle_e_eseo",
                    "Câu đã dùng 에서 phù hợp để diễn tả nơi hành động học diễn ra.",
                    0.9,
                    WritingCorrectionProvider.MOCK
            );
        }

        if (text.contains(YESTERDAY) && text.contains(PAST_EAT)) {
            return new WritingCorrectionResult(
                    text,
                    WritingAnalysisStatus.CORRECT,
                    WritingErrorType.NO_ERROR,
                    "past_tense",
                    "Câu đã dùng dạng quá khứ phù hợp với mốc thời gian 어제.",
                    0.9,
                    WritingCorrectionProvider.MOCK
            );
        }

        return new WritingCorrectionResult(
                null,
                WritingAnalysisStatus.UNABLE_TO_ANALYZE,
                WritingErrorType.UNKNOWN,
                null,
                "Trợ lý chưa thể phân tích chắc chắn câu này. Hãy thử viết một câu ngắn hơn hoặc chọn đề có hướng dẫn.",
                null,
                WritingCorrectionProvider.MOCK
        );
    }
}

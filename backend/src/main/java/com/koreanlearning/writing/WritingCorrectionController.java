package com.koreanlearning.writing;

import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import com.koreanlearning.writing.dto.WritingCorrectionResponse;
import com.koreanlearning.writing.dto.WritingSubmissionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/writing")
@Tag(name = "Writing Correction", description = "Mock correction for Korean writing submissions")
public class WritingCorrectionController {

    private final WritingCorrectionService writingCorrectionService;

    public WritingCorrectionController(WritingCorrectionService writingCorrectionService) {
        this.writingCorrectionService = writingCorrectionService;
    }

    @PostMapping("/corrections")
    @Operation(summary = "Correct a Korean sentence using the mock provider")
    public WritingCorrectionResponse correctWriting(@Valid @RequestBody WritingCorrectionRequest request) {
        return writingCorrectionService.correctWriting(request);
    }

    @GetMapping("/users/{userId}/submissions")
    @Operation(summary = "Get writing submission history of a user")
    public List<WritingSubmissionResponse> getSubmissionsByUser(@PathVariable Long userId) {
        return writingCorrectionService.getSubmissionsByUser(userId);
    }
}

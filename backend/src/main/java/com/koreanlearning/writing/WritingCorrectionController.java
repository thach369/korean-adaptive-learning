package com.koreanlearning.writing;

import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import com.koreanlearning.writing.dto.MyWritingCorrectionRequest;
import com.koreanlearning.writing.dto.WritingCorrectionResponse;
import com.koreanlearning.writing.dto.WritingSubmissionResponse;
import com.koreanlearning.writing.dto.WritingPromptResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import com.koreanlearning.security.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/writing")
@Tag(name = "Writing Correction", description = "Mock correction for Korean writing submissions")
public class WritingCorrectionController {

    private final WritingCorrectionService writingCorrectionService;
    private final CurrentUserService currentUserService;

    public WritingCorrectionController(
            WritingCorrectionService writingCorrectionService,
            CurrentUserService currentUserService
    ) {
        this.writingCorrectionService = writingCorrectionService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/me/corrections")
    @Operation(summary = "Correct a Korean sentence for the current user")
    public WritingCorrectionResponse correctMyWriting(
            Authentication authentication,
            @Valid @RequestBody MyWritingCorrectionRequest request
    ) {
        return writingCorrectionService.correctWriting(new WritingCorrectionRequest(
                currentUserService.getCurrentUserId(authentication),
                request.text()
        ));
    }

    @GetMapping("/me/submissions")
    @Operation(summary = "Get writing submission history of the current user")
    public List<WritingSubmissionResponse> getMySubmissions(Authentication authentication) {
        return writingCorrectionService.getSubmissionsByUser(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/prompts")
    @Operation(summary = "Get the structured writing prompt bank")
    public List<WritingPromptResponse> getPrompts() {
        return writingCorrectionService.getPrompts();
    }

    @GetMapping("/me/prompts/suggested")
    @Operation(summary = "Get a writing prompt suggested for the current user")
    public WritingPromptResponse getSuggestedPrompt(
            Authentication authentication,
            @RequestParam(required = false) WritingTopic topic
    ) {
        return writingCorrectionService.getSuggestedPrompt(
                currentUserService.getCurrentUserId(authentication),
                topic
        );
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

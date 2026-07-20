package com.koreanlearning.review;

import com.koreanlearning.review.dto.ReviewSessionResponse;
import com.koreanlearning.review.dto.StartReviewRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerResponse;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Smart Review", description = "Personalized review sessions from errors and weak skills")
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUserService;

    public ReviewController(ReviewService reviewService, CurrentUserService currentUserService) {
        this.reviewService = reviewService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/me/start")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start or return the current Smart Review session")
    public ReviewSessionResponse startReview(
            Authentication authentication,
            @Valid @RequestBody StartReviewRequest request
    ) {
        return reviewService.startReview(currentUserService.getCurrentUserId(authentication), request);
    }

    @GetMapping("/me/current")
    @Operation(summary = "Get the current in-progress review session")
    public ReviewSessionResponse getCurrentReview(Authentication authentication) {
        return reviewService.getCurrentReview(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/sessions/{sessionId}")
    @Operation(summary = "Get a review session owned by the current user")
    public ReviewSessionResponse getReviewSession(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {
        return reviewService.getReviewSession(currentUserService.getCurrentUserId(authentication), sessionId);
    }

    @PostMapping("/me/sessions/{sessionId}/items/{itemId}/answer")
    @Operation(summary = "Submit an answer for a review item")
    public SubmitReviewAnswerResponse submitAnswer(
            Authentication authentication,
            @PathVariable Long sessionId,
            @PathVariable Long itemId,
            @Valid @RequestBody SubmitReviewAnswerRequest request
    ) {
        return reviewService.submitAnswer(
                currentUserService.getCurrentUserId(authentication),
                sessionId,
                itemId,
                request
        );
    }

    @PostMapping("/me/sessions/{sessionId}/items/{itemId}/skip")
    @Operation(summary = "Skip an unanswered review item without adding skill evidence")
    public ReviewSessionResponse skipItem(
            Authentication authentication,
            @PathVariable Long sessionId,
            @PathVariable Long itemId
    ) {
        return reviewService.skipItem(currentUserService.getCurrentUserId(authentication), sessionId, itemId);
    }

    @PostMapping("/me/sessions/{sessionId}/complete")
    @Operation(summary = "Complete a review session")
    public ReviewSessionResponse completeReview(Authentication authentication, @PathVariable Long sessionId) {
        return reviewService.completeReview(currentUserService.getCurrentUserId(authentication), sessionId);
    }

    @PostMapping("/me/sessions/{sessionId}/cancel")
    @Operation(summary = "Cancel a review session")
    public ReviewSessionResponse cancelReview(Authentication authentication, @PathVariable Long sessionId) {
        return reviewService.cancelReview(currentUserService.getCurrentUserId(authentication), sessionId);
    }
}

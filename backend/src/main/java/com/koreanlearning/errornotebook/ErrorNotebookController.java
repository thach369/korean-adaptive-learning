package com.koreanlearning.errornotebook;

import com.koreanlearning.errornotebook.dto.CreateErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.CreateMyErrorEntryRequest;
import com.koreanlearning.errornotebook.dto.ErrorEntryResponse;
import com.koreanlearning.errornotebook.dto.UpdateErrorStatusRequest;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/errors")
@Tag(name = "Error Notebook", description = "Track learner errors from quiz, writing and tutor interactions")
public class ErrorNotebookController {

    private final ErrorNotebookService errorNotebookService;
    private final CurrentUserService currentUserService;

    public ErrorNotebookController(
            ErrorNotebookService errorNotebookService,
            CurrentUserService currentUserService
    ) {
        this.errorNotebookService = errorNotebookService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/me")
    @Operation(summary = "Record an error for the current user")
    ResponseEntity<ErrorEntryResponse> recordMyError(
            Authentication authentication,
            @Valid @RequestBody CreateMyErrorEntryRequest request
    ) {
        CreateErrorEntryRequest serviceRequest = new CreateErrorEntryRequest(
                currentUserService.getCurrentUserId(authentication),
                request.skillId(),
                request.sourceType(),
                request.sourceId(),
                request.originalText(),
                request.correctedText(),
                request.errorType(),
                request.explanationVi(),
                request.severity()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(errorNotebookService.recordError(serviceRequest));
    }

    @GetMapping("/me")
    @Operation(summary = "Get all errors of the current user")
    List<ErrorEntryResponse> getMyErrors(Authentication authentication) {
        return errorNotebookService.getErrorsByUser(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/status/{status}")
    @Operation(summary = "Get current user's errors by status")
    List<ErrorEntryResponse> getMyErrorsByStatus(
            Authentication authentication,
            @PathVariable ErrorStatus status
    ) {
        return errorNotebookService.getErrorsByUserAndStatus(currentUserService.getCurrentUserId(authentication), status);
    }

    @GetMapping("/me/skills/{skillId}")
    @Operation(summary = "Get current user's errors by skill")
    List<ErrorEntryResponse> getMyErrorsBySkill(
            Authentication authentication,
            @PathVariable Long skillId
    ) {
        return errorNotebookService.getErrorsByUserAndSkill(currentUserService.getCurrentUserId(authentication), skillId);
    }

    @PostMapping
    @Operation(summary = "Record an error entry")
    ResponseEntity<ErrorEntryResponse> recordError(@Valid @RequestBody CreateErrorEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(errorNotebookService.recordError(request));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get all errors of a user")
    List<ErrorEntryResponse> getErrorsByUser(@PathVariable Long userId) {
        return errorNotebookService.getErrorsByUser(userId);
    }

    @GetMapping("/users/{userId}/status/{status}")
    @Operation(summary = "Get errors of a user by status")
    List<ErrorEntryResponse> getErrorsByUserAndStatus(
            @PathVariable Long userId,
            @PathVariable ErrorStatus status
    ) {
        return errorNotebookService.getErrorsByUserAndStatus(userId, status);
    }

    @GetMapping("/users/{userId}/skills/{skillId}")
    @Operation(summary = "Get errors of a user by skill")
    List<ErrorEntryResponse> getErrorsByUserAndSkill(
            @PathVariable Long userId,
            @PathVariable Long skillId
    ) {
        return errorNotebookService.getErrorsByUserAndSkill(userId, skillId);
    }

    @PatchMapping("/{errorId}/status")
    @Operation(summary = "Update an error status")
    ErrorEntryResponse updateStatus(
            @PathVariable Long errorId,
            @Valid @RequestBody UpdateErrorStatusRequest request
    ) {
        return errorNotebookService.updateStatus(errorId, request);
    }

    @PatchMapping("/{errorId}/resolve")
    @Operation(summary = "Mark an error as resolved")
    ErrorEntryResponse markResolved(@PathVariable Long errorId) {
        return errorNotebookService.markResolved(errorId);
    }

    @DeleteMapping("/{errorId}")
    @Operation(summary = "Soft-delete an error by setting status to IGNORED")
    ResponseEntity<Void> deleteError(@PathVariable Long errorId) {
        errorNotebookService.deleteError(errorId);
        return ResponseEntity.noContent().build();
    }
}

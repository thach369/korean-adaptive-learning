package com.koreanlearning.quiz;

import com.koreanlearning.quiz.dto.CompleteQuizSessionResponse;
import com.koreanlearning.quiz.dto.CreateQuizSessionRequest;
import com.koreanlearning.quiz.dto.CreateMyQuizSessionRequest;
import com.koreanlearning.quiz.dto.NextQuestionResponse;
import com.koreanlearning.quiz.dto.QuizAnswerResultResponse;
import com.koreanlearning.quiz.dto.QuizSessionResponse;
import com.koreanlearning.quiz.dto.SubmitQuizAnswerRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import com.koreanlearning.security.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/quiz-sessions")
@Tag(name = "Adaptive Quiz", description = "Create quiz sessions, select questions and submit answers")
public class QuizController {

    private final QuizService quizService;
    private final CurrentUserService currentUserService;

    public QuizController(QuizService quizService, CurrentUserService currentUserService) {
        this.quizService = quizService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/me")
    @Operation(summary = "Create a quiz session for the current user")
    ResponseEntity<QuizSessionResponse> createMySession(
            Authentication authentication,
            @Valid @RequestBody CreateMyQuizSessionRequest request
    ) {
        CreateQuizSessionRequest serviceRequest = new CreateQuizSessionRequest(
                currentUserService.getCurrentUserId(authentication),
                request.purpose()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createSession(serviceRequest));
    }

    @GetMapping("/me")
    @Operation(summary = "Get quiz sessions of the current user")
    List<QuizSessionResponse> getMySessions(Authentication authentication) {
        return quizService.getSessionsByUser(currentUserService.getCurrentUserId(authentication));
    }

    @PostMapping
    @Operation(summary = "Create a quiz session")
    ResponseEntity<QuizSessionResponse> createSession(@Valid @RequestBody CreateQuizSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createSession(request));
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get a quiz session")
    QuizSessionResponse getSession(@PathVariable Long sessionId) {
        return quizService.getSession(sessionId);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get quiz sessions of a user")
    List<QuizSessionResponse> getSessionsByUser(@PathVariable Long userId) {
        return quizService.getSessionsByUser(userId);
    }

    @GetMapping("/{sessionId}/next-question")
    @Operation(summary = "Get next adaptive question")
    NextQuestionResponse getNextQuestion(@PathVariable Long sessionId) {
        return quizService.getNextQuestion(sessionId);
    }

    @PostMapping("/{sessionId}/answers")
    @Operation(summary = "Submit an answer")
    QuizAnswerResultResponse submitAnswer(
            @PathVariable Long sessionId,
            @Valid @RequestBody SubmitQuizAnswerRequest request
    ) {
        return quizService.submitAnswer(sessionId, request);
    }

    @PostMapping("/{sessionId}/complete")
    @Operation(summary = "Complete a quiz session")
    CompleteQuizSessionResponse completeSession(@PathVariable Long sessionId) {
        return quizService.completeSession(sessionId);
    }
}

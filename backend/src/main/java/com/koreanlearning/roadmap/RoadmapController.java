package com.koreanlearning.roadmap;

import com.koreanlearning.roadmap.dto.*;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/roadmaps")
@Tag(name = "TOPIK Roadmap", description = "Free seven-day TOPIK I review roadmap")
public class RoadmapController {
    private final RoadmapService service;
    private final RoadmapQuestionService questionService;
    private final CurrentUserService currentUserService;
    public RoadmapController(RoadmapService service, RoadmapQuestionService questionService, CurrentUserService currentUserService) { this.service = service; this.questionService = questionService; this.currentUserService = currentUserService; }

    @GetMapping("/topik-i-7-day") @Operation(summary = "Get seven-day roadmap introduction and current progress")
    public RoadmapOverviewResponse overview(Authentication auth) { return service.getOverview(currentUserService.getCurrentUserId(auth)); }
    @PostMapping("/topik-i-7-day/start") @Operation(summary = "Start the seven-day roadmap; idempotent for an existing plan")
    public RoadmapOverviewResponse start(Authentication auth) { return service.start(currentUserService.getCurrentUserId(auth)); }
    @GetMapping("/me/current") @Operation(summary = "Get the learner's current roadmap")
    public RoadmapOverviewResponse current(Authentication auth) { return service.getCurrent(currentUserService.getCurrentUserId(auth)); }
    @GetMapping("/me/days/{dayNumber}") @Operation(summary = "Get an accessible roadmap day")
    public RoadmapDayResponse day(Authentication auth, @PathVariable int dayNumber) { return service.getDay(currentUserService.getCurrentUserId(auth), dayNumber); }
    @PostMapping("/me/days/{dayNumber}/start") @Operation(summary = "Start or resume an accessible roadmap day")
    public RoadmapDayResponse startDay(Authentication auth, @PathVariable int dayNumber) { return service.startDay(currentUserService.getCurrentUserId(auth), dayNumber); }
    @PostMapping("/me/days/{dayNumber}/complete") @Operation(summary = "Complete a roadmap day and unlock the next day")
    public RoadmapOverviewResponse completeDay(Authentication auth, @PathVariable int dayNumber, @Valid @RequestBody CompleteRoadmapDayRequest request) { return service.completeDay(currentUserService.getCurrentUserId(auth), dayNumber, request); }
    @GetMapping("/me/days/{dayNumber}/questions") @Operation(summary = "Get questions for an accessible roadmap day without correct answers")
    public java.util.List<RoadmapQuestionResponse> questions(Authentication auth, @PathVariable int dayNumber) { return questionService.getQuestions(currentUserService.getCurrentUserId(auth), dayNumber); }
    @PostMapping("/me/days/{dayNumber}/answers") @Operation(summary = "Submit one practice answer and receive feedback")
    public RoadmapAnswerFeedback answer(Authentication auth, @PathVariable int dayNumber, @Valid @RequestBody SubmitRoadmapAnswerRequest request) { return questionService.answer(currentUserService.getCurrentUserId(auth), dayNumber, request); }
    @PostMapping("/me/mini-test/submit") @Operation(summary = "Submit the complete Mini Test and receive results")
    public MiniTestResultResponse submitMiniTest(Authentication auth, @Valid @RequestBody SubmitMiniTestRequest request) { return questionService.submitMiniTest(currentUserService.getCurrentUserId(auth), request); }
    @GetMapping("/me/mini-test/result") @Operation(summary = "Get the learner's latest seven-day Mini Test result")
    public MiniTestResultResponse miniTestResult(Authentication auth) { return questionService.getMiniTestResult(currentUserService.getCurrentUserId(auth)); }
}

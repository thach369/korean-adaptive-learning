package com.koreanlearning.course;

import com.koreanlearning.course.dto.CompleteLessonRequest;
import com.koreanlearning.course.dto.LearningLevelResponse;
import com.koreanlearning.course.dto.LessonDetailResponse;
import com.koreanlearning.course.dto.LessonProgressResponse;
import com.koreanlearning.course.dto.RoadmapResponse;
import com.koreanlearning.course.dto.SelectLearningLevelRequest;
import com.koreanlearning.course.dto.UpdateLessonProgressRequest;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learning/me")
@Tag(name = "TOPIK Learning", description = "Current learner level, roadmap and lesson progress")
public class CourseLearningController {

    private final CourseLearningService courseLearningService;
    private final CurrentUserService currentUserService;

    public CourseLearningController(
            CourseLearningService courseLearningService,
            CurrentUserService currentUserService
    ) {
        this.courseLearningService = courseLearningService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/level")
    @Operation(summary = "Get the current learner's selected TOPIK level")
    public LearningLevelResponse getLevel(Authentication authentication) {
        return courseLearningService.getSelectedLevel(currentUserService.getCurrentUserId(authentication));
    }

    @PutMapping("/level")
    @Operation(summary = "Select TOPIK level for the current learner")
    public LearningLevelResponse selectLevel(
            Authentication authentication,
            @Valid @RequestBody SelectLearningLevelRequest request
    ) {
        return courseLearningService.selectLevel(currentUserService.getCurrentUserId(authentication), request);
    }

    @GetMapping("/roadmap")
    @Operation(summary = "Get the current learner's course roadmap")
    public RoadmapResponse getRoadmap(Authentication authentication) {
        return courseLearningService.getRoadmap(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/courses/topik-i/level-1")
    @Operation(summary = "Get TOPIK I level 1 course structure and current lesson progress")
    public RoadmapResponse getTopikOneLevelOneCourse(Authentication authentication) {
        return courseLearningService.getRoadmap(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/lessons/{lessonId}")
    @Operation(summary = "Get an accessible lesson; premium and prerequisite locks are enforced")
    public LessonDetailResponse getLesson(Authentication authentication, @PathVariable Long lessonId) {
        return courseLearningService.getLesson(currentUserService.getCurrentUserId(authentication), lessonId);
    }

    @PostMapping("/lessons/{lessonId}/start")
    @Operation(summary = "Start or resume a lesson")
    public LessonProgressResponse startLesson(Authentication authentication, @PathVariable Long lessonId) {
        return courseLearningService.startLesson(currentUserService.getCurrentUserId(authentication), lessonId);
    }

    @PutMapping("/lessons/{lessonId}/progress")
    @Operation(summary = "Save current lesson step and exercise score")
    public LessonProgressResponse updateProgress(
            Authentication authentication,
            @PathVariable Long lessonId,
            @Valid @RequestBody UpdateLessonProgressRequest request
    ) {
        return courseLearningService.updateProgress(
                currentUserService.getCurrentUserId(authentication), lessonId, request
        );
    }

    @PostMapping("/lessons/{lessonId}/complete")
    @Operation(summary = "Complete a lesson and persist the final score")
    public LessonProgressResponse completeLesson(
            Authentication authentication,
            @PathVariable Long lessonId,
            @Valid @RequestBody CompleteLessonRequest request
    ) {
        return courseLearningService.completeLesson(
                currentUserService.getCurrentUserId(authentication), lessonId, request
        );
    }
}

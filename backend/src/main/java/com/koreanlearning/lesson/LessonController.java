package com.koreanlearning.lesson;

import com.koreanlearning.lesson.dto.AddLessonSkillRequest;
import com.koreanlearning.lesson.dto.CreateLessonRequest;
import com.koreanlearning.lesson.dto.LessonResponse;
import com.koreanlearning.lesson.dto.LessonSkillResponse;
import com.koreanlearning.lesson.dto.UpdateLessonRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lessons")
@Tag(name = "Lesson Bank", description = "Manage Korean lessons and skill mappings")
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @PostMapping
    @Operation(summary = "Create a lesson")
    ResponseEntity<LessonResponse> createLesson(@Valid @RequestBody CreateLessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lessonService.createLesson(request));
    }

    @GetMapping
    @Operation(summary = "Get all lessons")
    List<LessonResponse> getAllLessons() {
        return lessonService.getAllLessons();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a lesson by id")
    LessonResponse getLessonById(@PathVariable Long id) {
        return lessonService.getLessonById(id);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get a lesson by code")
    LessonResponse getLessonByCode(@PathVariable String code) {
        return lessonService.getLessonByCode(code);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a lesson")
    LessonResponse updateLesson(@PathVariable Long id, @Valid @RequestBody UpdateLessonRequest request) {
        return lessonService.updateLesson(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a lesson by setting active to false")
    ResponseEntity<Void> deactivateLesson(@PathVariable Long id) {
        lessonService.deactivateLesson(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/skills")
    @Operation(summary = "Attach a skill to a lesson")
    ResponseEntity<LessonSkillResponse> addSkillToLesson(
            @PathVariable Long id,
            @Valid @RequestBody AddLessonSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lessonService.addSkillToLesson(id, request));
    }

    @GetMapping("/{id}/skills")
    @Operation(summary = "Get skills attached to a lesson")
    List<LessonSkillResponse> getLessonSkills(@PathVariable Long id) {
        return lessonService.getLessonSkills(id);
    }

    @DeleteMapping("/{id}/skills/{skillId}")
    @Operation(summary = "Remove a skill from a lesson")
    ResponseEntity<Void> removeSkillFromLesson(
            @PathVariable Long id,
            @PathVariable Long skillId
    ) {
        lessonService.removeSkillFromLesson(id, skillId);
        return ResponseEntity.noContent().build();
    }
}

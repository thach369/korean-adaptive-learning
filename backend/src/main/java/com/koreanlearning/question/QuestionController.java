package com.koreanlearning.question;

import com.koreanlearning.question.dto.AddQuestionSkillRequest;
import com.koreanlearning.question.dto.CreateQuestionRequest;
import com.koreanlearning.question.dto.QuestionResponse;
import com.koreanlearning.question.dto.QuestionSkillResponse;
import com.koreanlearning.question.dto.UpdateQuestionRequest;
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
@RequestMapping("/api/v1/questions")
@Tag(name = "Question Bank", description = "Manage Korean questions, options and skill mappings")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    @Operation(summary = "Create a question")
    ResponseEntity<QuestionResponse> createQuestion(@Valid @RequestBody CreateQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.createQuestion(request));
    }

    @GetMapping
    @Operation(summary = "Get all questions")
    List<QuestionResponse> getAllQuestions() {
        return questionService.getAllQuestions();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a question by id")
    QuestionResponse getQuestionById(@PathVariable Long id) {
        return questionService.getQuestionById(id);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get a question by code")
    QuestionResponse getQuestionByCode(@PathVariable String code) {
        return questionService.getQuestionByCode(code);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a question")
    QuestionResponse updateQuestion(@PathVariable Long id, @Valid @RequestBody UpdateQuestionRequest request) {
        return questionService.updateQuestion(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a question by setting active to false")
    ResponseEntity<Void> deactivateQuestion(@PathVariable Long id) {
        questionService.deactivateQuestion(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/skills")
    @Operation(summary = "Attach a skill to a question")
    ResponseEntity<QuestionSkillResponse> addSkillToQuestion(
            @PathVariable Long id,
            @Valid @RequestBody AddQuestionSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.addSkillToQuestion(id, request));
    }

    @GetMapping("/{id}/skills")
    @Operation(summary = "Get skills attached to a question")
    List<QuestionSkillResponse> getQuestionSkills(@PathVariable Long id) {
        return questionService.getQuestionSkills(id);
    }

    @DeleteMapping("/{id}/skills/{skillId}")
    @Operation(summary = "Remove a skill from a question")
    ResponseEntity<Void> removeSkillFromQuestion(
            @PathVariable Long id,
            @PathVariable Long skillId
    ) {
        questionService.removeSkillFromQuestion(id, skillId);
        return ResponseEntity.noContent().build();
    }
}

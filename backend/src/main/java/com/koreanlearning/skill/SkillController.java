package com.koreanlearning.skill;

import com.koreanlearning.skill.dto.AddPrerequisiteRequest;
import com.koreanlearning.skill.dto.CreateSkillRequest;
import com.koreanlearning.skill.dto.SkillPrerequisiteResponse;
import com.koreanlearning.skill.dto.SkillResponse;
import com.koreanlearning.skill.dto.UpdateSkillRequest;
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
@RequestMapping("/api/v1/skills")
@Tag(name = "Skill Graph", description = "Manage Korean skills and prerequisite relationships")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @PostMapping
    @Operation(summary = "Create a skill")
    ResponseEntity<SkillResponse> createSkill(@Valid @RequestBody CreateSkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(skillService.createSkill(request));
    }

    @GetMapping
    @Operation(summary = "Get all skills")
    List<SkillResponse> getAllSkills() {
        return skillService.getAllSkills();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a skill by id")
    SkillResponse getSkillById(@PathVariable Long id) {
        return skillService.getSkillById(id);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get a skill by code")
    SkillResponse getSkillByCode(@PathVariable String code) {
        return skillService.getSkillByCode(code);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a skill")
    SkillResponse updateSkill(@PathVariable Long id, @Valid @RequestBody UpdateSkillRequest request) {
        return skillService.updateSkill(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a skill by setting active to false")
    ResponseEntity<Void> deactivateSkill(@PathVariable Long id) {
        skillService.deactivateSkill(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/prerequisites")
    @Operation(summary = "Add a prerequisite to a skill")
    ResponseEntity<SkillPrerequisiteResponse> addPrerequisite(
            @PathVariable Long id,
            @Valid @RequestBody AddPrerequisiteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(skillService.addPrerequisite(id, request));
    }

    @GetMapping("/{id}/prerequisites")
    @Operation(summary = "Get prerequisites of a skill")
    List<SkillPrerequisiteResponse> getPrerequisites(@PathVariable Long id) {
        return skillService.getPrerequisites(id);
    }

    @DeleteMapping("/{id}/prerequisites/{prerequisiteId}")
    @Operation(summary = "Remove a prerequisite relationship")
    ResponseEntity<Void> removePrerequisite(
            @PathVariable Long id,
            @PathVariable Long prerequisiteId
    ) {
        skillService.removePrerequisite(id, prerequisiteId);
        return ResponseEntity.noContent().build();
    }
}

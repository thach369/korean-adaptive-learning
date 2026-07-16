package com.koreanlearning.skill;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.skill.dto.AddPrerequisiteRequest;
import com.koreanlearning.skill.dto.CreateSkillRequest;
import com.koreanlearning.skill.dto.SkillPrerequisiteResponse;
import com.koreanlearning.skill.dto.SkillResponse;
import com.koreanlearning.skill.dto.UpdateSkillRequest;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SkillService {

    private final SkillRepository skillRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;

    public SkillService(
            SkillRepository skillRepository,
            SkillPrerequisiteRepository prerequisiteRepository
    ) {
        this.skillRepository = skillRepository;
        this.prerequisiteRepository = prerequisiteRepository;
    }

    @Transactional
    public SkillResponse createSkill(CreateSkillRequest request) {
        String code = normalizeCode(request.code());
        if (skillRepository.existsByCode(code)) {
            throw new BadRequestException("Mã skill '" + code + "' đã tồn tại.");
        }

        Skill skill = new Skill(
                code,
                request.nameVi().trim(),
                trimToNull(request.nameKo()),
                trimToNull(request.description()),
                request.type(),
                request.difficultyLevel(),
                request.active() == null ? true : request.active()
        );

        return toResponse(skillRepository.save(skill));
    }

    public List<SkillResponse> getAllSkills() {
        return skillRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public SkillResponse getSkillById(Long id) {
        return toResponse(findSkill(id));
    }

    public SkillResponse getSkillByCode(String code) {
        return skillRepository.findByCode(normalizeCode(code))
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy skill với code: " + code));
    }

    @Transactional
    public SkillResponse updateSkill(Long id, UpdateSkillRequest request) {
        Skill skill = findSkill(id);
        String code = normalizeCode(request.code());

        skillRepository.findByCode(code)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Mã skill '" + code + "' đã tồn tại.");
                });

        skill.setCode(code);
        skill.setNameVi(request.nameVi().trim());
        skill.setNameKo(trimToNull(request.nameKo()));
        skill.setDescription(trimToNull(request.description()));
        skill.setType(request.type());
        skill.setDifficultyLevel(request.difficultyLevel());
        skill.setActive(request.active());
        return toResponse(skillRepository.save(skill));
    }

    @Transactional
    public void deactivateSkill(Long id) {
        Skill skill = findSkill(id);
        skill.setActive(false);
        skillRepository.save(skill);
    }

    @Transactional
    public SkillPrerequisiteResponse addPrerequisite(Long skillId, AddPrerequisiteRequest request) {
        Skill skill = findSkill(skillId);
        Skill prerequisiteSkill = findSkill(request.prerequisiteSkillId());

        if (skillId.equals(request.prerequisiteSkillId())) {
            throw new BadRequestException("Một skill không thể là prerequisite của chính nó.");
        }
        if (prerequisiteRepository.existsBySkillIdAndPrerequisiteSkillId(skillId, request.prerequisiteSkillId())) {
            throw new BadRequestException("Quan hệ prerequisite này đã tồn tại.");
        }
        if (wouldCreateCycle(skillId, request.prerequisiteSkillId())) {
            throw new BadRequestException("Không thể thêm prerequisite vì sẽ tạo chu trình trong Skill Graph.");
        }

        SkillPrerequisite relation = new SkillPrerequisite(
                skill,
                prerequisiteSkill,
                request.weight() == null ? 1.0 : request.weight()
        );
        return toPrerequisiteResponse(prerequisiteRepository.save(relation));
    }

    public List<SkillPrerequisiteResponse> getPrerequisites(Long skillId) {
        findSkill(skillId);
        return prerequisiteRepository.findAllBySkillIdOrderByIdAsc(skillId).stream()
                .map(this::toPrerequisiteResponse)
                .toList();
    }

    @Transactional
    public void removePrerequisite(Long skillId, Long prerequisiteId) {
        findSkill(skillId);
        SkillPrerequisite relation = prerequisiteRepository.findByIdAndSkillId(prerequisiteId, skillId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy prerequisite " + prerequisiteId + " của skill " + skillId
                ));
        prerequisiteRepository.delete(relation);
    }

    private Skill findSkill(Long id) {
        return skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy skill với id: " + id));
    }

    private boolean wouldCreateCycle(Long skillId, Long prerequisiteSkillId) {
        return dependsOn(prerequisiteSkillId, skillId, new HashSet<>());
    }

    private boolean dependsOn(Long currentSkillId, Long targetSkillId, Set<Long> visited) {
        if (currentSkillId.equals(targetSkillId)) {
            return true;
        }
        if (!visited.add(currentSkillId)) {
            return false;
        }
        return prerequisiteRepository.findAllBySkillId(currentSkillId).stream()
                .anyMatch(relation -> dependsOn(
                        relation.getPrerequisiteSkill().getId(),
                        targetSkillId,
                        visited
                ));
    }

    private SkillResponse toResponse(Skill skill) {
        return new SkillResponse(
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                skill.getNameKo(),
                skill.getDescription(),
                skill.getType(),
                skill.getDifficultyLevel(),
                skill.getActive(),
                skill.getCreatedAt(),
                skill.getUpdatedAt()
        );
    }

    private SkillPrerequisiteResponse toPrerequisiteResponse(SkillPrerequisite relation) {
        Skill prerequisite = relation.getPrerequisiteSkill();
        return new SkillPrerequisiteResponse(
                relation.getId(),
                relation.getSkill().getId(),
                prerequisite.getId(),
                prerequisite.getCode(),
                prerequisite.getNameVi(),
                relation.getWeight(),
                relation.getCreatedAt()
        );
    }

    private String normalizeCode(String code) {
        return code.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

package com.koreanlearning.lesson;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.lesson.dto.AddLessonSkillRequest;
import com.koreanlearning.lesson.dto.CreateLessonRequest;
import com.koreanlearning.lesson.dto.LessonResponse;
import com.koreanlearning.lesson.dto.LessonSkillResponse;
import com.koreanlearning.lesson.dto.UpdateLessonRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LessonService {

    private final LessonRepository lessonRepository;
    private final LessonSkillRepository lessonSkillRepository;
    private final SkillRepository skillRepository;

    public LessonService(
            LessonRepository lessonRepository,
            LessonSkillRepository lessonSkillRepository,
            SkillRepository skillRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonSkillRepository = lessonSkillRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public LessonResponse createLesson(CreateLessonRequest request) {
        String code = normalizeCode(request.code());
        if (lessonRepository.existsByCode(code)) {
            throw new BadRequestException("Lesson code '" + code + "' da ton tai.");
        }

        Lesson lesson = new Lesson(
                code,
                request.title().trim(),
                trimToNull(request.description()),
                trimToNull(request.content()),
                request.level().trim().toUpperCase(Locale.ROOT),
                request.orderIndex(),
                request.active() == null ? true : request.active()
        );
        return toResponse(lessonRepository.save(lesson));
    }

    public List<LessonResponse> getAllLessons() {
        return lessonRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public LessonResponse getLessonById(Long id) {
        return toResponse(findLesson(id));
    }

    public LessonResponse getLessonByCode(String code) {
        return lessonRepository.findByCode(normalizeCode(code))
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lesson voi code: " + code));
    }

    @Transactional
    public LessonResponse updateLesson(Long id, UpdateLessonRequest request) {
        Lesson lesson = findLesson(id);
        String code = normalizeCode(request.code());

        lessonRepository.findByCode(code)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Lesson code '" + code + "' da ton tai.");
                });

        lesson.setCode(code);
        lesson.setTitle(request.title().trim());
        lesson.setDescription(trimToNull(request.description()));
        lesson.setContent(trimToNull(request.content()));
        lesson.setLevel(request.level().trim().toUpperCase(Locale.ROOT));
        lesson.setOrderIndex(request.orderIndex());
        lesson.setActive(request.active());
        return toResponse(lessonRepository.save(lesson));
    }

    @Transactional
    public void deactivateLesson(Long id) {
        Lesson lesson = findLesson(id);
        lesson.setActive(false);
        lessonRepository.save(lesson);
    }

    @Transactional
    public LessonSkillResponse addSkillToLesson(Long lessonId, AddLessonSkillRequest request) {
        Lesson lesson = findLesson(lessonId);
        Skill skill = findSkill(request.skillId());

        if (lessonSkillRepository.existsByLessonIdAndSkillId(lessonId, request.skillId())) {
            throw new BadRequestException("Lesson da duoc gan voi skill nay.");
        }

        LessonSkill lessonSkill = new LessonSkill(
                lesson,
                skill,
                request.weight() == null ? 1.0 : request.weight(),
                request.primarySkill() == null ? false : request.primarySkill()
        );
        return toLessonSkillResponse(lessonSkillRepository.save(lessonSkill));
    }

    public List<LessonSkillResponse> getLessonSkills(Long lessonId) {
        findLesson(lessonId);
        return lessonSkillRepository.findAllByLessonIdOrderByIdAsc(lessonId).stream()
                .map(this::toLessonSkillResponse)
                .toList();
    }

    @Transactional
    public void removeSkillFromLesson(Long lessonId, Long skillId) {
        findLesson(lessonId);
        LessonSkill relation = lessonSkillRepository.findByLessonIdAndSkillId(lessonId, skillId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Khong tim thay lien ket lesson " + lessonId + " voi skill " + skillId
                ));
        lessonSkillRepository.delete(relation);
    }

    private Lesson findLesson(Long id) {
        return lessonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lesson voi id: " + id));
    }

    private Skill findSkill(Long id) {
        return skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay skill voi id: " + id));
    }

    private LessonResponse toResponse(Lesson lesson) {
        return new LessonResponse(
                lesson.getId(),
                lesson.getCode(),
                lesson.getTitle(),
                lesson.getDescription(),
                lesson.getContent(),
                lesson.getLevel(),
                lesson.getOrderIndex(),
                lesson.getActive(),
                lesson.getCreatedAt(),
                lesson.getUpdatedAt()
        );
    }

    private LessonSkillResponse toLessonSkillResponse(LessonSkill relation) {
        Skill skill = relation.getSkill();
        return new LessonSkillResponse(
                relation.getId(),
                relation.getLesson().getId(),
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                relation.getWeight(),
                relation.getPrimarySkill(),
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

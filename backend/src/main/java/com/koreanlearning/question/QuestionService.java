package com.koreanlearning.question;

import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.question.dto.AddQuestionSkillRequest;
import com.koreanlearning.question.dto.CreateQuestionRequest;
import com.koreanlearning.question.dto.QuestionOptionRequest;
import com.koreanlearning.question.dto.QuestionOptionResponse;
import com.koreanlearning.question.dto.QuestionResponse;
import com.koreanlearning.question.dto.QuestionSkillResponse;
import com.koreanlearning.question.dto.UpdateQuestionRequest;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionSkillRepository questionSkillRepository;
    private final SkillRepository skillRepository;

    public QuestionService(
            QuestionRepository questionRepository,
            QuestionSkillRepository questionSkillRepository,
            SkillRepository skillRepository
    ) {
        this.questionRepository = questionRepository;
        this.questionSkillRepository = questionSkillRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public QuestionResponse createQuestion(CreateQuestionRequest request) {
        String code = normalizeCode(request.code());
        if (questionRepository.existsByCode(code)) {
            throw new BadRequestException("Question code '" + code + "' da ton tai.");
        }

        Question question = new Question(
                code,
                request.content().trim(),
                request.type(),
                request.difficultyLevel(),
                trimToNull(request.correctAnswer()),
                trimToNull(request.explanation()),
                request.active() == null ? true : request.active()
        );
        question.replaceOptions(toOptions(request.options()));
        return toResponse(questionRepository.save(question));
    }

    public List<QuestionResponse> getAllQuestions() {
        return questionRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public QuestionResponse getQuestionById(Long id) {
        return toResponse(findQuestion(id));
    }

    public QuestionResponse getQuestionByCode(String code) {
        return questionRepository.findByCode(normalizeCode(code))
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay question voi code: " + code));
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, UpdateQuestionRequest request) {
        Question question = findQuestion(id);
        String code = normalizeCode(request.code());

        questionRepository.findByCode(code)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Question code '" + code + "' da ton tai.");
                });

        question.setCode(code);
        question.setContent(request.content().trim());
        question.setType(request.type());
        question.setDifficultyLevel(request.difficultyLevel());
        question.setCorrectAnswer(trimToNull(request.correctAnswer()));
        question.setExplanation(trimToNull(request.explanation()));
        question.setActive(request.active());
        question.replaceOptions(toOptions(request.options()));
        return toResponse(questionRepository.save(question));
    }

    @Transactional
    public void deactivateQuestion(Long id) {
        Question question = findQuestion(id);
        question.setActive(false);
        questionRepository.save(question);
    }

    @Transactional
    public QuestionSkillResponse addSkillToQuestion(Long questionId, AddQuestionSkillRequest request) {
        Question question = findQuestion(questionId);
        Skill skill = findSkill(request.skillId());

        if (questionSkillRepository.existsByQuestionIdAndSkillId(questionId, request.skillId())) {
            throw new BadRequestException("Question da duoc gan voi skill nay.");
        }

        QuestionSkill questionSkill = new QuestionSkill(
                question,
                skill,
                request.weight() == null ? 1.0 : request.weight(),
                request.primarySkill() == null ? false : request.primarySkill()
        );
        return toQuestionSkillResponse(questionSkillRepository.save(questionSkill));
    }

    public List<QuestionSkillResponse> getQuestionSkills(Long questionId) {
        findQuestion(questionId);
        return questionSkillRepository.findAllByQuestionIdOrderByIdAsc(questionId).stream()
                .map(this::toQuestionSkillResponse)
                .toList();
    }

    @Transactional
    public void removeSkillFromQuestion(Long questionId, Long skillId) {
        findQuestion(questionId);
        QuestionSkill relation = questionSkillRepository.findByQuestionIdAndSkillId(questionId, skillId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Khong tim thay lien ket question " + questionId + " voi skill " + skillId
                ));
        questionSkillRepository.delete(relation);
    }

    private Question findQuestion(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay question voi id: " + id));
    }

    private Skill findSkill(Long id) {
        return skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay skill voi id: " + id));
    }

    private QuestionResponse toResponse(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getCode(),
                question.getContent(),
                question.getType(),
                question.getDifficultyLevel(),
                question.getCorrectAnswer(),
                question.getExplanation(),
                question.getActive(),
                question.getCreatedAt(),
                question.getUpdatedAt(),
                question.getOptions().stream()
                        .sorted(Comparator.comparing(
                                QuestionOption::getOrderIndex,
                                Comparator.nullsLast(Integer::compareTo)
                        ))
                        .map(this::toOptionResponse)
                        .toList()
        );
    }

    private QuestionOptionResponse toOptionResponse(QuestionOption option) {
        return new QuestionOptionResponse(
                option.getId(),
                option.getLabel(),
                option.getContent(),
                option.getCorrect(),
                option.getOrderIndex()
        );
    }

    private QuestionSkillResponse toQuestionSkillResponse(QuestionSkill relation) {
        Skill skill = relation.getSkill();
        return new QuestionSkillResponse(
                relation.getId(),
                relation.getQuestion().getId(),
                skill.getId(),
                skill.getCode(),
                skill.getNameVi(),
                relation.getWeight(),
                relation.getPrimarySkill(),
                relation.getCreatedAt()
        );
    }

    private List<QuestionOption> toOptions(List<QuestionOptionRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream()
                .map(request -> new QuestionOption(
                        request.label().trim(),
                        request.content().trim(),
                        request.correct(),
                        request.orderIndex()
                ))
                .toList();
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

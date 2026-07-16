package com.koreanlearning.errornotebook;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErrorEntryRepository extends JpaRepository<ErrorEntry, Long> {

    List<ErrorEntry> findByUserIdOrderByLastOccurredAtDesc(Long userId);

    List<ErrorEntry> findByUserId(Long userId);

    List<ErrorEntry> findByUserIdAndStatusOrderByLastOccurredAtDesc(Long userId, ErrorStatus status);

    List<ErrorEntry> findByUserIdAndStatus(Long userId, ErrorStatus status);

    List<ErrorEntry> findByUserIdAndSkillIdOrderByLastOccurredAtDesc(Long userId, Long skillId);

    List<ErrorEntry> findByUserIdAndSkillId(Long userId, Long skillId);

    Optional<ErrorEntry> findFirstByUserIdAndSkillIdAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
            Long userId,
            Long skillId,
            ErrorType errorType,
            ErrorStatus status
    );

    Optional<ErrorEntry> findFirstByUserIdAndSkillIsNullAndErrorTypeAndStatusNotOrderByLastOccurredAtDesc(
            Long userId,
            ErrorType errorType,
            ErrorStatus status
    );

    long countByUserIdAndStatus(Long userId, ErrorStatus status);
}
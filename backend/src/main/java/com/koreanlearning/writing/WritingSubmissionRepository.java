package com.koreanlearning.writing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WritingSubmissionRepository extends JpaRepository<WritingSubmission, Long> {

    List<WritingSubmission> findByUserId(Long userId);

    List<WritingSubmission> findByUserIdOrderByCreatedAtDesc(Long userId);
}

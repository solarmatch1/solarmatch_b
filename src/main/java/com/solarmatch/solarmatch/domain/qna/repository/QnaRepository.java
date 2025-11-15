package com.solarmatch.solarmatch.domain.qna.repository;

import com.solarmatch.solarmatch.domain.qna.entity.Qna;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QnaRepository extends JpaRepository<Qna, Integer> {

    /**
     * 활성화된 QnA 목록 조회 (사용자용)
     */
    List<Qna> findByIsActiveTrueOrderByCreatedAtDesc();

    /**
     * 활성화되고 삭제되지 않은 QnA 목록 조회 (사용자용 - 페이지네이션)
     */
    Page<Qna> findByIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 모든 QnA 목록 조회 (관리자용)
     */
    List<Qna> findAllByOrderByCreatedAtDesc();

    /**
     * 모든 QnA 목록 조회 (관리자용 - 페이지네이션)
     */
    Page<Qna> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 삭제되지 않은 QnA 목록 조회 (관리자용 - 페이지네이션)
     */
    Page<Qna> findAllByDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 삭제되지 않은 QnA 조회 (관리자용 - 상세 조회)
     */
    Optional<Qna> findByIdAndDeletedAtIsNull(Integer id);
}


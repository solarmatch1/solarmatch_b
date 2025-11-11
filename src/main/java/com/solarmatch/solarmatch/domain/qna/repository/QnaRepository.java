package com.solarmatch.solarmatch.domain.qna.repository;

import com.solarmatch.solarmatch.domain.qna.entity.Qna;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QnaRepository extends JpaRepository<Qna, Integer> {

    /**
     * 활성화된 QnA 목록 조회 (사용자용)
     */
    List<Qna> findByIsActiveTrueOrderByCreatedAtDesc();

    /**
     * 모든 QnA 목록 조회 (관리자용)
     */
    List<Qna> findAllByOrderByCreatedAtDesc();
}


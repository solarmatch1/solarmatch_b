package com.solarmatch.solarmatch.domain.qna.service;

import com.solarmatch.solarmatch.domain.qna.dto.QnaPublicResponse;
import com.solarmatch.solarmatch.domain.qna.dto.QnaRequest;
import com.solarmatch.solarmatch.domain.qna.dto.QnaResponse;
import com.solarmatch.solarmatch.domain.qna.dto.QnaUpdateResponse;
import com.solarmatch.solarmatch.domain.qna.entity.Qna;
import com.solarmatch.solarmatch.domain.qna.repository.QnaRepository;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QnaService {

    private final QnaRepository qnaRepository;

    /**
     * 사용자용: 활성화된 QnA 목록 조회 (페이지네이션)
     */
    public PageResponse<QnaPublicResponse> getActiveQnaList(int page, int pageSize) {
        // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
        Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<Qna> qnaPage = qnaRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(pageable);
        log.info("활성화된 QnA 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", page, pageSize, qnaPage.getTotalElements());
        
        List<QnaPublicResponse> qnaList = qnaPage.getContent().stream()
                .map(QnaPublicResponse::from)
                .collect(Collectors.toList());
        
        return PageResponse.<QnaPublicResponse>builder()
                .data(qnaList)
                .total(qnaPage.getTotalElements())
                .page(page)
                .pageSize(pageSize)
                .totalPages(qnaPage.getTotalPages())
                .hasPrevious(qnaPage.hasPrevious())
                .hasNext(qnaPage.hasNext())
                .build();
    }

    /**
     * 관리자용: 모든 QnA 목록 조회 (페이지네이션)
     */
    public PageResponse<QnaUpdateResponse> getAllQnaList(int page, int pageSize) {
        // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
        Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<Qna> qnaPage = qnaRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc(pageable);
        log.info("관리자: QnA 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", page, pageSize, qnaPage.getTotalElements());
        
        List<QnaUpdateResponse> qnaList = qnaPage.getContent().stream()
                .map(QnaUpdateResponse::from)
                .collect(Collectors.toList());
        
        return PageResponse.<QnaUpdateResponse>builder()
                .data(qnaList)
                .total(qnaPage.getTotalElements())
                .page(page)
                .pageSize(pageSize)
                .totalPages(qnaPage.getTotalPages())
                .hasPrevious(qnaPage.hasPrevious())
                .hasNext(qnaPage.hasNext())
                .build();
    }

    /**
     * 관리자용: QnA 등록
     */
    @Transactional
    public QnaResponse createQna(QnaRequest request) {
        // 입력 검증
        validateRequest(request);

        Qna qna = Qna.builder()
                .question(request.getQuestion())
                .answer(request.getAnswer())
                .build();

        Qna savedQna = qnaRepository.save(qna);
        log.info("QnA 등록 완료: id={}", savedQna.getId());

        return QnaResponse.from(savedQna);
    }

    /**
     * 관리자용: QnA 상세 조회
     */
    public QnaUpdateResponse getQnaById(Integer id) {
        Qna qna = qnaRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalArgumentException("QnA를 찾을 수 없습니다."));
        
        log.info("관리자: QnA 상세 조회 - id={}", id);
        return QnaUpdateResponse.from(qna);
    }

    /**
     * 관리자용: QnA 수정
     */
    @Transactional
    public QnaUpdateResponse updateQna(Integer id, QnaRequest request) {
        // 입력 검증
        validateRequest(request);

        Qna qna = qnaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("QnA를 찾을 수 없습니다."));

        qna.setQuestion(request.getQuestion());
        qna.setAnswer(request.getAnswer());
        qna.setUpdatedAt(LocalDateTime.now());

        Qna updatedQna = qnaRepository.save(qna);
        log.info("QnA 수정 완료: id={}", updatedQna.getId());

        return QnaUpdateResponse.from(updatedQna);
    }

    /**
     * 관리자용: QnA 삭제 (소프트 삭제)
     */
    @Transactional
    public void deleteQna(Integer id) {
        Qna qna = qnaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("QnA를 찾을 수 없습니다."));

        qna.delete();  // is_active = false, deleted_at = NOW()
        qnaRepository.save(qna);

        log.info("QnA 삭제 완료: id={}", id);
    }

    /**
     * 입력값 검증
     */
    private void validateRequest(QnaRequest request) {
        if (request.getQuestion() == null || request.getQuestion().trim().isEmpty()) {
            throw new IllegalArgumentException("질문을 입력해주세요.");
        }

        if (request.getAnswer() == null || request.getAnswer().trim().isEmpty()) {
            throw new IllegalArgumentException("답변을 입력해주세요.");
        }

        if (request.getQuestion().length() > 500) {
            throw new IllegalArgumentException("질문은 500자 이내로 입력해주세요.");
        }
    }
}


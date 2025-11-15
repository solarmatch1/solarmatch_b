package com.solarmatch.solarmatch.domain.qna.controller;

import com.solarmatch.solarmatch.domain.qna.dto.QnaRequest;
import com.solarmatch.solarmatch.domain.qna.dto.QnaResponse;
import com.solarmatch.solarmatch.domain.qna.dto.QnaUpdateResponse;
import com.solarmatch.solarmatch.domain.qna.service.QnaService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/qna")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "QnA 관리", description = "자주 묻는 질문 관리 API (관리자용)")
public class QnaAdminController {

    private final QnaService qnaService;

    /**
     * 모든 QnA 목록 조회 (관리자용)
     */
    @GetMapping
    @Operation(
        summary = "모든 QnA 목록 조회",
        description = "활성화/비활성화 포함 모든 QnA 목록을 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 최신순 정렬\n" +
                      "- 페이지네이션 지원\n\n" +
                      "**파라미터:**\n" +
                      "- page: 페이지 번호 (기본값: 1)\n" +
                      "- pageSize: 페이지 크기 (기본값: 10)"
    )
    public ResponseEntity<ApiResponse<PageResponse<QnaUpdateResponse>>> getAllQnaList(
            @Parameter(
                description = "페이지 번호 (1부터 시작)",
                schema = @Schema(type = "integer")
            )
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(
                description = "페이지당 게시글 수",
                schema = @Schema(type = "integer")
            )
            @RequestParam(defaultValue = "10") Integer pageSize) {
        log.info("관리자: 전체 QnA 목록 조회 요청 - page: {}, pageSize: {}", page, pageSize);

        try {
            // 기본값 설정 (null인 경우)
            if (page == null) {
                page = 1;
            }
            if (pageSize == null) {
                pageSize = 10;
            }
            
            // 페이지 번호 유효성 검사
            if (page < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }
            
            // 페이지 크기 유효성 검사
            if (pageSize < 1 || pageSize > 100) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 크기는 1 이상 100 이하여야 합니다."));
            }

            PageResponse<QnaUpdateResponse> result = qnaService.getAllQnaList(page, pageSize);
            return ResponseEntity.ok(
                ApiResponse.success("전체 QnA 목록을 조회했습니다.", result)
            );

        } catch (Exception e) {
            log.error("전체 QnA 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * QnA 상세 조회 (관리자용)
     */
    @GetMapping("/{id}")
    @Operation(
        summary = "QnA 상세 조회",
        description = "특정 QnA의 상세 정보를 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 삭제된 QnA는 조회 불가"
    )
    public ResponseEntity<ApiResponse<QnaUpdateResponse>> getQnaById(
            @Parameter(description = "QnA ID", example = "1")
            @PathVariable Integer id) {
        
        log.info("관리자: QnA 상세 조회 요청: id={}", id);

        try {
            QnaUpdateResponse response = qnaService.getQnaById(id);
            return ResponseEntity.ok(
                ApiResponse.success("QnA 상세 정보를 조회했습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("QnA 상세 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("QnA 상세 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 상세 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * QnA 등록
     */
    @PostMapping
    @Operation(
        summary = "QnA 등록",
        description = "새로운 자주 묻는 질문을 등록합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 질문: 500자 이내\n" +
                      "- 답변: TEXT 타입 (긴 내용 가능)\n" +
                      "- 등록 시 자동으로 활성화 상태"
    )
    public ResponseEntity<ApiResponse<QnaResponse>> createQna(
            @RequestBody QnaRequest request) {

        log.info("관리자: QnA 등록 요청");

        try {
            QnaResponse response = qnaService.createQna(request);
            return ResponseEntity.ok(
                ApiResponse.success("QnA가 등록되었습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("QnA 등록 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("QnA 등록 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 등록 중 오류가 발생했습니다."));
        }
    }

    /**
     * QnA 수정
     */
    @PutMapping("/{id}")
    @Operation(
        summary = "QnA 수정",
        description = "기존 QnA의 질문 또는 답변을 수정합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 질문과 답변 모두 수정 가능\n" +
                      "- updated_at 자동 갱신"
    )
    public ResponseEntity<ApiResponse<QnaUpdateResponse>> updateQna(
            @PathVariable Integer id,
            @RequestBody QnaRequest request) {

        log.info("관리자: QnA 수정 요청: id={}", id);

        try {
            QnaUpdateResponse response = qnaService.updateQna(id, request);
            return ResponseEntity.ok(
                ApiResponse.success("QnA가 수정되었습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("QnA 수정 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("QnA 수정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 수정 중 오류가 발생했습니다."));
        }
    }

    /**
     * QnA 삭제 (소프트 삭제)
     */
    @DeleteMapping("/{id}")
    @Operation(
        summary = "QnA 삭제",
        description = "QnA를 삭제합니다 (소프트 삭제).\n\n" +
                      "**관리자 전용**\n" +
                      "- is_active = false로 변경\n" +
                      "- deleted_at에 삭제 날짜 기록\n" +
                      "- 실제 DB에서는 삭제되지 않음\n" +
                      "- 사용자 화면에서는 보이지 않음\n\n" +
                      "**복구 방법:**\n" +
                      "```sql\n" +
                      "UPDATE qna SET is_active = TRUE, deleted_at = NULL WHERE id = ?;\n" +
                      "```"
    )
    public ResponseEntity<ApiResponse<Void>> deleteQna(@PathVariable Integer id) {

        log.info("관리자: QnA 삭제 요청: id={}", id);

        try {
            qnaService.deleteQna(id);
            return ResponseEntity.ok(
                ApiResponse.success("QnA가 삭제되었습니다.", null)
            );

        } catch (IllegalArgumentException e) {
            log.error("QnA 삭제 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("QnA 삭제 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 삭제 중 오류가 발생했습니다."));
        }
    }
}


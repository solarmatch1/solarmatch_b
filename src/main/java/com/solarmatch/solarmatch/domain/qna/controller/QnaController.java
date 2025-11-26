package com.solarmatch.solarmatch.domain.qna.controller;

import com.solarmatch.solarmatch.domain.qna.dto.QnaPublicResponse;
import com.solarmatch.solarmatch.domain.qna.dto.swagger.QnaPublicListApiResponse;
import com.solarmatch.solarmatch.domain.qna.service.QnaService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/qna")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "09. 사용자 - QnA", description = "사용자 QnA API")
public class QnaController {

    private final QnaService qnaService;

    /**
     * QnA 목록 조회 (사용자용 - 활성화된 것만)
     */
    @GetMapping
    @Operation(
        summary = "QnA 목록 조회",
        description = "활성화된 자주 묻는 질문 목록을 조회합니다.\n\n" +
                      "**특징:**\n" +
                      "- 활성화된 FAQ만 반환 (is_active = true)\n" +
                      "- 삭제되지 않은 FAQ만 반환 (deleted_at IS NULL)\n" +
                      "- 최신순 정렬 (created_at DESC)\n" +
                      "- 페이지네이션 지원\n\n" +
                      "**파라미터:**\n" +
                      "- page: 페이지 번호 (기본값: 1)\n" +
                      "- pageSize: 페이지 크기 (기본값: 10)"
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "QnA 목록 조회 성공",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = QnaPublicListApiResponse.class)
        )
    )
    public ResponseEntity<ApiResponse<PageResponse<QnaPublicResponse>>> getQnaList(
            @Parameter(description = "페이지 번호 (1부터 시작)", schema = @Schema(type = "integer"))
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "페이지당 게시글 수", schema = @Schema(type = "integer"))
            @RequestParam(defaultValue = "10") Integer pageSize) {
        log.info("QnA 목록 조회 요청 - page: {}, pageSize: {}", page, pageSize);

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

            PageResponse<QnaPublicResponse> result = qnaService.getActiveQnaList(page, pageSize);
            return ResponseEntity.ok(
                ApiResponse.success("QnA 목록을 조회했습니다.", result)
            );

        } catch (Exception e) {
            log.error("QnA 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 목록 조회 중 오류가 발생했습니다."));
        }
    }
}


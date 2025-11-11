package com.solarmatch.solarmatch.domain.qna.controller;

import com.solarmatch.solarmatch.domain.qna.dto.QnaPublicResponse;
import com.solarmatch.solarmatch.domain.qna.dto.swagger.QnaPublicListApiResponse;
import com.solarmatch.solarmatch.domain.qna.service.QnaService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/qna")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "QnA", description = "자주 묻는 질문 API (사용자용)")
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
                      "- 최신순 정렬 (created_at DESC)\n" +
                      "- 질문과 답변 모두 포함\n\n" +
                      "```"
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "QnA 목록 조회 성공",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = QnaPublicListApiResponse.class)
        )
    )
    public ResponseEntity<ApiResponse<List<QnaPublicResponse>>> getQnaList() {
        log.info("QnA 목록 조회 요청");

        try {
            List<QnaPublicResponse> qnaList = qnaService.getActiveQnaList();
            return ResponseEntity.ok(
                ApiResponse.success("QnA 목록을 조회했습니다.", qnaList)
            );

        } catch (Exception e) {
            log.error("QnA 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("QnA 목록 조회 중 오류가 발생했습니다."));
        }
    }
}


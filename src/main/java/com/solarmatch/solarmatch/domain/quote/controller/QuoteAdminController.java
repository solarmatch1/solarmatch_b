package com.solarmatch.solarmatch.domain.quote.controller;

import com.solarmatch.solarmatch.domain.quote.dto.QuoteResponse;
import com.solarmatch.solarmatch.domain.quote.dto.QuoteUpdateRequest;
import com.solarmatch.solarmatch.domain.quote.service.QuoteService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/quote")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "04. 관리자 - 견적 관리", description = "관리자 견적 관리 API")
public class QuoteAdminController {

    private final QuoteService quoteService;

    /**
     * 견적 목록 조회 (관리자용)
     */
    @GetMapping
    @Operation(
            summary = "견적 목록 조회 (관리자)",
            description = "관리자가 견적 목록을 조회합니다.\n\n" +
                          "**필터 옵션:**\n" +
                          "- `installationType`: 설치 방식 필터\n" +
                          "- `structureType`: 구조 타입 필터\n" +
                          "- `status`: 상태 필터 (BID_WAITING, BID_COMPLETED, CLOSED, CANCELLED)\n\n" +
                          "**페이지네이션:**\n" +
                          "- `page`: 페이지 번호 (0부터 시작, 기본값: 0)\n" +
                          "- `size`: 페이지 크기 (기본값: 10)"
    )
    public ResponseEntity<ApiResponse<PageResponse<QuoteResponse>>> getQuotes(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "설치 방식 필터", example = "roof")
            @RequestParam(required = false) String installationType,
            @Parameter(description = "구조 타입 필터", example = "residential-solar")
            @RequestParam(required = false) String structureType,
            @Parameter(description = "상태 필터", example = "BID_WAITING")
            @RequestParam(required = false) String status,
            @Parameter(description = "페이지 번호 (0부터 시작)", example = "0")
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @Parameter(description = "페이지 크기", example = "10")
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            // TODO: 관리자 권한 확인 필요

            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "bidStartDate"));
            Page<QuoteResponse> quotePage = quoteService.getQuotes(
                    installationType, structureType, false, null, pageable);

            PageResponse<QuoteResponse> pageResponse = PageResponse.<QuoteResponse>builder()
                    .data(quotePage.getContent())
                    .total(quotePage.getTotalElements())
                    .page(page)
                    .pageSize(size)
                    .totalPages(quotePage.getTotalPages())
                    .hasPrevious(quotePage.hasPrevious())
                    .hasNext(quotePage.hasNext())
                    .build();

            return ResponseEntity.ok(ApiResponse.success("견적 목록 조회에 성공했습니다.", pageResponse));
        } catch (Exception e) {
            log.error("견적 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("견적 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 견적 상세 조회 (관리자용)
     */
    @GetMapping("/{quoteId}")
    @Operation(
            summary = "견적 상세 조회 (관리자)",
            description = "관리자가 견적 상세 정보를 조회합니다."
    )
    public ResponseEntity<ApiResponse<QuoteResponse>> getQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId) {
        try {
            // TODO: 관리자 권한 확인 필요

            QuoteResponse response = quoteService.getQuote(quoteId);
            return ResponseEntity.ok(ApiResponse.success("견적 조회에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("견적 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("견적 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("견적 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 견적 수정 (관리자용 - 마감 시간 변경)
     */
    @PutMapping("/{quoteId}")
    @Operation(
            summary = "견적 수정 (관리자)",
            description = "관리자가 견적의 마감 시간 또는 상태를 변경합니다.\n\n" +
                          "**마감 시간 (deadlineHours):**\n" +
                          "- 24, 48, 72시간 중 하나만 가능\n" +
                          "- 변경 시 마감일이 자동으로 재계산됩니다.\n\n" +
                          "**상태 (status):**\n" +
                          "- `BID_WAITING`: 입찰대기\n" +
                          "- `BID_COMPLETED`: 입찰완료\n" +
                          "- `CLOSED`: 마감\n" +
                          "- `CANCELLED`: 취소"
    )
    public ResponseEntity<ApiResponse<QuoteResponse>> updateQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId,
            @Valid @RequestBody QuoteUpdateRequest request) {
        try {
            // TODO: 관리자 권한 확인 필요

            QuoteResponse response = quoteService.updateQuote(quoteId, request);
            return ResponseEntity.ok(ApiResponse.success("견적 수정에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("견적 수정 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("견적 수정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("견적 수정 중 오류가 발생했습니다."));
        }
    }

    /**
     * 견적 삭제 (관리자용)
     */
    @DeleteMapping("/{quoteId}")
    @Operation(
            summary = "견적 삭제 (관리자)",
            description = "관리자가 견적을 삭제합니다."
    )
    public ResponseEntity<ApiResponse<Void>> deleteQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId) {
        try {
            // TODO: 관리자 권한 확인 필요

            quoteService.deleteQuote(quoteId);
            return ResponseEntity.ok(ApiResponse.success("견적이 삭제되었습니다.", null));
        } catch (IllegalArgumentException e) {
            log.error("견적 삭제 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("견적 삭제 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("견적 삭제 중 오류가 발생했습니다."));
        }
    }
}


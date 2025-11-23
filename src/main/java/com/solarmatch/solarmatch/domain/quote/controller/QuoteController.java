package com.solarmatch.solarmatch.domain.quote.controller;

import com.solarmatch.solarmatch.domain.quote.dto.QuoteRequest;
import com.solarmatch.solarmatch.domain.quote.dto.QuoteResponse;
import com.solarmatch.solarmatch.domain.quote.service.QuoteService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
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
@RequestMapping("/api/quote")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "07. 사용자 - 견적", description = "견적 요청 및 조회 API")
public class QuoteController {

    private final QuoteService quoteService;
    private final JwtUtil jwtUtil;

    /**
     * 견적 생성
     */
    @PostMapping
    @Operation(
            summary = "견적 요청",
            description = "태양광 설치 견적을 요청합니다.\n\n" +
                          "**설치 방식 (installationType):**\n" +
                          "- `roof`: 지붕형(기본형)\n" +
                          "- `canopy`: 캐노피형\n" +
                          "- `building`: 건물일체형\n" +
                          "- `design`: 디자인형\n" +
                          "- `small`: 소형·발코니형\n\n" +
                          "**구조 타입 (structureType):**\n" +
                          "- `residential-solar`: 주택용 태양광\n" +
                          "- `commercial-ppa`: 상업용 PPA\n" +
                          "- `maintenance-as`: 유지관리·A/S\n" +
                          "- `insurance-warranty`: 보험·보증\n" +
                          "- `mowing-drone`: 예초·드론\n\n" +
                          "**이미지 첨부:**\n" +
                          "- 최대 10개까지 첨부 가능\n" +
                          "- 이미지 ID는 이미지 업로드 API로 먼저 업로드 후 받은 ID를 사용"
    )
    public ResponseEntity<ApiResponse<QuoteResponse>> createQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Valid @RequestBody QuoteRequest request) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);
            QuoteResponse response = quoteService.createQuote(userId, request);
            return ResponseEntity.ok(ApiResponse.success("견적 요청이 완료되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("견적 생성 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("견적 생성 중 오류 발생: {}", e.getMessage(), e);
            e.printStackTrace(); // 스택 트레이스 출력
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("견적 요청 처리 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }

    /**
     * 견적 상세 조회
     */
    @GetMapping("/{quoteId}")
    @Operation(
            summary = "견적 상세 조회",
            description = "견적 상세 정보를 조회합니다."
    )
    public ResponseEntity<ApiResponse<QuoteResponse>> getQuote(
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId) {
        try {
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
     * 견적 목록 조회 (공개용)
     */
    @GetMapping
    @Operation(
            summary = "견적 목록 조회",
            description = "견적 목록을 조회합니다.\n\n" +
                          "**필터 옵션:**\n" +
                          "- `installationType`: 설치 방식 필터\n" +
                          "- `structureType`: 구조 타입 필터\n" +
                          "- `myApplication`: 내 신청만 보기 (true/false)\n\n" +
                          "**페이지네이션:**\n" +
                          "- `page`: 페이지 번호 (0부터 시작, 기본값: 0)\n" +
                          "- `size`: 페이지 크기 (기본값: 10)"
    )
    public ResponseEntity<ApiResponse<PageResponse<QuoteResponse>>> getQuotes(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @Parameter(description = "설치 방식 필터", example = "roof")
            @RequestParam(required = false) String installationType,
            @Parameter(description = "구조 타입 필터", example = "residential-solar")
            @RequestParam(required = false) String structureType,
            @Parameter(description = "내 신청만 보기", example = "false")
            @RequestParam(required = false, defaultValue = "false") Boolean myApplication,
            @Parameter(description = "페이지 번호 (0부터 시작)", example = "0")
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @Parameter(description = "페이지 크기", example = "10")
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            Integer userId = null;
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.replace("Bearer ", "");
                userId = jwtUtil.getUserIdFromToken(token);
            }

            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "bidStartDate"));
            Page<QuoteResponse> quotePage = quoteService.getQuotes(
                    installationType, structureType, myApplication, userId, pageable);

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
     * 내 견적 목록 조회
     */
    @GetMapping("/my")
    @Operation(
            summary = "내 견적 목록 조회",
            description = "내가 요청한 견적 목록을 조회합니다."
    )
    public ResponseEntity<ApiResponse<PageResponse<QuoteResponse>>> getMyQuotes(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "페이지 번호 (0부터 시작)", example = "0")
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @Parameter(description = "페이지 크기", example = "10")
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);

            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "bidStartDate"));
            Page<QuoteResponse> quotePage = quoteService.getMyQuotes(userId, pageable);

            PageResponse<QuoteResponse> pageResponse = PageResponse.<QuoteResponse>builder()
                    .data(quotePage.getContent())
                    .total(quotePage.getTotalElements())
                    .page(page)
                    .pageSize(size)
                    .totalPages(quotePage.getTotalPages())
                    .hasPrevious(quotePage.hasPrevious())
                    .hasNext(quotePage.hasNext())
                    .build();

            return ResponseEntity.ok(ApiResponse.success("내 견적 목록 조회에 성공했습니다.", pageResponse));
        } catch (Exception e) {
            log.error("내 견적 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("내 견적 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 견적 삭제
     */
    @DeleteMapping("/{quoteId}")
    @Operation(
            summary = "견적 삭제",
            description = "내가 요청한 견적을 삭제합니다."
    )
    public ResponseEntity<ApiResponse<Void>> deleteQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId) {
        try {
            // TODO: 본인 견적인지 확인 로직 추가 필요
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


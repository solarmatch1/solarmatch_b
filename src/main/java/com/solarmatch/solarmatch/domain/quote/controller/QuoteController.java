package com.solarmatch.solarmatch.domain.quote.controller;

import com.solarmatch.solarmatch.domain.quote.dto.QuoteDetailResponse;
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
            String role = jwtUtil.getRoleFromToken(token);
            
            // 파트너 계정은 견적 요청 불가
            if ("PARTNER".equals(role)) {
                log.warn("파트너 계정의 견적 요청 시도: userId={}", userId);
                return ResponseEntity.status(403)
                        .body(ApiResponse.error("파트너 계정은 견적을 요청할 수 없습니다."));
            }
            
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
            description = "견적 상세 정보와 입찰 목록을 조회합니다. (로그인 필수, 일반 사용자 및 파트너 모두 사용 가능)\n\n" +
                          "**응답 내용:**\n" +
                          "- `quote`: 견적 상세 정보 (설치 방식, 구조 타입, 주소, 용량, 이미지 등)\n" +
                          "- `bids`: 입찰 목록 (페이지네이션, 기본 9개씩)\n" +
                          "  * 각 입찰 카드에는 파트너 회사명, 로고, 입찰 가격 포함\n" +
                          "- `isMyQuote`: 내 견적 여부 (일반 사용자만)\n" +
                          "- `hasMyBid`: 파트너 입찰 여부\n" +
                          "- `myBidId`: 내 입찰 ID\n\n" +
                          "**isMyQuote 필드 설명:**\n" +
                          "- **일반 사용자(USER)인 경우:**\n" +
                          "  * 본인의 견적인 경우: `true`\n" +
                          "  * 다른 사람의 견적인 경우: `false`\n" +
                          "- **파트너(PARTNER)인 경우:**\n" +
                          "  * `null` (해당 없음)\n\n" +
                          "**hasMyBid / myBidId 필드 설명:**\n" +
                          "- **일반 사용자(USER)인 경우:**\n" +
                          "  * `hasMyBid`: `null` (해당 없음)\n" +
                          "  * `myBidId`: `null` (해당 없음)\n\n" +
                          "- **파트너(PARTNER)인 경우:**\n" +
                          "  * 입찰한 경우:\n" +
                          "    - `hasMyBid`: `true`\n" +
                          "    - `myBidId`: 입찰 ID (예: `1`)\n" +
                          "  * 입찰하지 않은 경우:\n" +
                          "    - `hasMyBid`: `false`\n" +
                          "    - `myBidId`: `null`\n\n" +
                          "**파라미터:**\n" +
                          "- `quoteId`: 견적 ID (필수)\n" +
                          "- `page`: 입찰 목록 페이지 번호 (1부터 시작, 기본값: 1)\n" +
                          "- `size`: 입찰 목록 페이지 크기 (기본값: 9)\n\n" +
                          "**사용 예시:**\n" +
                          "- 일반 사용자: 견적 상세 정보와 모든 파트너의 입찰 목록을 확인\n" +
                          "- 파트너: 견적 상세 정보와 모든 입찰 목록을 확인하며, 본인이 입찰했는지 여부를 확인하여 '입찰하기' 또는 '입찰취소' 버튼 표시"
    )
    public ResponseEntity<ApiResponse<QuoteDetailResponse>> getQuote(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId,
            @Parameter(description = "입찰 목록 페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @Parameter(description = "입찰 목록 페이지 크기", example = "9")
            @RequestParam(required = false, defaultValue = "9") Integer size) {
        try {
            // 로그인 필수
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401)
                        .body(ApiResponse.error("로그인이 필요합니다."));
            }

            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);

            // 페이지 번호 유효성 검사
            if (page < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }

            QuoteDetailResponse response = quoteService.getQuoteDetail(quoteId, userId, role, page, size);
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
     * 견적 목록 조회 (로그인 필수)
     */
    @GetMapping
    @Operation(
            summary = "견적 목록 조회",
            description = "견적 목록을 조회합니다. (로그인 필수, 일반 사용자 및 파트너 모두 사용 가능)\n\n" +
                          "**필터 옵션:**\n" +
                          "- `installationType`: 설치 방식 필터 (roof, canopy, building, design, small)\n" +
                          "- `structureType`: 구조 타입 필터 (residential-solar, commercial-ppa, maintenance-as, insurance-warranty, mowing-drone)\n" +
                          "- `myApplication`: 내 신청만 보기 (일반 사용자) 또는 내 입찰만 보기 (파트너)\n\n" +
                          "**페이지네이션:**\n" +
                          "- `page`: 페이지 번호 (1부터 시작, 기본값: 1)\n" +
                          "- `size`: 페이지 크기 (기본값: 10)\n\n" +
                          "**응답에 포함되는 상태 (status) 정보:**\n" +
                          "- `WAITING` (입찰대기): 파트너들의 입찰을 기다리는 상태\n" +
                          "- `COMPLETED` (입찰완료): 입찰이 완료된 상태\n" +
                          "- `CLOSED` (입찰마감): 입찰이 마감된 상태\n" +
                          "- `CANCELLED` (입찰취소): 견적이 취소된 상태\n\n" +
                          "**참고:**\n" +
                          "- 파트너 계정도 견적 목록을 조회할 수 있습니다.\n" +
                          "- `myApplication=true`일 때:\n" +
                          "  * 일반 사용자(USER): 내가 요청한 견적 목록만 조회\n" +
                          "  * 파트너(PARTNER): 내가 입찰한 견적 목록만 조회"
    )
    public ResponseEntity<ApiResponse<PageResponse<QuoteResponse>>> getQuotes(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "설치 방식 필터", example = "roof")
            @RequestParam(required = false) String installationType,
            @Parameter(description = "구조 타입 필터", example = "residential-solar")
            @RequestParam(required = false) String structureType,
            @Parameter(description = "내 신청만 보기", example = "false")
            @RequestParam(required = false, defaultValue = "false") Boolean myApplication,
            @Parameter(description = "페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @Parameter(description = "페이지 크기", example = "10")
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            // 로그인 필수
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401)
                        .body(ApiResponse.error("로그인이 필요합니다."));
            }

            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);

            // 페이지 번호 유효성 검사
            if (page < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }

            // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
            Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "bidStartDate"));
            Page<QuoteResponse> quotePage = quoteService.getQuotes(
                    installationType, structureType, null, myApplication, userId, role, pageable);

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

}


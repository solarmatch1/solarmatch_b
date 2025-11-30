package com.solarmatch.solarmatch.domain.quote.controller;

import com.solarmatch.solarmatch.domain.quote.dto.BidResponse;
import com.solarmatch.solarmatch.domain.quote.service.BidService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bid")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "13. 사용자 - 입찰", description = "사용자 입찰 조회 및 계약 API")
public class UserBidController {

    private final BidService bidService;
    private final JwtUtil jwtUtil;

    /**
     * 입찰 상세 조회
     */
    @GetMapping("/{bidId}")
    @Operation(
            summary = "입찰 상세 조회",
            description = "입찰 상세 정보를 조회합니다. (로그인 필수, 일반 사용자 및 파트너 모두 사용 가능)\n\n" +
                          "**응답 내용:**\n" +
                          "- 입찰 정보 (태양광 모듈, 인버터, 구조물, A/S 정보 등)\n" +
                          "- 파트너 정보 (회사명, 로고)\n" +
                          "- 입찰 가격 및 메시지\n" +
                          "- 파트너 시공사례 (페이지네이션)\n\n" +
                          "**시공사례 페이지네이션:**\n" +
                          "- `casePage`: 시공사례 페이지 번호 (1부터 시작, 기본값: 1)\n" +
                          "- `caseSize`: 시공사례 페이지 크기 (기본값: 4)\n\n" +
                          "**응답의 status 필드:**\n" +
                          "- `WAITING` (입찰대기): 입찰이 생성된 상태\n" +
                          "- `COMPLETED` (계약완료): 유저가 입찰을 수락한 상태\n" +
                          "- `CANCELED` (입찰취소): 파트너가 입찰을 취소한 상태\n\n" +
                          "**사용 예시:**\n" +
                          "- 일반 사용자: 견적 상세 페이지에서 입찰 카드를 클릭하여 상세 정보 확인\n" +
                          "- 파트너: 본인의 입찰 정보 확인"
    )
    public ResponseEntity<ApiResponse<BidResponse>> getBidDetail(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "입찰 ID", example = "1")
            @PathVariable Integer bidId,
            @Parameter(description = "시공사례 페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer casePage,
            @Parameter(description = "시공사례 페이지 크기", example = "4")
            @RequestParam(required = false, defaultValue = "4") Integer caseSize) {
        try {
            // 로그인 필수
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401)
                        .body(ApiResponse.error("로그인이 필요합니다."));
            }

            // 페이지 번호 유효성 검사
            if (casePage < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }

            BidResponse response = bidService.getBidDetail(bidId, casePage, caseSize);
            return ResponseEntity.ok(ApiResponse.success("입찰 조회에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("입찰 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("입찰 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 입찰 수락 (계약하기) - 유저만 가능
     */
    @PostMapping("/{bidId}/accept")
    @Operation(
            summary = "입찰 수락 (계약하기)",
            description = "유저가 파트너의 입찰을 수락하여 계약을 완료합니다.\n\n" +
                          "**조건:**\n" +
                          "- 일반 사용자(USER)만 가능\n" +
                          "- 본인의 견적만 수락 가능\n" +
                          "- 이미 수락된 입찰이 있으면 불가\n" +
                          "- 입찰 수락 시 견적 상태가 '입찰완료(COMPLETED)'로 변경됨\n\n" +
                          "**응답의 status 필드:**\n" +
                          "- 입찰 수락 후 `status`는 `COMPLETED` (계약완료)로 변경됨\n" +
                          "- `WAITING` (입찰대기): 입찰이 생성된 상태\n" +
                          "- `COMPLETED` (계약완료): 유저가 입찰을 수락한 상태\n" +
                          "- `CANCELED` (입찰취소): 파트너가 입찰을 취소한 상태\n\n" +
                          "**사용 예시:**\n" +
                          "- 견적 상세 페이지에서 입찰 카드를 클릭하여 상세 정보 확인 후 '계약하기' 버튼 클릭"
    )
    public ResponseEntity<ApiResponse<BidResponse>> acceptBid(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "입찰 ID", example = "1")
            @PathVariable Integer bidId) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);

            // 유저만 가능
            if (!"USER".equals(role)) {
                return ResponseEntity.status(403)
                        .body(ApiResponse.error("유저만 입찰을 수락할 수 있습니다."));
            }

            BidResponse response = bidService.acceptBid(bidId, userId);
            return ResponseEntity.ok(ApiResponse.success("입찰이 수락되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("입찰 수락 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("입찰 수락 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 수락 중 오류가 발생했습니다."));
        }
    }

}


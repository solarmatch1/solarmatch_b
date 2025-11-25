package com.solarmatch.solarmatch.domain.quote.controller;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.domain.quote.dto.BidRequest;
import com.solarmatch.solarmatch.domain.quote.dto.BidResponse;
import com.solarmatch.solarmatch.domain.quote.service.BidService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bid")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "12. 파트너 - 입찰", description = "파트너 입찰 API")
public class BidController {

    private final BidService bidService;
    private final JwtUtil jwtUtil;
    private final PartnerRepository partnerRepository;

    /**
     * 입찰 생성
     */
    @PostMapping("/{quoteId}")
    @Operation(
            summary = "입찰 요청",
            description = "파트너가 견적에 대해 입찰합니다.\n\n" +
                          "**입찰 조건:**\n" +
                          "- 파트너가 승인된 상태여야 함\n" +
                          "- 견적이 마감되지 않아야 함\n" +
                          "- 하나의 견적당 입찰은 1개만 가능\n" +
                          "- 하루 최대 5개의 입찰만 가능\n\n" +
                          "**응답의 status 필드:**\n" +
                          "- `WAITING` (입찰대기): 입찰이 생성된 상태\n" +
                          "- `COMPLETED` (계약완료): 유저가 입찰을 수락한 상태\n" +
                          "- `CANCELED` (입찰취소): 파트너가 입찰을 취소한 상태"
    )
    public ResponseEntity<ApiResponse<BidResponse>> createBid(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId,
            @Valid @RequestBody BidRequest request) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);

            // userId로 파트너 조회
            Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                    .orElseThrow(() -> new IllegalArgumentException("파트너 정보를 찾을 수 없습니다."));

            BidResponse response = bidService.createBid(partner.getId(), quoteId, request);
            return ResponseEntity.ok(ApiResponse.success("입찰이 완료되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("입찰 생성 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("입찰 생성 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 처리 중 오류가 발생했습니다."));
        }
    }

    /**
     * 입찰 취소 (파트너)
     */
    @DeleteMapping("/{bidId}")
    @Operation(
            summary = "입찰 취소",
            description = "파트너가 자신의 입찰을 취소합니다.\n\n" +
                          "**조건:**\n" +
                          "- 본인의 입찰만 취소 가능\n" +
                          "- 이미 수락된 입찰은 취소 불가"
    )
    public ResponseEntity<ApiResponse<Void>> cancelBid(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "입찰 ID", example = "1")
            @PathVariable Integer bidId) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);

            // userId로 파트너 조회
            Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                    .orElseThrow(() -> new IllegalArgumentException("파트너 정보를 찾을 수 없습니다."));

            bidService.cancelBid(bidId, partner.getId());
            return ResponseEntity.ok(ApiResponse.success("입찰이 취소되었습니다.", null));
        } catch (IllegalArgumentException e) {
            log.error("입찰 취소 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("입찰 취소 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 취소 중 오류가 발생했습니다."));
        }
    }

}


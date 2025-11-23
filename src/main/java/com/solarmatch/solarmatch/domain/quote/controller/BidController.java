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

import java.util.List;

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
                          "- 중복 입찰 불가"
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
     * 견적별 입찰 목록 조회
     */
    @GetMapping("/quote/{quoteId}")
    @Operation(
            summary = "견적별 입찰 목록 조회",
            description = "특정 견적에 대한 입찰 목록을 조회합니다."
    )
    public ResponseEntity<ApiResponse<List<BidResponse>>> getBidsByQuote(
            @Parameter(description = "견적 ID", example = "1")
            @PathVariable Integer quoteId) {
        try {
            List<BidResponse> responses = bidService.getBidsByQuote(quoteId);
            return ResponseEntity.ok(ApiResponse.success("입찰 목록 조회에 성공했습니다.", responses));
        } catch (Exception e) {
            log.error("입찰 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 파트너별 입찰 목록 조회
     */
    @GetMapping("/my")
    @Operation(
            summary = "내 입찰 목록 조회",
            description = "내가 한 입찰 목록을 조회합니다."
    )
    public ResponseEntity<ApiResponse<List<BidResponse>>> getMyBids(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Integer userId = jwtUtil.getUserIdFromToken(token);

            // userId로 파트너 조회
            Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                    .orElseThrow(() -> new IllegalArgumentException("파트너 정보를 찾을 수 없습니다."));

            List<BidResponse> responses = bidService.getBidsByPartner(partner.getId());
            return ResponseEntity.ok(ApiResponse.success("내 입찰 목록 조회에 성공했습니다.", responses));
        } catch (Exception e) {
            log.error("내 입찰 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("내 입찰 목록 조회 중 오류가 발생했습니다."));
        }
    }
}


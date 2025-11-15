package com.solarmatch.solarmatch.domain.partner.controller;

import com.solarmatch.solarmatch.domain.partner.dto.PartnerRequest;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerResponse;
import com.solarmatch.solarmatch.domain.partner.service.PartnerService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/partner")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "05. 사용자 - 파트너", description = "파트너 신청 API (사용자용)")
public class PartnerController {

    private final PartnerService partnerService;
    private final JwtUtil jwtUtil;

    /**
     * 파트너 신청
     */
    @PostMapping("/apply")
    @Operation(
        summary = "파트너 신청",
        description = "파트너로 신청합니다.\n\n" +
                      "**필수 정보:**\n" +
                      "- 업체명\n" +
                      "- 업체 주소\n" +
                      "- 업체 전화번호\n" +
                      "- 대표자 성명\n" +
                      "- 업체 이메일 주소\n" +
                      "- 활동경력 (년)\n" +
                      "- 활동 가능 지역 (최대 3개)\n\n" +
                      "**주의사항:**\n" +
                      "- 이미 신청한 경우 재신청 불가\n" +
                      "- 승인된 파트너는 재신청 불가"
    )
    public ResponseEntity<ApiResponse<PartnerResponse>> applyPartner(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody PartnerRequest request) {
        
        log.info("파트너 신청 요청");

        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);

            PartnerResponse response = partnerService.applyPartner(userId, request);
            return ResponseEntity.ok(
                ApiResponse.success("파트너 신청이 완료되었습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("파트너 신청 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("파트너 신청 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("파트너 신청 중 오류가 발생했습니다."));
        }
    }

    /**
     * 내 파트너 신청 조회
     */
    @GetMapping("/my-application")
    @Operation(
        summary = "내 파트너 신청 조회",
        description = "내가 신청한 파트너 신청 내역을 조회합니다."
    )
    public ResponseEntity<ApiResponse<PartnerResponse>> getMyPartnerApplication(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader) {
        
        log.info("내 파트너 신청 조회 요청");

        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);

            PartnerResponse response = partnerService.getMyPartnerApplication(userId);
            return ResponseEntity.ok(
                ApiResponse.success("파트너 신청 내역을 조회했습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("파트너 신청 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("파트너 신청 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("파트너 신청 조회 중 오류가 발생했습니다."));
        }
    }
}


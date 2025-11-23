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
                      "- 업체명 (companyName)\n" +
                      "- 업체 기본 주소 (baseAddress)\n" +
                      "- 업체 상세 주소 (detailAddress)\n" +
                      "- 업체 전화번호 (phone)\n" +
                      "- 대표자 성명 (representativeName)\n" +
                      "- 업체 이메일 주소 (companyEmail)\n" +
                      "- 활동경력 (experienceYears)\n" +
                      "- 활동 가능 지역 (serviceAreas, 최대 3개)\n" +
                      "- 로고 이미지 ID (logoImageId, 선택사항)\n\n" +
                      "**로고 이미지 동작 방식:**\n\n" +
                      "**1. DB 저장 방식:**\n" +
                      "- 기본 이미지 사용 시: `logoImageId`는 `null`로 저장\n" +
                      "- 실제 이미지 사용 시: `logoImageId`에 이미지 ID 저장\n\n" +
                      "**2. 응답 처리 (getLogoUrl()):**\n" +
                      "- 조회 시 `logoImageId`가 `null`이면 → 기본 이미지 URL 반환\n" +
                      "- 조회 시 `logoImageId`가 있으면 → 해당 이미지 URL 반환\n\n" +
                      "**3. 파트너 신청 시:**\n" +
                      "- **이미지 등록**: 이미지 업로드 API로 업로드 후 받은 ID를 `logoImageId`에 넣어주세요 (예: `logoImageId: 123`)\n" +
                      "- **기본 이미지 사용**: `logoImageId` 필드를 포함하지 않거나 `null`로 보내면 기본 이미지가 사용됩니다\n" +
                      "  - DB에는 `logoImageId`를 `null`로 저장하지만, 응답 시 기본 이미지 URL이 반환됩니다\n" +
                      "  - 기본 이미지는 모든 파트너가 공유하며, S3에 정적 파일로 저장됩니다\n" +
                      "- 업체 소개글 (companyIntroduction, 선택사항, 최대 5000자)\n\n" +
                      "**주의사항:**\n" +
                      "- 이미 대기 중인 신청이 있으면 재신청 불가 (PENDING 상태)\n" +
                      "- 이미 승인된 파트너는 재신청 불가 (APPROVED 상태)\n" +
                      "- 반려된 파트너 신청이 있으면 재신청 불가 (REJECTED 상태)\n\n" +
                      "**에러 메시지:**\n" +
                      "- \"이미 파트너 신청이 진행 중입니다.\" - 대기 중인 신청이 있는 경우\n" +
                      "- \"이미 승인된 파트너입니다.\" - 승인된 파트너인 경우\n" +
                      "- \"반려된 파트너 신청이 있습니다. 재신청할 수 없습니다.\" - 반려된 신청이 있는 경우"
    )
    public ResponseEntity<ApiResponse<PartnerResponse>> applyPartner(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody PartnerRequest request) {
        
        log.info("파트너 신청 요청: companyName={}, companyIntroduction={}", 
                request.getCompanyName(), 
                request.getCompanyIntroduction());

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
            log.warn("파트너 신청 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("파트너 신청 중 오류 발생: {}, 예외 타입: {}", e.getMessage(), e.getClass().getName(), e);
            // IllegalArgumentException이 다른 예외로 래핑된 경우를 대비
            Throwable cause = e.getCause();
            if (cause instanceof IllegalArgumentException) {
                log.warn("원인 예외 (IllegalArgumentException): {}", cause.getMessage());
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error(cause.getMessage()));
            }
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


package com.solarmatch.solarmatch.domain.auth.dto;

import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 사용자 정보 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "사용자 정보 응답")
public class UserInfoResponse {

    @Schema(description = "사용자 ID", example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;

    @Schema(description = "이메일", example = "user@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "이름", example = "홍길동",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "전화번호", example = "01012345678",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    @Schema(description = "가입 방법", example = "LOCAL",
            allowableValues = {"LOCAL", "KAKAO"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String provider;

    @Schema(description = "사용자 역할", example = "USER",
            allowableValues = {"USER", "ADMIN", "PARTNER"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String role;

    @Schema(description = "계정 활성화 여부", example = "true",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;

    @Schema(description = "가입일", example = "2024-01-15T09:30:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createdAt;

    @Schema(description = "파트너 지원 상태", example = "PENDING",
            allowableValues = {"PENDING", "APPROVED", "REJECTED"},
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String partnerStatus;

    @Schema(description = "파트너 정보 (파트너인 경우에만 포함)", example = "null")
    private PartnerResponse partner;

    @Schema(description = "시공사례 최신 3개 (파트너인 경우에만 포함)", example = "null")
    private List<ContractCaseResponse> recentContractCases;
}


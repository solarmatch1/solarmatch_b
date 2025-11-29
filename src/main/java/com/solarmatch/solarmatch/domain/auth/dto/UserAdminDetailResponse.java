package com.solarmatch.solarmatch.domain.auth.dto;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 관리자용 회원 상세 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "회원 상세 응답 (관리자용)")
public class UserAdminDetailResponse {

    @Schema(description = "사용자 ID", example = "1")
    private Integer id;

    @Schema(description = "이름", example = "홍길동")
    private String name;

    @Schema(description = "이메일", example = "user@example.com")
    private String email;

    @Schema(description = "휴대전화 번호", example = "010-1234-5678")
    private String phone;

    @Schema(description = "가입 방법", example = "LOCAL", allowableValues = {"LOCAL", "KAKAO"})
    private String provider;

    @Schema(description = "사용자 역할", example = "USER", allowableValues = {"USER", "ADMIN", "PARTNER"})
    private String role;

    @Schema(description = "계정 활성화 여부", example = "true")
    private Boolean isActive;

    @Schema(description = "가입일", example = "2024-01-15T09:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일", example = "2024-01-16T10:00:00")
    private LocalDateTime updatedAt;

    @Schema(description = "탈퇴일", example = "2024-01-20T15:00:00")
    private LocalDateTime deletedAt;

    @Schema(description = "파트너 정보 (파트너인 경우에만 포함)")
    private PartnerInfo partnerInfo;

    /**
     * 파트너 정보 내부 클래스
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "파트너 정보")
    public static class PartnerInfo {
        @Schema(description = "사용자 ID", example = "1")
        private Integer userId;

        @Schema(description = "업체명", example = "태양광 전문 설치업체")
        private String companyName;

        @Schema(description = "업체 기본 주소", example = "서울특별시 강남구 테헤란로 123")
        private String baseAddress;

        @Schema(description = "업체 상세 주소", example = "101호")
        private String detailAddress;

        @Schema(description = "업체 로고 이미지 URL (S3)", example = "https://s3.amazonaws.com/bucket/logo.png")
        private String logoUrl;

        @Schema(description = "업체 전화번호", example = "02-1234-5678")
        private String phone;

        @Schema(description = "대표자 성명", example = "홍길동")
        private String representativeName;

        @Schema(description = "업체 이메일 주소", example = "company@example.com")
        private String companyEmail;

        @Schema(description = "활동경력 (년)", example = "5")
        private Integer experienceYears;

        @Schema(description = "활동 가능 지역", example = "[\"서울/경기\", \"경남\", \"제주\"]")
        private java.util.List<String> serviceAreas;

        @Schema(description = "업체 소개글", example = "태양광 설치 전문 업체입니다.")
        private String companyIntroduction;

        @Schema(description = "파트너 신청 상태", example = "APPROVED", allowableValues = {"PENDING", "APPROVED", "REJECTED"})
        private String status;

        @Schema(description = "신청일", example = "2024-01-15T09:30:00")
        private LocalDateTime createdAt;

        @Schema(description = "수정일", example = "2024-01-16T10:00:00")
        private LocalDateTime updatedAt;

        @Schema(description = "시공 사례 목록 (페이지네이션)")
        private PageResponse<ContractCaseResponse> contractCases;
    }

    /**
     * Entity to DTO (페이지네이션)
     */
    public static UserAdminDetailResponse from(User user, Partner partner, String logoUrl, PageResponse<ContractCaseResponse> contractCases) {
        UserAdminDetailResponseBuilder builder = UserAdminDetailResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .provider(user.getProvider().name())
                .role(user.getRole().name())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .deletedAt(user.getDeletedAt());

        // 파트너 정보가 있으면 추가
        if (partner != null) {
            PartnerInfo partnerInfo = PartnerInfo.builder()
                    .userId(user.getId())  // Lazy Loading 방지를 위해 이미 조회된 user 사용
                    .companyName(partner.getCompanyName())
                    .baseAddress(partner.getBaseAddress())
                    .detailAddress(partner.getDetailAddress())
                    .logoUrl(logoUrl)
                    .phone(partner.getPhone())
                    .representativeName(partner.getRepresentativeName())
                    .companyEmail(partner.getCompanyEmail())
                    .experienceYears(partner.getExperienceYears())
                    .serviceAreas(partner.getServiceAreas())
                    .companyIntroduction(partner.getCompanyIntroduction())
                    .status(partner.getStatus().name())
                    .createdAt(partner.getCreatedAt())
                    .updatedAt(partner.getUpdatedAt())
                    .contractCases(contractCases)
                    .build();
            builder.partnerInfo(partnerInfo);
        }

        return builder.build();
    }

    /**
     * Entity to DTO (List - 하위 호환성 유지용)
     */
    public static UserAdminDetailResponse from(User user, Partner partner, String logoUrl, java.util.List<ContractCaseResponse> contractCasesList) {
        // List를 PageResponse로 변환 (페이지네이션 없이 전체 데이터)
        PageResponse<ContractCaseResponse> contractCases = null;
        if (contractCasesList != null) {
            contractCases = PageResponse.<ContractCaseResponse>builder()
                    .data(contractCasesList)
                    .total((long) contractCasesList.size())
                    .page(1)
                    .pageSize(contractCasesList.size())
                    .totalPages(1)
                    .hasPrevious(false)
                    .hasNext(false)
                    .build();
        }
        return from(user, partner, logoUrl, contractCases);
    }
}


package com.solarmatch.solarmatch.domain.auth.dto;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 관리자용 회원 목록 응답 DTO
 * 일반 회원일 때는 userInfo만, 파트너일 때는 partnerInfo만 포함
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "회원 목록 응답 (관리자용)")
public class UserAdminListResponse {

    @Schema(description = "구분", example = "USER", allowableValues = {"USER", "PARTNER"})
    private String category;

    @Schema(description = "일반 회원 정보 (일반 회원인 경우만 포함)")
    private UserInfo userInfo;

    @Schema(description = "파트너 정보 (파트너인 경우만 포함)")
    private PartnerInfo partnerInfo;

    /**
     * 일반 회원 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "일반 회원 정보")
    public static class UserInfo {
        @Schema(description = "사용자 ID", example = "1")
        private Integer id;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "이메일", example = "user@example.com")
        private String email;

        @Schema(description = "휴대전화 번호", example = "010-1234-5678")
        private String phone;

        @Schema(description = "가입 방식", example = "LOCAL", allowableValues = {"LOCAL", "KAKAO"})
        private String provider;

        @Schema(description = "파트너 지원 상태", example = "PENDING", allowableValues = {"PENDING", "APPROVED", "REJECTED"})
        private String partnerStatus;

        @Schema(description = "계정 활성화 여부", example = "true")
        private Boolean isActive;

        @Schema(description = "가입일", example = "2024-01-15T09:30:00")
        private LocalDateTime createdAt;

        @Schema(description = "탈퇴일", example = "2024-02-15T10:30:00")
        private LocalDateTime deletedAt;
    }

    /**
     * 파트너 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "파트너 정보")
    public static class PartnerInfo {
        @Schema(description = "사용자 ID", example = "1")
        private Integer userId;

        @Schema(description = "가입 방식", example = "LOCAL", allowableValues = {"LOCAL", "KAKAO"})
        private String provider;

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

        @Schema(description = "활동 가능 지역", example = "[\"서울\", \"경기\", \"인천\"]")
        private List<String> serviceAreas;

        @Schema(description = "파트너 신청 상태", example = "APPROVED", allowableValues = {"PENDING", "APPROVED", "REJECTED"})
        private String status;

        @Schema(description = "계정 활성화 여부", example = "true")
        private Boolean isActive;

        @Schema(description = "신청일", example = "2024-01-15T09:30:00")
        private LocalDateTime createdAt;

        @Schema(description = "가입일 (유저 가입일)", example = "2024-01-15T09:30:00")
        private LocalDateTime userCreatedAt;

        @Schema(description = "탈퇴일 (유저 탈퇴일)", example = "2024-02-15T10:30:00")
        private LocalDateTime userDeletedAt;

        @Schema(description = "승인일 (파트너 승인 날짜)", example = "2024-01-20T14:30:00")
        private LocalDateTime approvedAt;
    }

    /**
     * Entity to DTO - 일반 회원
     * @param user 사용자 엔티티
     * @param partnerStatus 파트너 지원 상태 (null: 파트너 지원 없음, PENDING: 대기 중, APPROVED: 승인됨, REJECTED: 반려됨)
     */
    public static UserAdminListResponse fromUser(User user, String partnerStatus) {
        UserInfo userInfo = UserInfo.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .provider(user.getProvider() != null ? user.getProvider().name() : "LOCAL")
                .partnerStatus(partnerStatus)
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .deletedAt(user.getDeletedAt())
                .build();

        return UserAdminListResponse.builder()
                .category("USER")
                .userInfo(userInfo)
                .partnerInfo(null)
                .build();
    }

    /**
     * Entity to DTO - 파트너
     */
    public static UserAdminListResponse fromPartner(Partner partner, String logoUrl) {
        PartnerInfo partnerInfo = PartnerInfo.builder()
                .userId(partner.getUser().getId())
                .provider(partner.getUser().getProvider() != null ? partner.getUser().getProvider().name() : "LOCAL")
                .companyName(partner.getCompanyName())
                .baseAddress(partner.getBaseAddress())
                .detailAddress(partner.getDetailAddress())
                .logoUrl(logoUrl)
                .phone(partner.getPhone())
                .representativeName(partner.getRepresentativeName())
                .companyEmail(partner.getCompanyEmail())
                .experienceYears(partner.getExperienceYears())
                .serviceAreas(partner.getServiceAreas())
                .status(partner.getStatus().name())
                .isActive(partner.getUser().getIsActive())
                .createdAt(partner.getCreatedAt())
                .userCreatedAt(partner.getUser().getCreatedAt())
                .userDeletedAt(partner.getUser().getDeletedAt())
                .approvedAt(partner.getApprovedAt())
                .build();

        return UserAdminListResponse.builder()
                .category("PARTNER")
                .userInfo(null)
                .partnerInfo(partnerInfo)
                .build();
    }
}


package com.solarmatch.solarmatch.domain.partner.dto;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 파트너 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "파트너 응답")
public class PartnerResponse {

    @Schema(description = "사용자 ID", example = "1")
    private Integer userId;

    @Schema(description = "업체명", example = "태양광 전문 설치업체")
    private String companyName;

    @Schema(description = "업체 주소", example = "서울특별시 강남구 테헤란로 123")
    private String address;

    @Schema(description = "업체 전화번호", example = "02-1234-5678")
    private String phone;

    @Schema(description = "대표자 성명", example = "홍길동")
    private String representativeName;

    @Schema(description = "업체 이메일 주소", example = "company@example.com")
    private String companyEmail;

    @Schema(description = "활동경력 (년)", example = "5")
    private Integer experienceYears;

    @Schema(description = "활동 가능 지역", example = "[\"서울/경기\", \"경남\", \"제주\"]")
    private List<String> serviceAreas;

    @Schema(description = "업체 소개글", example = "태양광 설치 전문 업체입니다.")
    private String companyIntroduction;

    @Schema(description = "파트너 신청 상태", example = "PENDING", allowableValues = {"PENDING", "APPROVED", "REJECTED"})
    private String status;

    @Schema(description = "신청일", example = "2024-01-15T09:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일", example = "2024-01-16T10:00:00")
    private LocalDateTime updatedAt;

    /**
     * Entity to DTO
     */
    public static PartnerResponse from(Partner partner) {
        return PartnerResponse.builder()
                .userId(partner.getUser().getId())
                .companyName(partner.getCompanyName())
                .address(partner.getAddress())
                .phone(partner.getPhone())
                .representativeName(partner.getRepresentativeName())
                .companyEmail(partner.getCompanyEmail())
                .experienceYears(partner.getExperienceYears())
                .serviceAreas(partner.getServiceAreas())
                .companyIntroduction(partner.getCompanyIntroduction())
                .status(partner.getStatus().name())
                .createdAt(partner.getCreatedAt())
                .updatedAt(partner.getUpdatedAt())
                .build();
    }
}


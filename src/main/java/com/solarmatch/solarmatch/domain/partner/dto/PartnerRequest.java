package com.solarmatch.solarmatch.domain.partner.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

/**
 * 파트너 신청 요청 DTO
 */
@Data
@Schema(description = "파트너 신청 요청")
public class PartnerRequest {

    @Schema(description = "업체명", example = "태양광 전문 설치업체", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "업체명을 입력해주세요.")
    @Size(max = 100, message = "업체명은 100자 이내로 입력해주세요.")
    private String companyName;

    @Schema(description = "업체 주소", example = "서울특별시 강남구 테헤란로 123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "업체 주소를 입력해주세요.")
    @Size(max = 255, message = "주소는 255자 이내로 입력해주세요.")
    private String address;

    @Schema(description = "업체 전화번호", example = "02-1234-5678", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "업체 전화번호를 입력해주세요.")
    @Size(max = 20, message = "전화번호는 20자 이내로 입력해주세요.")
    private String phone;

    @Schema(description = "대표자 성명", example = "홍길동", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "대표자 성명을 입력해주세요.")
    @Size(max = 50, message = "대표자 성명은 50자 이내로 입력해주세요.")
    private String representativeName;

    @Schema(description = "업체 이메일 주소", example = "company@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "업체 이메일 주소를 입력해주세요.")
    @Email(message = "유효한 이메일 주소를 입력해주세요.")
    @Size(max = 100, message = "이메일은 100자 이내로 입력해주세요.")
    private String companyEmail;

    @Schema(description = "활동경력 (년)", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "활동경력을 입력해주세요.")
    @Min(value = 0, message = "활동경력은 0 이상이어야 합니다.")
    private Integer experienceYears;

    @Schema(description = "활동 가능 지역 (최대 3개)", example = "[\"서울/경기\", \"경남\", \"제주\"]", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "활동 가능 지역을 입력해주세요.")
    @Size(min = 1, max = 3, message = "활동 가능 지역은 1개 이상 3개 이하여야 합니다.")
    private List<@NotBlank(message = "지역명을 입력해주세요.") @Size(max = 50, message = "지역명은 50자 이내로 입력해주세요.") String> serviceAreas;
}


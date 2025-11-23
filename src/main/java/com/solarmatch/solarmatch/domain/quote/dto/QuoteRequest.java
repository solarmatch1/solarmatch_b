package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 견적 요청 DTO
 */
@Data
@Schema(description = "견적 요청")
public class QuoteRequest {

    @Schema(description = "설치 방식 (roof, canopy, building, design, small)", example = "roof", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "설치 방식을 선택해주세요.")
    private String installationType;

    @Schema(description = "구조 타입 (residential-solar, commercial-ppa, maintenance-as, insurance-warranty, mowing-drone)", example = "residential-solar", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "구조 타입을 선택해주세요.")
    private String structureType;

    @Schema(description = "기본 주소", example = "서울특별시 강남구 테헤란로", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "주소를 입력해주세요.")
    private String baseAddress;

    @Schema(description = "상세 주소", example = "123번지 456호", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "상세 주소를 입력해주세요.")
    private String detailAddress;

    @Schema(description = "현재 한전 용량 (kw, 소수점 3자리)", example = "99.760", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "현재 한전 용량을 입력해주세요.")
    @DecimalMin(value = "0.001", message = "용량은 0보다 큰 값이어야 합니다.")
    private BigDecimal currentCapacity;

    @Schema(description = "설치 예정 용량 (kw, 소수점 3자리)", example = "150.000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "설치 예정 용량을 입력해주세요.")
    @DecimalMin(value = "0.001", message = "용량은 0보다 큰 값이어야 합니다.")
    private BigDecimal plannedCapacity;

    @Schema(description = "월평균 사용량 (kw, 소수점 3자리)", example = "200.500")
    @DecimalMin(value = "0.001", message = "용량은 0보다 큰 값이어야 합니다.")
    private BigDecimal monthlyAverageUsage;

    @Schema(description = "기타 요청사항 (자유 텍스트)", example = "단독주택, 기와 지붕입니다. 남향으로 설치 부탁드립니다. 추가로 배터리 시스템도 함께 설치하고 싶습니다.")
    private String otherRequests;

    @Schema(description = "첨부 이미지 ID 목록 (최대 10개)", example = "[1, 2, 3]")
    private List<Integer> imageIds;
}


package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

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

    @Schema(description = "상세 주소", example = "123번지 456호")
    private String detailAddress;

    @Schema(description = "현재 한전 용량 (kw)", example = "99.76")
    @Positive(message = "용량은 0보다 큰 값이어야 합니다.")
    private Double currentCapacity;

    @Schema(description = "설치 예정 용량 (kw)", example = "3.0", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "설치 예정 용량을 입력해주세요.")
    @Positive(message = "용량은 0보다 큰 값이어야 합니다.")
    private Double plannedCapacity;

    @Schema(description = "월평균 사용량 (kw)", example = "200.5")
    @Positive(message = "용량은 0보다 큰 값이어야 합니다.")
    private Double monthlyAverageUsage;

    @Schema(description = "기타 요청사항", example = "단독주택, 기와 지붕")
    private String otherRequests;

    @Schema(description = "첨부 이미지 ID 목록 (최대 10개)", example = "[1, 2, 3]")
    private List<Integer> imageIds;
}


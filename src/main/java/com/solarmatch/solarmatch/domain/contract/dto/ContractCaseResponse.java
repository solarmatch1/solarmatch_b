package com.solarmatch.solarmatch.domain.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 시공 사례 응답 DTO (파트너 상세 조회용)
 */
@Data
@Builder
@Schema(description = "시공 사례 응답")
public class ContractCaseResponse {

    @Schema(description = "계약 ID", example = "1")
    private Integer contractId;

    @Schema(description = "제목", example = "경상북도 성주군 주택용 150.000kw")
    private String title;

    @Schema(description = "기본 주소", example = "경상북도 성주군")
    private String baseAddress;

    @Schema(description = "상세 주소", example = "성주읍 경산리 123-45")
    private String detailAddress;

    @Schema(description = "설치 예정 용량 (kw)", example = "150.0")
    private BigDecimal plannedCapacity;

    @Schema(description = "대표 사진 URL", example = "https://...")
    private String representativePhotoUrl;
}


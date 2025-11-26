package com.solarmatch.solarmatch.domain.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * 계약 목록 응답 DTO
 */
@Data
@Builder
@Schema(description = "계약 목록 응답")
public class ContractResponse {

    @Schema(description = "계약 ID", example = "1")
    private Integer id;

    @Schema(description = "견적 ID", example = "1")
    private Integer quoteId;

    @Schema(description = "입찰 ID", example = "1")
    private Integer bidId;

    @Schema(description = "계약 이름", example = "경상북도 성주군 주택용 태양광 3.000kw")
    private String contractName;

    @Schema(description = "구조 타입", example = "주택용 태양광")
    private String structureType;

    @Schema(description = "설치 방식", example = "지붕형(기본형)")
    private String installationType;

    @Schema(description = "입찰 업체", example = "솔라매치")
    private String companyName;

    @Schema(description = "계약일", example = "2025-10-14")
    private LocalDate contractDate;

    @Schema(description = "계약 금액 (만원)", example = "201")
    private Double contractAmount;
}


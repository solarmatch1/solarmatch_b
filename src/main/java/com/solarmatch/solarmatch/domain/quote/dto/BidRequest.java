package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 입찰 요청 DTO
 */
@Data
@Schema(description = "입찰 요청")
public class BidRequest {

    @Schema(description = "입찰 가격 (만원 단위)", example = "500.0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double bidPrice;

    @Schema(description = "태양광 모듈", example = "한화큐셀 Q.PEAK DUO BLK ML-G10+")
    private String solarModule;

    @Schema(description = "태양광 모듈 제조국 (국내산/해외산)", example = "국내산", allowableValues = {"국내산", "해외산"})
    private String solarModuleOrigin;

    @Schema(description = "인버터", example = "삼성전자 인버터")
    private String inverter;

    @Schema(description = "인버터 제조국 (국내산/해외산)", example = "국내산", allowableValues = {"국내산", "해외산"})
    private String inverterOrigin;

    @Schema(description = "구조물", example = "알루미늄 구조물")
    private String structure;

    @Schema(description = "A/S 정보", example = "10년 무상 A/S, 25년 성능 보증")
    private String asInfo;

    @Schema(description = "입찰 메시지", example = "최선을 다해 시공하겠습니다.")
    private String memo;
}


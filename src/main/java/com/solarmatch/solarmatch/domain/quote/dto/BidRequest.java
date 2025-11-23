package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 입찰 요청 DTO
 */
@Data
@Schema(description = "입찰 요청")
public class BidRequest {

    @Schema(description = "입찰 가격 (만원 단위)", example = "500.0")
    private Double bidPrice;

    @Schema(description = "입찰 메모", example = "최선을 다해 시공하겠습니다.")
    private String memo;
}


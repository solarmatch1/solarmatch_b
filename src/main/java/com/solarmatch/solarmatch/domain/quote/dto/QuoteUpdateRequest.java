package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 견적 수정 요청 DTO (관리자용)
 */
@Data
@Schema(description = "견적 수정 요청 (관리자용)")
public class QuoteUpdateRequest {

    @Schema(description = "마감 시간 (24, 48, 72시간 중 하나)", example = "48")
    @Positive(message = "마감 시간은 양수여야 합니다.")
    private Integer deadlineHours;

    @Schema(description = "상태 (BID_WAITING, BID_COMPLETED, CLOSED, CANCELLED)", example = "BID_WAITING")
    private String status;
}


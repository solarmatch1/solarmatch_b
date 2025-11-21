package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 오늘 가입 고객 통계 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "오늘 가입 고객 통계 응답")
public class TodayRegistrationStatsResponse {

    @Schema(description = "전체 가입 고객 수 (오늘 가입한 모든 회원)", example = "29", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long total;

    @Schema(description = "파트너 가입 고객 수 (오늘 승인된 파트너)", example = "14", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long partner;
}


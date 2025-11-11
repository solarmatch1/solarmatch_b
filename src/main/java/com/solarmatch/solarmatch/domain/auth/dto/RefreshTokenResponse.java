package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 토큰 갱신 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "토큰 갱신 응답")
public class RefreshTokenResponse {

    @Schema(description = "새로운 액세스 토큰 (유효기간: 15분)", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String accessToken;

    @Schema(description = "토큰 타입", example = "Bearer",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Builder.Default
    private String tokenType = "Bearer";
}


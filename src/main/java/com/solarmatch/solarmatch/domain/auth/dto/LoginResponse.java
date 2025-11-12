package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 로그인 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "로그인 응답")
public class LoginResponse {

    @Schema(description = "액세스 토큰 (유효기간: 15분)", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String accessToken;

    @Schema(description = "리프레시 토큰 (유효기간: 7일)", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;

    @Schema(description = "토큰 타입", example = "Bearer",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Builder.Default
    private String tokenType = "Bearer";

    @Schema(description = "사용자 ID", example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer userId;

    @Schema(description = "사용자 이메일", example = "test@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "사용자 이름", example = "홍길동",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "사용자 역할", example = "USER",
            allowableValues = {"USER", "ADMIN"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String role;
}


package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 계정 찾기 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "계정 찾기 응답")
public class FindAccountResponse {
    
    @Schema(description = "마스킹된 이메일", example = "te**@example.com", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String maskedEmail;
    
    @Schema(description = "가입 방법", example = "LOCAL", 
            allowableValues = {"LOCAL", "KAKAO"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String provider;
    
    @Schema(description = "계정 가입일", example = "2024-01-15T09:30:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createdAt;
}


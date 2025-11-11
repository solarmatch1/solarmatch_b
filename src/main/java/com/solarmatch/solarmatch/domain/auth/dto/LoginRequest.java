package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 로그인 요청 DTO
 */
@Data
@Schema(description = "로그인 요청")
public class LoginRequest {

    @Schema(description = "이메일", example = "test@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "비밀번호", example = "Password123!",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}


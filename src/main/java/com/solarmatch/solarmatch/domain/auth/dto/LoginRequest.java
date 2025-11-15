package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 로그인 요청 DTO
 */
@Data
@Schema(description = "로그인 요청")
public class LoginRequest {

    @Schema(description = "이메일", example = "admin@solarmatch.co.kr",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "비밀번호", example = "solarmatch12!",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}


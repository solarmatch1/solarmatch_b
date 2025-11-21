package com.solarmatch.solarmatch.domain.email.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "이메일 인증 코드 확인 요청")
public class EmailVerifyCodeRequest {
    
    @Schema(description = "이메일 주소", example = "user@example.com", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
    
    @Schema(description = "인증 코드 (6자리)", example = "123456", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String verificationCode;
}


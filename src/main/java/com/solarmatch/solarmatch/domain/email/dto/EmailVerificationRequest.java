package com.solarmatch.solarmatch.domain.email.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "이메일 인증 코드 전송 요청")
public class EmailVerificationRequest {
    
    @Schema(description = "이메일 주소", example = "user@example.com", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
}


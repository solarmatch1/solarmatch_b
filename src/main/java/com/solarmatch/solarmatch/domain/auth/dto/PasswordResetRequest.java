package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비밀번호 재설정 요청")
public class PasswordResetRequest {
    
    @Schema(description = "이메일 주소", example = "user@example.com", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
}



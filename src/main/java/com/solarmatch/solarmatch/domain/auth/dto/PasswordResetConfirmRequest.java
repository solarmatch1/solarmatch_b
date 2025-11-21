package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비밀번호 재설정 확인 요청")
public class PasswordResetConfirmRequest {
    
    @Schema(description = "비밀번호 재설정 토큰 (이메일로 전송된 토큰)", 
            example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String token;
    
    @Schema(description = "새 비밀번호 (8~16자, 영문, 숫자, 특수문자 포함)", 
            example = "NewPassword123!",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}



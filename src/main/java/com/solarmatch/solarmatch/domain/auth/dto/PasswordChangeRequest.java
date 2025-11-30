package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비밀번호 변경 요청 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비밀번호 변경 요청")
public class PasswordChangeRequest {
    
    @NotBlank(message = "현재 비밀번호를 입력해주세요.")
    @Schema(description = "현재 비밀번호", example = "CurrentPassword123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String currentPassword;
    
    @NotBlank(message = "새 비밀번호를 입력해주세요.")
    @Schema(description = "새 비밀번호 (8~16자, 영문/숫자/특수문자 포함)", example = "NewPassword123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}


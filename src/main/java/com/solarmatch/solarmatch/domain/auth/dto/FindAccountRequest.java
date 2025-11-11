package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 계정 찾기 요청 DTO
 */
@Data
@Schema(description = "계정 찾기 요청")
public class FindAccountRequest {
    
    @Schema(description = "이름 (실명)", example = "왕길동", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;
    
    @Schema(description = "휴대폰번호 (하이픈 없이, SMS 인증 완료 필수)", example = "01012345678",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String phoneNumber;
}


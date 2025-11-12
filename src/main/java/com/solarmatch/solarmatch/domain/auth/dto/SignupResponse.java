package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "회원가입 응답")
public class SignupResponse {
    
    @Schema(description = "사용자 ID")
    private Integer id;
    
    @Schema(description = "이메일 주소")
    private String email;
    
    @Schema(description = "이름")
    private String name;
    
    @Schema(description = "전화번호")
    private String phone;
    
    @Schema(description = "사용자 역할", allowableValues = {"USER", "ADMIN"})
    private String role;

    @Schema(description = "가입 일시")
    private LocalDateTime createdAt;
}


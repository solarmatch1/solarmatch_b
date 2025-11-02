package com.solarmatch.solarmatch.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "회원가입 요청")
public class SignupRequest {
    
    @Schema(description = "이메일 주소", example = "rbdnd12@gmail.com", required = true)
    private String email;
    
    @Schema(description = "비밀번호 (8~16자, 영문, 숫자, 특수문자 포함)", example = "Password123!", required = true)
    private String password;
    
    @Schema(description = "이름", example = "왕규웅", required = true)
    private String name;
    
    @Schema(description = "전화번호 (010XXXXXXXX 형식)", example = "01062795026", required = true)
    private String phone;
}


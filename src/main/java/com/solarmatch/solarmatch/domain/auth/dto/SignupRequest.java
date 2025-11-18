package com.solarmatch.solarmatch.domain.auth.dto;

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

    @Schema(description = "비밀번호 (LOCAL 회원가입 시 필수, 8~16자, 영문, 숫자, 특수문자 포함)", example = "Password123!")
    private String password;

    @Schema(description = "이름", example = "왕규웅", required = true)
    private String name;

    @Schema(description = "전화번호 (010XXXXXXXX 형식)", example = "01062795026", required = true)
    private String phone;
    
    @Schema(description = "가입 방법 (LOCAL: 로컬 회원가입, KAKAO: 카카오 회원가입)", 
            example = "LOCAL", allowableValues = {"LOCAL", "KAKAO"}, defaultValue = "LOCAL")
    private String provider = "LOCAL";
    
    @Schema(description = "소셜 ID (KAKAO 회원가입 시 필수, 카카오 사용자 ID)", example = "1234567890")
    private String socialId;
}



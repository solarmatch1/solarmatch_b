package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "카카오 회원가입 정보 응답")
public class KakaoSignupInfoResponse {
    @Schema(description = "카카오 사용자 ID (socialId, 회원가입 시 필수)", example = "1234567890")
    private String socialId;
    
    @Schema(description = "카카오 이메일", example = "user@example.com")
    private String email;

    @Schema(description = "카카오 전화번호", example = "01012345678")
    private String phone;

    @Schema(description = "카카오 닉네임", example = "홍길동")
    private String name;

    @Schema(description = "이메일 인증 상태 (카카오에서 가져왔으므로 true)", example = "true")
    private Boolean emailVerified;

    @Schema(description = "전화번호 인증 상태 (카카오에서 가져왔으므로 true)", example = "true")
    private Boolean phoneVerified;
}


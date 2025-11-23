package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "카카오 로그인 요청")
public class KakaoLoginRequest {
    @Schema(description = "카카오 인증 코드", example = "authorization_code_from_kakao", required = true)
    private String code;
}


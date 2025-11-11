package com.solarmatch.solarmatch.domain.sms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "SMS 인증 코드 전송 요청")
public class SmsVerificationRequest {
    
    @Schema(description = "전화번호 (010XXXXXXXX 형식)", 
            example = "01012345678", 
            required = true)
    private String phoneNumber;
}


package com.solarmatch.solarmatch.domain.email.dto;

import lombok.Data;

@Data
public class EmailVerifyCodeRequest {
    private String email;
    private String verificationCode;
}


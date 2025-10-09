package com.solarmatch.solarmatch.dto;

import lombok.Data;

@Data
public class EmailVerifyCodeRequest {
    private String email;
    private String verificationCode;
}


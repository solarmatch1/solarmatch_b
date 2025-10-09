package com.solarmatch.solarmatch.controller;

import com.solarmatch.solarmatch.dto.ApiResponse;
import com.solarmatch.solarmatch.dto.EmailVerificationRequest;
import com.solarmatch.solarmatch.dto.EmailVerifyCodeRequest;
import com.solarmatch.solarmatch.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
@Slf4j
public class EmailController {
    
    private final EmailService emailService;
    
    /**
     * 이메일 인증 코드 전송
     */
    @PostMapping("/send-verification")
    public ResponseEntity<ApiResponse<Void>> sendVerificationEmail(
            @RequestBody EmailVerificationRequest request) {
        try {
            String message = emailService.sendVerificationEmail(request.getEmail());
            return ResponseEntity.ok(ApiResponse.success(message));
        } catch (Exception e) {
            log.error("인증 이메일 전송 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("인증 이메일 전송에 실패했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 인증 코드 확인
     */
    @PostMapping("/verify-code")
    public ResponseEntity<ApiResponse<Void>> verifyCode(
            @RequestBody EmailVerifyCodeRequest request) {
        try {
            boolean isVerified = emailService.verifyCode(
                    request.getEmail(), 
                    request.getVerificationCode()
            );
            
            if (isVerified) {
                return ResponseEntity.ok(ApiResponse.success("이메일 인증이 완료되었습니다."));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("인증 코드가 올바르지 않거나 만료되었습니다."));
            }
        } catch (Exception e) {
            log.error("인증 코드 확인 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("인증 코드 확인에 실패했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 이메일 인증 상태 확인
     */
    @GetMapping("/check-verification")
    public ResponseEntity<ApiResponse<Boolean>> checkVerification(
            @RequestParam String email) {
        try {
            boolean isVerified = emailService.isEmailVerified(email);
            return ResponseEntity.ok(
                    ApiResponse.success(
                            isVerified ? "인증된 이메일입니다." : "인증되지 않은 이메일입니다.", 
                            isVerified
                    )
            );
        } catch (Exception e) {
            log.error("이메일 인증 상태 확인 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("이메일 인증 상태 확인에 실패했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 만료된 인증 코드 정리 (관리자용 또는 스케줄러용)
     */
    @DeleteMapping("/cleanup-expired")
    public ResponseEntity<ApiResponse<Void>> cleanupExpiredVerifications() {
        try {
            emailService.cleanupExpiredVerifications();
            return ResponseEntity.ok(ApiResponse.success("만료된 인증 코드가 정리되었습니다."));
        } catch (Exception e) {
            log.error("만료된 인증 코드 정리 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("만료된 인증 코드 정리에 실패했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 개발용: 이메일로 저장된 인증 코드 조회
     */
    @GetMapping("/debug/get-code")
    public ResponseEntity<ApiResponse<String>> getVerificationCode(
            @RequestParam String email) {
        try {
            String code = emailService.getVerificationCodeForDebug(email);
            if (code != null) {
                return ResponseEntity.ok(ApiResponse.success("저장된 인증 코드", code));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("해당 이메일의 인증 코드가 없습니다."));
            }
        } catch (Exception e) {
            log.error("인증 코드 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("인증 코드 조회에 실패했습니다: " + e.getMessage()));
        }
    }
}


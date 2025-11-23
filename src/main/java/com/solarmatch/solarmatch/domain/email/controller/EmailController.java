package com.solarmatch.solarmatch.domain.email.controller;

import com.solarmatch.solarmatch.domain.email.dto.EmailVerificationRequest;
import com.solarmatch.solarmatch.domain.email.dto.EmailVerifyCodeRequest;
import com.solarmatch.solarmatch.domain.email.service.EmailService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "09. 사용자 - 이메일 인증", description = "이메일 인증 관련 API")
public class EmailController {
    
    private final EmailService emailService;
    
    /**
     * 이메일 인증 코드 전송
     */
    @Operation(summary = "이메일 인증 코드 전송", description = "입력한 이메일로 6자리 인증 코드를 전송합니다.")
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
    @Operation(summary = "인증 코드 확인", description = "이메일로 받은 인증 코드를 확인합니다.")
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
    @Hidden
    @Operation(summary = "이메일 인증 상태 확인", description = "이메일이 인증되었는지 확인합니다.")
    @GetMapping("/check-verification")
    public ResponseEntity<ApiResponse<Boolean>> checkVerification(
            @Parameter(description = "확인할 이메일 주소") @RequestParam String email) {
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
    @Hidden
    @Operation(summary = "만료된 인증 코드 정리", description = "만료된 인증 코드를 데이터베이스에서 삭제합니다.")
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
    @Hidden
    @Operation(summary = "[개발용] 인증 코드 조회", description = "개발/테스트용으로 저장된 인증 코드를 조회합니다.")
    @GetMapping("/debug/get-code")
    public ResponseEntity<ApiResponse<String>> getVerificationCode(
            @Parameter(description = "조회할 이메일 주소") @RequestParam String email) {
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


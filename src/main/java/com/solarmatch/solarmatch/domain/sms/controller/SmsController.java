package com.solarmatch.solarmatch.domain.sms.controller;

import com.solarmatch.solarmatch.domain.sms.dto.SmsVerificationRequest;
import com.solarmatch.solarmatch.domain.sms.dto.SmsVerifyCodeRequest;
import com.solarmatch.solarmatch.domain.sms.service.SmsService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sms")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "08. 사용자 - SMS 인증", description = "SMS 인증 관련 API")
public class SmsController {
    
    private final SmsService smsService;
    
    /**
     * SMS 인증 코드 전송
     */
    @PostMapping("/send-verification")
    @Operation(
        summary = "SMS 인증 코드 전송", 
        description = "전화번호로 6자리 인증 코드를 SMS로 전송합니다.\n\n" +
                      "- 전화번호 형식: 010XXXXXXXX (예: 01012345678)\n" +
                      "- 유효시간: 3분\n" +
                      "- 샌드박스 모드: AWS SNS에서 인증된 전화번호로만 발송 가능"
    )
    public ResponseEntity<ApiResponse<String>> sendVerificationCode(
            @RequestBody SmsVerificationRequest request) {
        
        log.info("SMS 인증 코드 전송 요청: {}", request.getPhoneNumber());
        
        try {
            String message = smsService.sendVerificationSms(request.getPhoneNumber());
            return ResponseEntity.ok(ApiResponse.success(message));
            
        } catch (IllegalArgumentException e) {
            log.error("SMS 전송 실패 (잘못된 입력): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("SMS 전송 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("SMS 전송에 실패했습니다."));
        }
    }
    
    /**
     * SMS 인증 코드 검증
     */
    @PostMapping("/verify-code")
    @Operation(
        summary = "SMS 인증 코드 검증", 
        description = "전화번호와 인증 코드를 확인하여 인증을 완료합니다.\n\n" +
                      "- 전화번호 형식: 010XXXXXXXX (예: 01012345678)\n" +
                      "- 인증 코드: SMS로 받은 6자리 숫자\n" +
                      "- 유효시간: 3분 (만료 시 재전송 필요)"
    )
    public ResponseEntity<ApiResponse<String>> verifyCode(
            @RequestBody SmsVerifyCodeRequest request) {
        
        log.info("SMS 인증 코드 검증 요청: {}", request.getPhoneNumber());
        
        try {
            boolean isVerified = smsService.verifyCode(
                    request.getPhoneNumber(), 
                    request.getCode()
            );
            
            if (isVerified) {
                return ResponseEntity.ok(ApiResponse.success("인증이 완료되었습니다."));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("인증 코드가 올바르지 않거나 만료되었습니다."));
            }
            
        } catch (Exception e) {
            log.error("SMS 인증 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("인증 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 전화번호 인증 여부 확인
     */
    @Hidden
    @GetMapping("/check-verified")
    @Operation(
        summary = "전화번호 인증 여부 확인", 
        description = "전화번호가 인증되었는지 확인합니다.\n\n" +
                      "- 전화번호 형식: 010XXXXXXXX (예: 01012345678)\n" +
                      "- 반환값: true (인증됨) / false (미인증)"
    )
    public ResponseEntity<ApiResponse<Boolean>> checkVerified(
            @RequestParam 
            @io.swagger.v3.oas.annotations.Parameter(
                description = "전화번호 (010XXXXXXXX)", 
                example = "01012345678",
                required = true
            )
            String phoneNumber) {
        
        log.info("전화번호 인증 여부 확인: {}", phoneNumber);
        
        try {
            boolean isVerified = smsService.isPhoneNumberVerified(phoneNumber);
            return ResponseEntity.ok(ApiResponse.success("인증 상태 조회 완료", isVerified));
            
        } catch (Exception e) {
            log.error("인증 여부 확인 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("확인 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 개발용: 인증 코드 조회
     */
    @Hidden
    @GetMapping("/debug/get-code")
    @Operation(
        summary = "[개발용] 인증 코드 조회", 
        description = "개발/테스트 목적으로 전화번호의 인증 코드를 조회합니다.\n\n" +
                      "⚠️ 프로덕션 환경에서는 제거 필요"
    )
    public ResponseEntity<ApiResponse<String>> getCodeForDebug(
            @RequestParam 
            @io.swagger.v3.oas.annotations.Parameter(
                description = "전화번호 (010XXXXXXXX)", 
                example = "01012345678",
                required = true
            )
            String phoneNumber) {
        
        log.info("디버그: 인증 코드 조회 요청 - {}", phoneNumber);
        
        try {
            String code = smsService.getVerificationCodeForDebug(phoneNumber);
            
            if (code != null) {
                return ResponseEntity.ok(ApiResponse.success(code));
            } else {
                return ResponseEntity.notFound()
                        .build();
            }
            
        } catch (Exception e) {
            log.error("코드 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("조회 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 만료된 인증 코드 정리
     */
    @Hidden
    @PostMapping("/cleanup")
    @Operation(
        summary = "만료된 인증 코드 정리", 
        description = "만료된 SMS 인증 코드를 데이터베이스에서 삭제합니다.\n\n" +
                      "- 3분 이상 지난 인증 코드 삭제\n" +
                      "- 정기적으로 실행하여 DB 정리"
    )
    public ResponseEntity<ApiResponse<String>> cleanupExpiredVerifications() {
        
        log.info("만료된 SMS 인증 코드 정리 요청");
        
        try {
            smsService.cleanupExpiredVerifications();
            return ResponseEntity.ok(ApiResponse.success("정리가 완료되었습니다."));
            
        } catch (Exception e) {
            log.error("정리 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("정리 중 오류가 발생했습니다."));
        }
    }
}


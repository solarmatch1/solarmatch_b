package com.solarmatch.solarmatch.controller;

import com.solarmatch.solarmatch.dto.ApiResponse;
import com.solarmatch.solarmatch.dto.FindAccountRequest;
import com.solarmatch.solarmatch.dto.FindAccountResponse;
import com.solarmatch.solarmatch.dto.SignupRequest;
import com.solarmatch.solarmatch.dto.SignupResponse;
import com.solarmatch.solarmatch.service.AuthService;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "인증", description = "회원가입 및 로그인 관련 API")
public class AuthController {
    
    private final AuthService authService;
    
    /**
     * 회원가입
     */
    @PostMapping("/signup")
    @Operation(
        summary = "회원가입", 
        description = "로컬 계정으로 회원가입합니다.\n\n" +
                      "**회원가입 전 필수 조건:**\n" +
                      "- 이메일 인증 완료 (`/api/email/verify-code`)\n" +
                      "- 전화번호 인증 완료 (`/api/sms/verify-code`)\n\n" +
                      "**입력 형식:**\n" +
                      "- 이메일: 유효한 이메일 형식\n" +
                      "- 비밀번호: 8~16자, 영문, 숫자, 특수문자 포함\n" +
                      "- 이름: 실명\n" +
                      "- 전화번호: 010XXXXXXXX 형식"
    )
    public ResponseEntity<ApiResponse<SignupResponse>> signup(
            @RequestBody SignupRequest request) {
        
        log.info("회원가입 요청: email={}", request.getEmail());
        
        try {
            SignupResponse response = authService.signup(request);
            return ResponseEntity.ok(ApiResponse.success("회원가입이 완료되었습니다.", response));
            
        } catch (IllegalArgumentException e) {
            log.error("회원가입 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("회원가입 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원가입 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 계정 찾기 (이름 + 휴대폰번호)
     */
    @PostMapping("/find-account")
    @Operation(
        summary = "계정 찾기",
        description = "이름과 인증된 휴대폰번호로 계정을 찾습니다.\n\n" +
                      "**처리 순서:**\n" +
                      "1. 이름 입력\n" +
                      "2. 휴대폰 인증 완료 (SMS 인증 필수)\n" +
                      "3. 계정 조회\n\n" +
                      "**응답 정보:**\n" +
                      "- 이메일 (마스킹 처리): te**@example.com\n" +
                      "- 가입 방법: LOCAL (이메일 가입) / KAKAO (카카오 가입)\n" +
                      "- 가입일\n\n" +
                      "**주의사항:**\n" +
                      "- 휴대폰 인증이 완료되어야 합니다 (/api/sms/verify-code)\n" +
                      "- 인증 유효시간: 10분\n" +
                      "- 같은 전화번호로 카카오/로컬 계정이 모두 있을 수 있습니다 (배열로 반환)"
    )
    public ResponseEntity<ApiResponse<List<FindAccountResponse>>> findAccount(
            @RequestBody FindAccountRequest request) {
        
        log.info("계정 찾기 요청: name={}", request.getName());
        
        try {
            List<FindAccountResponse> response = authService.findAccount(request);
            
            String message = response.size() == 1 
                ? "계정을 찾았습니다." 
                : String.format("계정을 %d개 찾았습니다.", response.size());
            
            return ResponseEntity.ok(ApiResponse.success(message, response));
            
        } catch (IllegalArgumentException e) {
            log.error("계정 찾기 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("계정 찾기 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("계정 찾기 처리 중 오류가 발생했습니다."));
        }
    }
}


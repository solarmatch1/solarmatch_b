package com.solarmatch.solarmatch.controller;

import com.solarmatch.solarmatch.dto.ApiResponse;
import com.solarmatch.solarmatch.dto.SignupRequest;
import com.solarmatch.solarmatch.dto.SignupResponse;
import com.solarmatch.solarmatch.service.AuthService;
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
}


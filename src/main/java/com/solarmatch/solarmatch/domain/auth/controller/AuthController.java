package com.solarmatch.solarmatch.domain.auth.controller;

import com.solarmatch.solarmatch.domain.auth.dto.*;
import com.solarmatch.solarmatch.domain.auth.service.AuthService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import jakarta.validation.Valid;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "06. 사용자 - 인증", description = "회원가입 및 로그인 관련 API")
public class AuthController {
    
    private final AuthService authService;
    private final JwtUtil jwtUtil;
    
    /**
     * 회원가입
     */
    @PostMapping("/signup")
    @Operation(
        summary = "회원가입", 
        description = "로컬 계정 또는 카카오 계정으로 회원가입합니다.\n\n" +
                      "**가입 방법 (provider):**\n" +
                      "- `LOCAL`: 로컬 회원가입 (기본값)\n" +
                      "- `KAKAO`: 카카오 회원가입\n\n" +
                      "**로컬 회원가입 (provider=LOCAL):**\n" +
                      "- 비밀번호 필수 (8~16자, 영문, 숫자, 특수문자 포함)\n" +
                      "- 이메일 인증 완료 필수 (`/api/email/verify-code`)\n" +
                      "- 전화번호 인증 완료 필수 (`/api/sms/verify-code`)\n\n" +
                      "**카카오 회원가입 (provider=KAKAO):**\n" +
                      "- socialId 필수 (카카오 사용자 ID)\n" +
                      "- 비밀번호 불필요\n" +
                      "- 이메일/전화번호는 카카오 인증을 통해 자동 인증됨\n\n" +
                      "**입력 형식:**\n" +
                      "- 이메일: 유효한 이메일 형식\n" +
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
     * 로그인
     */
    @PostMapping("/login")
    @Operation(
        summary = "로그인",
        description = "이메일과 비밀번호로 로그인합니다.\n\n" +
                      "**로그인 방식:**\n" +
                      "- LOCAL 계정: 이메일 + 비밀번호\n" +
                      "- KAKAO 계정: 카카오 로그인 사용 (별도 API)\n\n" +
                      "**응답:**\n" +
                      "- 액세스 토큰 (유효기간: 15분): API 호출 시 사용\n" +
                      "- 리프레시 토큰 (유효기간: 7일): 액세스 토큰 갱신용\n" +
                      "- 사용자 역할 (USER/ADMIN)\n\n" +
                      "**사용 방법:**\n" +
                      "```\n" +
                      "Authorization: Bearer {accessToken}\n" +
                      "```"
    )
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @RequestBody LoginRequest request) {
        
        log.info("로그인 요청: email={}", request.getEmail());
        
        try {
            LoginResponse response = authService.login(request);
            return ResponseEntity.ok(ApiResponse.success("로그인에 성공했습니다.", response));
            
        } catch (IllegalArgumentException e) {
            log.error("로그인 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("로그인 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("로그인 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 토큰 갱신
     */
    @PostMapping("/refresh")
    @Operation(
        summary = "액세스 토큰 갱신",
        description = "리프레시 토큰을 사용하여 새로운 액세스 토큰을 발급받습니다.\n\n" +
                      "**사용 시점:**\n" +
                      "- 액세스 토큰이 만료되었을 때 (15분 후)\n" +
                      "- API 응답이 401 Unauthorized일 때\n\n" +
                      "**주의사항:**\n" +
                      "- 리프레시 토큰도 만료되면 다시 로그인해야 합니다 (7일 후)\n" +
                      "- 리프레시 토큰은 재발급되지 않습니다"
    )
    public ResponseEntity<ApiResponse<RefreshTokenResponse>> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        
        log.info("토큰 갱신 요청");
        
        try {
            RefreshTokenResponse response = authService.refreshAccessToken(request);
            return ResponseEntity.ok(ApiResponse.success("액세스 토큰이 갱신되었습니다.", response));
            
        } catch (IllegalArgumentException e) {
            log.error("토큰 갱신 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("토큰 갱신 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("토큰 갱신 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 로그아웃
     */
    @PostMapping("/logout")
    @Operation(
        summary = "로그아웃",
        description = "로그아웃하여 리프레시 토큰을 삭제합니다.\n\n" +
                      "**처리 내용:**\n" +
                      "- DB에 저장된 리프레시 토큰 삭제\n" +
                      "- 액세스 토큰은 클라이언트에서 삭제 필요\n\n" +
                      "**헤더 형식:**\n" +
                      "```\n" +
                      "Authorization: Bearer {accessToken}\n" +
                      "```"
    )
    public ResponseEntity<ApiResponse<Void>> logout(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader) {
        
        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);
            
            // 로그아웃 처리
            authService.logout(userId);
            
            return ResponseEntity.ok(ApiResponse.success("로그아웃되었습니다.", null));
            
        } catch (IllegalArgumentException e) {
            log.error("로그아웃 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("로그아웃 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("로그아웃 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 내 정보 조회
     */
    @GetMapping("/me")
    @Operation(
        summary = "내 정보 조회",
        description = "액세스 토큰으로 현재 로그인한 사용자의 정보를 조회합니다.\n\n" +
                      "**사용 시점:**\n" +
                      "- 페이지 새로고침 시\n" +
                      "- 토큰 갱신 후\n" +
                      "- 프로필 페이지 접속 시\n\n" +
                      "**응답 정보:**\n" +
                      "- 사용자 ID, 이메일, 이름, 전화번호\n" +
                      "- 가입 방법 (LOCAL/KAKAO)\n" +
                      "- 역할 정보 (USER/ADMIN/PARTNER)\n" +
                      "  - USER: 일반 사용자\n" +
                      "  - ADMIN: 관리자\n" +
                      "  - PARTNER: 파트너 (파트너로 등록된 사용자)\n" +
                      "- 계정 활성화 여부\n" +
                      "- 가입일\n" +
                      "- 파트너 지원 상태 (partnerStatus)\n" +
                      "  - null: 파트너 지원을 한 적이 없음\n" +
                      "  - PENDING: 파트너 지원 대기 중\n" +
                      "  - APPROVED: 파트너 승인됨\n" +
                      "  - REJECTED: 파트너 지원 반려됨\n" +
                      "- 파트너 정보 (파트너인 경우에만 포함)\n\n" +
                      "**파트너 정보 포함 조건:**\n" +
                      "- 사용자가 파트너로 등록된 경우\n" +
                      "- 파트너 정보에는 업체명, 주소, 로고, 상태 등이 포함됩니다\n" +
                      "- 파트너가 아닌 경우 partner 필드는 null이고 role은 USER입니다\n" +
                      "- 파트너인 경우 role 필드는 PARTNER로 표시되고 partner 필드에 파트너 정보가 포함됩니다\n\n" +
                      "**헤더 형식:**\n" +
                      "```\n" +
                      "Authorization: Bearer {accessToken}\n" +
                      "```"
    )
    public ResponseEntity<ApiResponse<UserInfoResponse>> getUserInfo(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader) {
        
        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);
            
            // 사용자 정보 조회
            UserInfoResponse response = authService.getUserInfo(userId);
            
            return ResponseEntity.ok(ApiResponse.success("사용자 정보를 조회했습니다.", response));
            
        } catch (IllegalArgumentException e) {
            log.error("사용자 정보 조회 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("사용자 정보 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("사용자 정보 조회 중 오류가 발생했습니다."));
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

    /**
     * 비밀번호 재설정 이메일 발송
     */
    @PostMapping("/password-reset/request")
    @Operation(
        summary = "비밀번호 재설정 요청",
        description = "이메일을 입력하면 비밀번호 재설정 링크를 이메일로 전송합니다.\n\n" +
                      "**처리 내용:**\n" +
                      "- 이메일 존재 여부 확인\n" +
                      "- 30분 동안 유효한 재설정 링크 발급 (토큰 포함)\n" +
                      "- 링크 예시: https://www.solarmatch.co.kr/reset-password?token=...\n\n" +
                      "**응답:**\n" +
                      "- 성공 시: \"비밀번호 재설정 링크를 이메일로 전송했습니다.\"\n" +
                      "- 이메일이 존재하지 않거나 소셜 계정일 경우 오류 메시지 반환"
    )
    public ResponseEntity<ApiResponse<Void>> requestPasswordReset(
            @RequestBody PasswordResetRequest request) {

        log.info("비밀번호 재설정 요청: email={}", request.getEmail());

        try {
            authService.requestPasswordReset(request);
            return ResponseEntity.ok(ApiResponse.success("이메일로 재설정 링크를 전송했습니다."));
        } catch (IllegalArgumentException e) {
            log.error("비밀번호 재설정 요청 실패 (검증 오류): {}", e.getMessage());
            String message = "존재하지 않는 이메일입니다.".equals(e.getMessage())
                    ? "이메일이 존재하지 않습니다."
                    : e.getMessage();
            return ResponseEntity.badRequest().body(ApiResponse.error(message));
        } catch (Exception e) {
            log.error("비밀번호 재설정 요청 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("비밀번호 재설정 요청 중 오류가 발생했습니다."));
        }
    }

    /**
     * 비밀번호 재설정 완료
     */
    @PostMapping("/password-reset/confirm")
    @Operation(
        summary = "비밀번호 재설정",
        description = "이메일로 전달받은 토큰과 새 비밀번호로 계정 비밀번호를 재설정합니다.\n\n" +
                      "**검증:**\n" +
                      "- 토큰 유효 여부 및 만료 확인 (30분)\n" +
                      "- 새 비밀번호 정책 검증 (8~16자, 영문/숫자/특수문자 포함)\n\n" +
                      "**응답:**\n" +
                      "- 성공 시: \"비밀번호가 변경되었습니다.\"\n" +
                      "- 실패 시: 사유에 맞는 오류 메시지 반환"
    )
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @RequestBody PasswordResetConfirmRequest request) {

        log.info("비밀번호 재설정 확인 요청");

        try {
            authService.resetPassword(request);
            return ResponseEntity.ok(ApiResponse.success("비밀번호가 변경되었습니다."));
        } catch (IllegalArgumentException e) {
            log.error("비밀번호 재설정 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("비밀번호 재설정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("비밀번호 재설정 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 비밀번호 변경 (현재 비밀번호 확인 후 변경)
     */
    @PostMapping("/password/change")
    @Operation(
        summary = "비밀번호 변경",
        description = "현재 비밀번호를 확인한 후 새 비밀번호로 변경합니다.\n\n" +
                      "**검증 사항:**\n" +
                      "- 현재 비밀번호 확인\n" +
                      "- 새 비밀번호 정책 검증 (8~16자, 영문/숫자/특수문자 포함)\n" +
                      "- 새 비밀번호가 현재 비밀번호와 다른지 확인\n\n" +
                      "**주의사항:**\n" +
                      "- 로그인이 필요합니다\n" +
                      "- 카카오 로그인 사용자는 비밀번호를 변경할 수 없습니다\n\n" +
                      "**응답:**\n" +
                      "- 성공 시: \"비밀번호가 변경되었습니다.\""
    )
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody PasswordChangeRequest request) {
        
        log.info("비밀번호 변경 요청");
        
        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);
            
            // 비밀번호 변경
            authService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());
            
            return ResponseEntity.ok(ApiResponse.success("비밀번호가 변경되었습니다."));
            
        } catch (IllegalArgumentException e) {
            log.error("비밀번호 변경 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("비밀번호 변경 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("비밀번호 변경 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 회원 탈퇴
     */
    @DeleteMapping("/withdraw")
    @Operation(
        summary = "회원 탈퇴",
        description = "현재 로그인한 사용자의 계정을 탈퇴합니다 (소프트 삭제).\n\n" +
                      "**처리 내용:**\n" +
                      "- deleted_at에 탈퇴 날짜 기록\n" +
                      "- is_active = false로 변경\n" +
                      "- 리프레시 토큰 삭제\n" +
                      "- 비밀번호 재설정 토큰 삭제\n" +
                      "- 실제 DB에서는 삭제되지 않음\n\n" +
                      "**주의사항:**\n" +
                      "- 관리자 계정은 탈퇴할 수 없습니다\n" +
                      "- 탈퇴 후 복구는 불가능합니다\n" +
                      "- 탈퇴한 계정으로는 로그인할 수 없습니다\n\n" +
                      "**헤더 형식:**\n" +
                      "```\n" +
                      "Authorization: Bearer {accessToken}\n" +
                      "```"
    )
    public ResponseEntity<ApiResponse<Void>> withdraw(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader) {
        
        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);
            
            // 탈퇴 처리
            authService.deleteAccount(userId);
            
            return ResponseEntity.ok(ApiResponse.success("회원 탈퇴가 완료되었습니다.", null));
            
        } catch (IllegalArgumentException e) {
            log.error("회원 탈퇴 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("회원 탈퇴 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원 탈퇴 처리 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 카카오 로그인/회원가입
     * - 기존 사용자: 로그인 처리 (LoginResponse 반환)
     * - 신규 사용자: 회원가입 정보 반환 (KakaoSignupInfoResponse 반환)
     */
    @PostMapping("/kakao/auth")
    @Operation(
        summary = "카카오 로그인/회원가입",
        description = "카카오 OAuth 인증 코드로 로그인 또는 회원가입 정보를 받습니다.\n\n" +
                      "**프로세스:**\n" +
                      "1. 프론트엔드에서 카카오 로그인 버튼 클릭\n" +
                      "2. 카카오 인증 페이지로 리다이렉트\n" +
                      "3. 사용자 동의 후 인증 코드 발급\n" +
                      "4. 인증 코드를 이 API로 전송\n\n" +
                      "**응답:**\n" +
                      "- 기존 사용자: LoginResponse (accessToken, refreshToken 포함)\n" +
                      "- 신규 사용자: KakaoSignupInfoResponse (email, phone, name, emailVerified, phoneVerified)\n\n" +
                      "**카카오 로그인 URL:**\n" +
                      "개발: `https://kauth.kakao.com/oauth/authorize?client_id={REST_API_KEY}&redirect_uri=http://localhost:3000/auth/kakao/callback&response_type=code`\n" +
                      "프로덕션: `https://kauth.kakao.com/oauth/authorize?client_id={REST_API_KEY}&redirect_uri=https://www.solarmatch.co.kr/auth/kakao/callback&response_type=code`"
    )
    public ResponseEntity<ApiResponse<?>> kakaoAuth(
            @RequestBody KakaoLoginRequest request) {
        
        log.info("카카오 로그인/회원가입 요청");
        
        try {
            Object response = authService.kakaoAuth(request.getCode());
            
            // LoginResponse인 경우 (기존 사용자)
            if (response instanceof LoginResponse) {
                return ResponseEntity.ok(ApiResponse.success("카카오 로그인에 성공했습니다.", response));
            }
            
            // KakaoSignupInfoResponse인 경우 (신규 사용자)
            if (response instanceof KakaoSignupInfoResponse) {
                return ResponseEntity.ok(ApiResponse.success("카카오 회원가입 정보를 받았습니다.", response));
            }
            
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("예상치 못한 응답입니다."));
            
        } catch (IllegalArgumentException e) {
            log.error("카카오 로그인/회원가입 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("카카오 로그인/회원가입 실패: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("카카오 로그인/회원가입에 실패했습니다: " + e.getMessage()));
        }
    }
}


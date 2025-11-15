package com.solarmatch.solarmatch.domain.auth.controller;

import com.solarmatch.solarmatch.domain.auth.dto.LoginRequest;
import com.solarmatch.solarmatch.domain.auth.dto.LoginResponse;
import com.solarmatch.solarmatch.domain.auth.dto.RefreshTokenRequest;
import com.solarmatch.solarmatch.domain.auth.dto.RefreshTokenResponse;
import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.service.AuthService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "01. 관리자 - 인증", description = "관리자 로그인 및 토큰 관리 API")
public class AdminAuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    @Operation(
            summary = "관리자 로그인",
            description = "관리자 계정으로 로그인하여 토큰을 발급받습니다.\n\n" +
                          "**기본 관리자 계정:**\n" +
                          "- 관리자 ID: `admin@solarmatch.co.kr`\n" +
                          "- 비밀번호: `solarmatch12!`\n"
    )
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.loginAdmin(request);
            return ResponseEntity.ok(ApiResponse.success("관리자 로그인에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("관리자 로그인 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("관리자 로그인 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("관리자 로그인 처리 중 오류가 발생했습니다."));
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "관리자 액세스 토큰 갱신", description = "관리자 리프레시 토큰으로 액세스 토큰을 재발급합니다.")
    public ResponseEntity<ApiResponse<RefreshTokenResponse>> refresh(@RequestBody RefreshTokenRequest request) {
        try {
            RefreshTokenResponse response = authService.refreshAdminAccessToken(request);
            return ResponseEntity.ok(ApiResponse.success("관리자 액세스 토큰이 갱신되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("관리자 토큰 갱신 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("관리자 토큰 갱신 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("관리자 토큰 갱신 처리 중 오류가 발생했습니다."));
        }
    }

    @PostMapping("/logout")
    @Operation(
            summary = "관리자 로그아웃",
            description = "관리자 리프레시 토큰을 폐기합니다.\n\n" +
                          "**처리 내용:**\n" +
                          "- DB에 저장된 관리자 리프레시 토큰 삭제\n" +
                          "- 액세스 토큰은 클라이언트에서 제거 필요\n\n" +
                          "**헤더 형식:**\n" +
                          "```\n" +
                          "Authorization: Bearer {accessToken}\n" +
                          "```"
    )
    public ResponseEntity<ApiResponse<Void>> logout(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.replace("Bearer ", "");

            String role = jwtUtil.getRoleFromToken(token);
            if (!User.Role.ADMIN.name().equals(role)) {
                throw new IllegalArgumentException("관리자 토큰이 아닙니다.");
            }

            Integer userId = jwtUtil.getUserIdFromToken(token);
            authService.logout(userId);
            return ResponseEntity.ok(ApiResponse.success("관리자 로그아웃이 완료되었습니다.", null));
        } catch (IllegalArgumentException e) {
            log.error("관리자 로그아웃 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("관리자 로그아웃 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("관리자 로그아웃 처리 중 오류가 발생했습니다."));
        }
    }
}



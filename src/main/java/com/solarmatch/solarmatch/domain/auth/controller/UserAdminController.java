package com.solarmatch.solarmatch.domain.auth.controller;

import com.solarmatch.solarmatch.domain.auth.dto.UserAdminDetailResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminListResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminUpdateRequest;
import com.solarmatch.solarmatch.domain.auth.service.UserAdminService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "02. 관리자 - 회원 관리", description = "회원 관리 API (관리자용)")
public class UserAdminController {

    private final UserAdminService userAdminService;

    /**
     * 회원 목록 조회 (관리자용)
     */
    @GetMapping
    @Operation(
        summary = "회원 목록 조회",
        description = "회원 목록을 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 최신순 정렬\n" +
                      "- 페이지네이션 지원\n" +
                      "- 타입별 필터링 가능\n" +
                      "- 탈퇴 회원만 보기 옵션 지원\n\n" +
                      "**파라미터:**\n" +
                      "- page: 페이지 번호 (기본값: 1)\n" +
                      "- pageSize: 페이지 크기 (기본값: 10)\n" +
                      "- type: 필터 타입 (USER: 일반 회원, PARTNER: 파트너) - 필수\n" +
                      "- showDeletedOnly: 탈퇴 회원만 보기 (기본값: false)"
    )
    public ResponseEntity<ApiResponse<PageResponse<UserAdminListResponse>>> getUserList(
            @Parameter(description = "페이지 번호 (1부터 시작)", schema = @Schema(type = "integer"))
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "페이지당 게시글 수", schema = @Schema(type = "integer"))
            @RequestParam(defaultValue = "10") Integer pageSize,
            @Parameter(description = "필터 타입", schema = @Schema(type = "string", allowableValues = {"USER", "PARTNER"}))
            @RequestParam String type,
            @Parameter(description = "탈퇴 회원만 보기", schema = @Schema(type = "boolean"))
            @RequestParam(required = false) Boolean showDeletedOnly) {
        
        log.info("관리자: 회원 목록 조회 요청 - page: {}, pageSize: {}, type: {}, showDeletedOnly: {}", 
                page, pageSize, type, showDeletedOnly);

        try {
            // 기본값 설정 (null인 경우)
            if (page == null) {
                page = 1;
            }
            if (pageSize == null) {
                pageSize = 10;
            }
            
            // 타입 필수 검사
            if (type == null || type.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("타입은 필수입니다. (USER 또는 PARTNER)"));
            }
            
            // 타입 유효성 검사
            if (!"USER".equalsIgnoreCase(type) && !"PARTNER".equalsIgnoreCase(type)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("타입은 USER 또는 PARTNER만 가능합니다."));
            }
            
            // 페이지 번호 유효성 검사
            if (page < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }
            
            // 페이지 크기 유효성 검사
            if (pageSize < 1 || pageSize > 100) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 크기는 1 이상 100 이하여야 합니다."));
            }

            PageResponse<UserAdminListResponse> result = userAdminService.getUserList(page, pageSize, type, showDeletedOnly);
            return ResponseEntity.ok(
                ApiResponse.success("회원 목록을 조회했습니다.", result)
            );

        } catch (Exception e) {
            log.error("회원 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 회원 상세 조회 (관리자용)
     */
    @GetMapping("/{id}")
    @Operation(
        summary = "회원 상세 조회",
        description = "특정 회원의 상세 정보를 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 일반 회원: 회원 정보만 반환\n" +
                      "- 파트너: 회원 정보 + 업체 정보 반환"
    )
    public ResponseEntity<ApiResponse<UserAdminDetailResponse>> getUserDetail(
            @Parameter(description = "회원 ID", example = "1")
            @PathVariable Integer id) {
        
        log.info("관리자: 회원 상세 조회 요청: id={}", id);

        try {
            UserAdminDetailResponse response = userAdminService.getUserDetail(id);
            return ResponseEntity.ok(
                ApiResponse.success("회원 상세 정보를 조회했습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("회원 상세 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("회원 상세 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원 상세 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 회원 정보 수정 (관리자용)
     */
    @PutMapping("/{id}")
    @Operation(
        summary = "회원 정보 수정",
        description = "회원 정보를 수정합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 파트너인 경우에만 수정 가능\n" +
                      "- 파트너 상태 (PENDING, APPROVED, REJECTED) 수정 가능\n" +
                      "- 업체명 수정 가능\n" +
                      "- 업체 소개글 수정 가능"
    )
    public ResponseEntity<ApiResponse<UserAdminDetailResponse>> updateUser(
            @Parameter(description = "회원 ID", example = "1")
            @PathVariable Integer id,
            @Valid @RequestBody UserAdminUpdateRequest request) {
        
        log.info("관리자: 회원 정보 수정 요청 - id={}, request={}", id, request);

        try {
            UserAdminDetailResponse response = userAdminService.updateUser(id, request);
            return ResponseEntity.ok(
                ApiResponse.success("회원 정보를 수정했습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("회원 정보 수정 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("회원 정보 수정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원 정보 수정 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 회원 탈퇴 처리 (관리자용)
     */
    @DeleteMapping("/{id}")
    @Operation(
        summary = "회원 탈퇴 처리",
        description = "회원을 탈퇴 처리합니다 (소프트 삭제).\n\n" +
                      "**관리자 전용**\n" +
                      "- deleted_at에 탈퇴 날짜 기록\n" +
                      "- is_active = false로 변경\n" +
                      "- 파트너 정보가 있으면 함께 삭제 처리\n" +
                      "- 실제 DB에서는 삭제되지 않음\n\n" +
                      "**주의사항:**\n" +
                      "- 관리자 계정은 탈퇴시킬 수 없습니다\n" +
                      "- 탈퇴 후 복구는 불가능합니다"
    )
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @Parameter(description = "회원 ID", example = "1")
            @PathVariable Integer id) {
        
        log.info("관리자: 회원 탈퇴 처리 요청 - id={}", id);
        
        try {
            userAdminService.deleteUser(id);
            return ResponseEntity.ok(
                ApiResponse.success("회원 탈퇴 처리가 완료되었습니다.", null)
            );
            
        } catch (IllegalArgumentException e) {
            log.error("회원 탈퇴 처리 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("회원 탈퇴 처리 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("회원 탈퇴 처리 중 오류가 발생했습니다."));
        }
    }
}


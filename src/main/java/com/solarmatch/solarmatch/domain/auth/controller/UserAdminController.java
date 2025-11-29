package com.solarmatch.solarmatch.domain.auth.controller;

import com.solarmatch.solarmatch.domain.auth.dto.TodayRegistrationStatsResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminDetailResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminListResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminUpdateRequest;
import com.solarmatch.solarmatch.domain.auth.service.UserAdminService;
import com.solarmatch.solarmatch.domain.quote.dto.BidStatisticsResponse;
import com.solarmatch.solarmatch.domain.quote.service.BidService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import com.solarmatch.solarmatch.global.util.ExcelUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "02. 관리자 - 회원 관리", description = "회원 관리 API (관리자용)")
public class UserAdminController {

    private final UserAdminService userAdminService;
    private final ExcelUtil excelUtil;
    private final BidService bidService;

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
                      "- 파트너: 회원 정보 + 업체 정보 + 시공사례(페이지네이션) 반환\n\n" +
                      "**시공사례 페이지네이션:**\n" +
                      "- `casePage`: 시공사례 페이지 번호 (1부터 시작, 기본값: 1)\n" +
                      "- `caseSize`: 시공사례 페이지 크기 (기본값: 5)"
    )
    public ResponseEntity<ApiResponse<UserAdminDetailResponse>> getUserDetail(
            @Parameter(description = "회원 ID", example = "1")
            @PathVariable Integer id,
            @Parameter(description = "시공사례 페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer casePage,
            @Parameter(description = "시공사례 페이지 크기", example = "5")
            @RequestParam(required = false, defaultValue = "5") Integer caseSize) {
        
        log.info("관리자: 회원 상세 조회 요청: id={}, casePage={}, caseSize={}", id, casePage, caseSize);

        try {
            // 페이지 번호 유효성 검사
            if (casePage < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }

            UserAdminDetailResponse response = userAdminService.getUserDetail(id, casePage, caseSize);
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
                      "- 파트너 신청 내역이 있는 회원만 수정 가능 (PENDING, APPROVED, REJECTED 상태 모두 가능)\n" +
                      "  - PENDING: 대기 중인 파트너 신청\n" +
                      "  - APPROVED: 승인된 파트너\n" +
                      "  - REJECTED: 반려된 파트너 신청\n" +
                      "- 파트너 상태 (PENDING, APPROVED, REJECTED) 수정 가능\n" +
                      "- 업체명 수정 가능\n" +
                      "- 업체 소개글 수정 가능\n" +
                      "- 로고 이미지 변경 가능 (선택적)\n\n" +
                      "**로고 이미지 동작 방식:**\n\n" +
                      "**1. DB 저장 방식:**\n" +
                      "- 기본 이미지 사용 시: `logoImageId`는 `null`로 저장\n" +
                      "- 실제 이미지 사용 시: `logoImageId`에 이미지 ID 저장\n\n" +
                      "**2. 응답 처리 (getLogoUrl()):**\n" +
                      "- 조회 시 `logoImageId`가 `null`이면 → 기본 이미지 URL 반환\n" +
                      "- 조회 시 `logoImageId`가 있으면 → 해당 이미지 URL 반환\n\n" +
                      "**3. 요청 처리 (관리자 회원 정보 수정):**\n" +
                      "- `logoImageId` 필드 없음 또는 `null`: 업데이트 로직 실행 안 함 → 기존 값 유지\n" +
                      "- `logoImageId: -1`: DB에 `logoImageId`를 `null`로 설정 → 기본 이미지로 되돌림\n" +
                      "- `logoImageId: 123` (유효한 값): DB에 해당 이미지 ID 저장 → 해당 이미지로 변경\n\n" +
                      "**4. 중요: 요청과 응답은 다름**\n" +
                      "- **요청 시 `logoImageId`가 `null`**: 로고 이미지 변경 안 함 (기존 값 유지)\n" +
                      "- **응답 시 `logoImageId`가 `null`**: 기본 이미지 URL 반환\n\n" +
                      "**로고 이미지 변경 예시:**\n" +
                      "- 이미지 변경: `logoImageId: 123` (유효한 이미지 ID)\n" +
                      "- 기본 이미지로 되돌림: `logoImageId: -1`\n" +
                      "- 변경 없음: `logoImageId` 필드 미포함 또는 `null`\n\n" +
                      "**주의사항:**\n" +
                      "- 일반 회원(파트너 신청 내역이 없는 회원)은 수정할 수 없습니다.\n" +
                      "- 탈퇴한 회원은 수정할 수 없습니다."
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

    /**
     * 회원 목록 엑셀 다운로드 (관리자용)
     */
    @GetMapping("/excel")
    @Operation(
        summary = "회원 목록 엑셀 다운로드",
        description = "회원 목록을 엑셀 파일로 다운로드합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 페이징 없이 전체 데이터 조회\n" +
                      "- 타입별 필터링 가능\n" +
                      "- 탈퇴 회원만 보기 옵션 지원\n\n" +
                      "**파라미터:**\n" +
                      "- type: 필터 타입 (USER: 일반 회원, PARTNER: 파트너) - 필수\n" +
                      "- showDeletedOnly: 탈퇴 회원만 보기 (기본값: false)\n\n" +
                      "**엑셀 컬럼 구성:**\n" +
                      "- **일반 회원 (USER):** 구분, UID, 가입 방식, 이름, 이메일, 전화번호, 파트너 지원 상태, 계정 활성화 여부, 가입일, 탈퇴일\n" +
                      "- **파트너 (PARTNER):** 구분, UID, 가입 방식, 업체명, 대표자 성명, 업체 이메일, 업체 전화번호, 기본 주소, 상세 주소, 활동경력 (년), 활동 가능 지역, 파트너 상태, 계정 활성화 여부, 가입일, 신청일, **승인일**, 탈퇴일\n\n" +
                      "**참고:**\n" +
                      "- 파트너의 경우 승인일(approvedAt)은 관리자가 파트너를 승인한 날짜입니다.\n" +
                      "- 승인되지 않은 파트너(PENDING, REJECTED)는 승인일이 비어있을 수 있습니다.\n\n" +
                      "**응답:**\n" +
                      "- Excel 파일 (.xlsx) 다운로드"
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "엑셀 파일 다운로드 성공",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        ),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 파라미터"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", description = "서버 오류")
    })
    public ResponseEntity<byte[]> downloadUserListExcel(
            @Parameter(description = "필터 타입", schema = @Schema(type = "string", allowableValues = {"USER", "PARTNER"}))
            @RequestParam String type,
            @Parameter(description = "탈퇴 회원만 보기", schema = @Schema(type = "boolean"))
            @RequestParam(required = false) Boolean showDeletedOnly) {
        
        log.info("관리자: 회원 목록 엑셀 다운로드 요청 - type: {}, showDeletedOnly: {}", type, showDeletedOnly);
        
        try {
            // 타입 필수 검사
            if (type == null || type.trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            
            // 타입 유효성 검사
            if (!"USER".equalsIgnoreCase(type) && !"PARTNER".equalsIgnoreCase(type)) {
                return ResponseEntity.badRequest().build();
            }
            
            // 전체 회원 목록 조회 (페이징 없음)
            List<UserAdminListResponse> userList = userAdminService.getAllUserListForExcel(type, showDeletedOnly);
            
            // 엑셀 파일 생성
            byte[] excelBytes = excelUtil.generateUserListExcel(userList, type);
            
            // 파일명 생성
            String fileName = String.format("회원목록_%s_%s.xlsx", 
                    type, 
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
            
            // HTTP 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            
            // Content-Disposition 헤더 설정 (RFC 5987 형식으로 UTF-8 인코딩)
            ContentDisposition contentDisposition = ContentDisposition.builder("attachment")
                    .filename(fileName, StandardCharsets.UTF_8)
                    .build();
            headers.setContentDisposition(contentDisposition);
            
            headers.setContentLength(excelBytes.length);
            
            log.info("관리자: 회원 목록 엑셀 다운로드 완료 - type: {}, 건수: {}", type, userList.size());
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);
            
        } catch (IOException e) {
            log.error("엑셀 파일 생성 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
            
        } catch (Exception e) {
            log.error("회원 목록 엑셀 다운로드 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 오늘 가입 고객 통계 조회 (관리자용)
     */
    @GetMapping("/stats/today-registrations")
    @Operation(
        summary = "오늘 가입 고객 통계 조회",
        description = "오늘 가입한 고객 통계를 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 전체: 오늘 가입한 모든 회원 수 (ADMIN 제외, 탈퇴한 회원 제외)\n" +
                      "- 파트너: 오늘 승인된 파트너 수 (관리자가 오늘 승인한 파트너)\n\n" +
                      "**참고:**\n" +
                      "- 일반 회원은 가입일(User.createdAt) 기준\n" +
                      "- 파트너는 승인일(Partner.approvedAt) 기준"
    )
    public ResponseEntity<ApiResponse<TodayRegistrationStatsResponse>> getTodayRegistrationStats() {
        
        log.info("관리자: 오늘 가입 고객 통계 조회 요청");

        try {
            TodayRegistrationStatsResponse response = userAdminService.getTodayRegistrationStats();
            return ResponseEntity.ok(
                ApiResponse.success("오늘 가입 고객 통계를 조회했습니다.", response)
            );

        } catch (Exception e) {
            log.error("오늘 가입 고객 통계 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("통계 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 입찰 건수 통계 조회 (관리자용)
     */
    @GetMapping("/stats/bids")
    @Operation(
        summary = "입찰 건수 통계 조회",
        description = "입찰 건수 통계를 조회합니다.\n\n" +
                      "**관리자 전용**\n" +
                      "- 일간/주간/월간 통계 제공\n" +
                      "- 기간별 입찰 건수 집계\n" +
                      "- 차트 데이터 형식으로 반환\n\n" +
                      "**파라미터:**\n" +
                      "- type: 통계 타입 (DAILY: 일간, WEEKLY: 주간, MONTHLY: 월간) - 필수\n" +
                      "- startDate: 시작 날짜 (YYYY-MM-DD 형식) - 필수\n" +
                      "- endDate: 종료 날짜 (YYYY-MM-DD 형식) - 필수\n\n" +
                      "**응답 형식:**\n" +
                      "- type: 통계 타입 (DAILY, WEEKLY, MONTHLY)\n" +
                      "- typeLabel: 통계 타입 라벨 (일간, 주간, 월간)\n" +
                      "- startDate: 시작 날짜\n" +
                      "- endDate: 종료 날짜\n" +
                      "- data: 통계 데이터 목록 (label, date, count)\n" +
                      "- totalCount: 전체 입찰 건수"
    )
    public ResponseEntity<ApiResponse<BidStatisticsResponse>> getBidStatistics(
            @Parameter(description = "통계 타입", schema = @Schema(type = "string", allowableValues = {"DAILY", "WEEKLY", "MONTHLY"}))
            @RequestParam String type,
            @Parameter(description = "시작 날짜 (YYYY-MM-DD)", example = "2025-10-06")
            @RequestParam String startDate,
            @Parameter(description = "종료 날짜 (YYYY-MM-DD)", example = "2025-10-13")
            @RequestParam String endDate) {
        
        log.info("관리자: 입찰 건수 통계 조회 요청 - type: {}, startDate: {}, endDate: {}", type, startDate, endDate);

        try {
            // 타입 유효성 검사
            if (type == null || type.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("통계 타입은 필수입니다. (DAILY, WEEKLY, MONTHLY)"));
            }

            if (!"DAILY".equalsIgnoreCase(type) && !"WEEKLY".equalsIgnoreCase(type) && !"MONTHLY".equalsIgnoreCase(type)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("통계 타입은 DAILY, WEEKLY, MONTHLY만 가능합니다."));
            }

            // 날짜 파싱
            LocalDate start;
            LocalDate end;
            try {
                start = LocalDate.parse(startDate);
                end = LocalDate.parse(endDate);
            } catch (Exception e) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("날짜 형식이 올바르지 않습니다. (YYYY-MM-DD 형식)"));
            }

            // 날짜 유효성 검사
            if (start.isAfter(end)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("시작 날짜는 종료 날짜보다 이전이어야 합니다."));
            }

            BidStatisticsResponse response = bidService.getBidStatistics(type, start, end);
            return ResponseEntity.ok(
                ApiResponse.success("입찰 건수 통계를 조회했습니다.", response)
            );

        } catch (IllegalArgumentException e) {
            log.error("입찰 건수 통계 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));

        } catch (Exception e) {
            log.error("입찰 건수 통계 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("입찰 건수 통계 조회 중 오류가 발생했습니다."));
        }
    }
}


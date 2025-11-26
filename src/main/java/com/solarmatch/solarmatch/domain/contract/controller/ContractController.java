package com.solarmatch.solarmatch.domain.contract.controller;

import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.contract.dto.ContractPublicDetailResponse;
import com.solarmatch.solarmatch.domain.contract.service.ContractService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contract")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "14. 공개 - 시공사례", description = "시공사례 공개 조회 API (인증 불필요)")
public class ContractController {

    private final ContractService contractService;

    /**
     * 시공사례 목록 조회 (공개 API - 인증 불필요)
     */
    @GetMapping("/cases")
    @Operation(
        summary = "시공사례 목록 조회",
        description = "모든 파트너의 시공사례를 조회합니다. 인증 없이 접근 가능합니다.\n\n" +
                      "**특징:**\n" +
                      "- 인증 불필요 (로그인 없이 조회 가능)\n" +
                      "- 모든 파트너의 시공사례 조회\n" +
                      "- 계약일 내림차순 정렬 (최신순)\n" +
                      "- 페이지네이션 지원 (기본 6개씩)\n\n" +
                      "**파라미터:**\n" +
                      "- page: 페이지 번호 (기본값: 1)\n" +
                      "- pageSize: 페이지 크기 (기본값: 6)"
    )
    public ResponseEntity<ApiResponse<PageResponse<ContractCaseResponse>>> getContractCases(
            @Parameter(description = "페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @Parameter(description = "페이지 크기", example = "6")
            @RequestParam(required = false, defaultValue = "6") Integer pageSize) {
        try {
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

            // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
            Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "contractDate"));
            Page<ContractCaseResponse> contractCasePage = contractService.getPublicContractCases(pageable);

            PageResponse<ContractCaseResponse> pageResponse = PageResponse.<ContractCaseResponse>builder()
                    .data(contractCasePage.getContent())
                    .total(contractCasePage.getTotalElements())
                    .page(page)
                    .pageSize(pageSize)
                    .totalPages(contractCasePage.getTotalPages())
                    .hasPrevious(contractCasePage.hasPrevious())
                    .hasNext(contractCasePage.hasNext())
                    .build();

            return ResponseEntity.ok(
                    ApiResponse.success("시공사례 목록을 조회했습니다.", pageResponse)
            );

        } catch (Exception e) {
            log.error("시공사례 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("시공사례 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 시공사례 상세 조회 (공개 API - 인증 불필요)
     */
    @GetMapping("/cases/{contractId}")
    @Operation(
        summary = "시공사례 상세 조회",
        description = "특정 시공사례의 상세 정보를 조회합니다. 인증 없이 접근 가능합니다.\n\n" +
                      "**특징:**\n" +
                      "- 인증 불필요 (로그인 없이 조회 가능)\n" +
                      "- 계약 정보, 견적 정보, 입찰 정보, 시공 자재, 설치 후기, 시공 사진 포함\n" +
                      "- 고객 정보는 개인정보 보호를 위해 제한된 정보만 포함\n\n" +
                      "**응답 내용:**\n" +
                      "- 계약 정보: 계약 ID, 계약일\n" +
                      "- 견적 정보: 견적명, 구조 타입, 주소, 용량 등\n" +
                      "- 입찰 정보: 업체명, 시공 자재, A/S 정보, 메모\n" +
                      "- 설치 후기: 고객 후기\n" +
                      "- 시공 사진: 설치 사진 목록 (첫 번째 사진이 대표 사진)\n\n" +
                      "**주의:** 가격 정보(계약 금액, 입찰가)는 공개 API에서 제외됩니다."
    )
    public ResponseEntity<ApiResponse<ContractPublicDetailResponse>> getContractCaseDetail(
            @Parameter(description = "계약 ID", example = "1")
            @PathVariable Integer contractId) {
        try {
            ContractPublicDetailResponse contractDetail = contractService.getPublicContractDetail(contractId);
            return ResponseEntity.ok(
                    ApiResponse.success("시공사례 상세 정보를 조회했습니다.", contractDetail)
            );
        } catch (IllegalArgumentException e) {
            log.error("시공사례 상세 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("시공사례 상세 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("시공사례 상세 조회 중 오류가 발생했습니다."));
        }
    }
}


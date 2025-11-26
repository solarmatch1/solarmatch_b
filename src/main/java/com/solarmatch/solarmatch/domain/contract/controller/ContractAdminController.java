package com.solarmatch.solarmatch.domain.contract.controller;

import com.solarmatch.solarmatch.domain.contract.dto.*;
import com.solarmatch.solarmatch.domain.contract.service.ContractService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/contract")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "05. 관리자 - 계약 관리", description = "관리자 계약 관리 API")
public class ContractAdminController {

    private final ContractService contractService;

    /**
     * 계약 목록 조회 (관리자용)
     */
    @GetMapping
    @Operation(
            summary = "계약 목록 조회 (관리자)",
            description = "관리자가 계약 목록을 조회합니다.\n\n" +
                          "**페이지네이션:**\n" +
                          "- `page`: 페이지 번호 (1부터 시작, 기본값: 1)\n" +
                          "- `size`: 페이지 크기 (기본값: 10)"
    )
    public ResponseEntity<ApiResponse<PageResponse<ContractResponse>>> getContracts(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "페이지 번호 (1부터 시작)", example = "1")
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @Parameter(description = "페이지 크기", example = "10")
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            // TODO: 관리자 권한 확인 필요

            // 페이지 번호 유효성 검사
            if (page < 1) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("페이지 번호는 1 이상이어야 합니다."));
            }

            // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
            Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "contractDate"));
            Page<ContractResponse> contractPage = contractService.getContracts(pageable);

            PageResponse<ContractResponse> pageResponse = PageResponse.<ContractResponse>builder()
                    .data(contractPage.getContent())
                    .total(contractPage.getTotalElements())
                    .page(page)
                    .pageSize(size)
                    .totalPages(contractPage.getTotalPages())
                    .hasPrevious(contractPage.hasPrevious())
                    .hasNext(contractPage.hasNext())
                    .build();

            return ResponseEntity.ok(ApiResponse.success("계약 목록 조회에 성공했습니다.", pageResponse));
        } catch (Exception e) {
            log.error("계약 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("계약 목록 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 계약 상세 조회 (관리자용)
     */
    @GetMapping("/{contractId}")
    @Operation(
            summary = "계약 상세 조회 (관리자)",
            description = "관리자가 계약 상세 정보를 조회합니다.\n\n" +
                          "**응답 내용:**\n" +
                          "- 입찰 정보\n" +
                          "- 업체 정보\n" +
                          "- 시공 자재\n" +
                          "- 고객 정보\n" +
                          "- 설치 후기\n" +
                          "- 시공 사진 목록"
    )
    public ResponseEntity<ApiResponse<ContractDetailResponse>> getContractDetail(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "계약 ID", example = "1")
            @PathVariable Integer contractId) {
        try {
            // TODO: 관리자 권한 확인 필요

            ContractDetailResponse response = contractService.getContractDetail(contractId);
            return ResponseEntity.ok(ApiResponse.success("계약 상세 조회에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("계약 상세 조회 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("계약 상세 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("계약 상세 조회 중 오류가 발생했습니다."));
        }
    }

    /**
     * 계약 수정 (관리자용 - 시공 자재, 설치 후기, 시공 사진 수정 가능)
     */
    @PatchMapping("/{contractId}")
    @Operation(
            summary = "계약 수정 (관리자)",
            description = "관리자가 계약의 시공 자재, 설치 후기, 시공 사진을 수정합니다.\n\n" +
                          "**주의사항:**\n" +
                          "- 모든 필드는 옵셔널입니다. 변경할 항목만 보내면 됩니다.\n" +
                          "- `addPhotoImageIds`와 `deletePhotoIds`는 보내지 않거나 null, 빈 배열이면 처리하지 않습니다.\n" +
                          "- 예: 시공 자재만 수정하려면 `{\"solarModule\": \"새 태양광 모듈\"}`만 보내면 됩니다.\n\n" +
                          "**수정 가능한 항목:**\n" +
                          "- `solarModule`: 시공 자재 - 태양광 모듈 (옵셔널)\n" +
                          "- `solarModuleOrigin`: 시공 자재 - 태양광 모듈 제조국 (옵셔널, \"국내산\" 또는 \"중국산\")\n" +
                          "- `inverter`: 시공 자재 - 인버터 (옵셔널)\n" +
                          "- `inverterOrigin`: 시공 자재 - 인버터 제조국 (옵셔널, \"국내산\" 또는 \"중국산\")\n" +
                          "- `structure`: 시공 자재 - 구조물 (옵셔널)\n" +
                          "- `installationReview`: 설치 후기 (옵셔널)\n" +
                          "- `addPhotoImageIds`: 추가할 시공 사진 이미지 ID 목록 (옵셔널, 첫 번째 사진이 자동으로 대표 사진)\n" +
                          "- `deletePhotoIds`: 삭제할 시공 사진 이미지 ID 목록 (옵셔널, imageId)\n\n" +
                          "**시공 사진 규칙:**\n" +
                          "- 첫 번째로 추가된 사진이 자동으로 대표 사진이 됩니다.\n" +
                          "- 사진은 생성일순으로 정렬되어 표시됩니다."
    )
    public ResponseEntity<ApiResponse<ContractDetailResponse>> updateContract(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Parameter(description = "계약 ID", example = "1")
            @PathVariable Integer contractId,
            @Valid @RequestBody ContractUpdateRequest request) {
        try {
            // TODO: 관리자 권한 확인 필요

            ContractDetailResponse response = contractService.updateContract(contractId, request);
            return ResponseEntity.ok(ApiResponse.success("계약 수정에 성공했습니다.", response));
        } catch (IllegalArgumentException e) {
            log.error("계약 수정 실패: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("계약 수정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("계약 수정 중 오류가 발생했습니다."));
        }
    }

}


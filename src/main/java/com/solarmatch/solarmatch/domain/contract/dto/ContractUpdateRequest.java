package com.solarmatch.solarmatch.domain.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 계약 수정 요청 DTO (관리자용)
 * 시공 자재, 설치 후기, 시공 사진 수정 가능
 */
@Data
@Schema(description = "계약 수정 요청 (관리자용)\n\n" +
                      "**주의사항:**\n" +
                      "- 모든 필드는 옵셔널입니다. 변경할 항목만 보내면 됩니다.\n" +
                      "- `addPhotoImageIds`와 `deletePhotoIds`는 보내지 않거나 null, 빈 배열이면 처리하지 않습니다.\n" +
                      "- 예: 시공 자재만 수정하려면 `{\"solarModule\": \"새 태양광 모듈\"}`만 보내면 됩니다.")
public class ContractUpdateRequest {

    @Schema(description = "시공 자재 - 태양광 모듈 (옵셔널)", example = "현대에너지 무등급 650 W양면패널")
    private String solarModule;

    @Schema(description = "시공 자재 - 태양광 모듈 제조국 (옵셔널)", example = "국내산", allowableValues = {"국내산", "중국산"})
    private String solarModuleOrigin;

    @Schema(description = "시공 자재 - 인버터 (옵셔널)", example = "금비전자 3.5W 모델명 [AFKOWKOF]")
    private String inverter;

    @Schema(description = "시공 자재 - 인버터 제조국 (옵셔널)", example = "국내산", allowableValues = {"국내산", "중국산"})
    private String inverterOrigin;

    @Schema(description = "시공 자재 - 구조물 (옵셔널)", example = "포스맥각관")
    private String structure;

    @Schema(description = "설치 후기 (옵셔널)", example = "설치가 잘 완료되었습니다.")
    private String installationReview;

    @Schema(description = "추가할 시공 사진 목록 (옵셔널, 이미지 ID 목록, 순서대로 추가됨. 맨 앞 사진이 자동으로 대표 사진이 됨)", 
            example = "[1, 2, 3]")
    private List<Integer> addPhotoImageIds;

    @Schema(description = "삭제할 시공 사진 이미지 ID 목록 (옵셔널, imageId)", example = "[5, 6]")
    private List<Integer> deletePhotoIds;
}


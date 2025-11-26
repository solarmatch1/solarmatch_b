package com.solarmatch.solarmatch.domain.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 계약 시공 사진 추가/수정 요청 DTO
 */
@Data
@Schema(description = "계약 시공 사진 추가/수정 요청")
public class ContractPhotoRequest {

    @Schema(description = "이미지 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer imageId;

    @Schema(description = "대표 사진 여부", example = "true")
    private Boolean isRepresentative;
}


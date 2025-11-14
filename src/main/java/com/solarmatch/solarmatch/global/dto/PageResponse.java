package com.solarmatch.solarmatch.global.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 페이지네이션 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "페이지네이션 응답")
public class PageResponse<T> {

    @Schema(description = "데이터 목록")
    private List<T> data;

    @Schema(description = "전체 개수", example = "25")
    private Long total;

    @Schema(description = "현재 페이지 (1부터 시작)", example = "1")
    private Integer page;

    @Schema(description = "페이지 크기", example = "10")
    private Integer pageSize;

    @Schema(description = "전체 페이지 수", example = "3")
    private Integer totalPages;

    @Schema(description = "이전 페이지 존재 여부", example = "false")
    private Boolean hasPrevious;

    @Schema(description = "다음 페이지 존재 여부", example = "true")
    private Boolean hasNext;
}


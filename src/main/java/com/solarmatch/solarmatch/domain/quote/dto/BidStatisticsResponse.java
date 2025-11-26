package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 입찰 건수 통계 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "입찰 건수 통계 응답")
public class BidStatisticsResponse {

    @Schema(description = "통계 타입", example = "DAILY", allowableValues = {"DAILY", "WEEKLY", "MONTHLY"})
    private String type;

    @Schema(description = "통계 타입 라벨", example = "일간")
    private String typeLabel;

    @Schema(description = "시작 날짜", example = "2025-10-06")
    private String startDate;

    @Schema(description = "종료 날짜", example = "2025-10-13")
    private String endDate;

    @Schema(description = "통계 데이터 목록")
    private List<StatisticsData> data;

    @Schema(description = "전체 입찰 건수", example = "128")
    private Long totalCount;

    /**
     * 통계 데이터
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "통계 데이터")
    public static class StatisticsData {
        @Schema(description = "날짜/주/월 라벨", example = "7일")
        private String label;

        @Schema(description = "날짜 (YYYY-MM-DD 형식)", example = "2025-10-07")
        private String date;

        @Schema(description = "입찰 건수", example = "21")
        private Long count;
    }
}


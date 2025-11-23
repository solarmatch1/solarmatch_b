package com.solarmatch.solarmatch.domain.quote.dto;

import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 견적 응답 DTO
 */
@Data
@Builder
@Schema(description = "견적 응답")
public class QuoteResponse {

    @Schema(description = "견적 ID", example = "1")
    private Integer id;

    @Schema(description = "사용자 ID", example = "1")
    private Integer userId;

    @Schema(description = "사용자 이름", example = "홍길동")
    private String userName;

    @Schema(description = "설치 방식", example = "roof")
    private String installationType;

    @Schema(description = "설치 방식 라벨", example = "지붕형(기본형)")
    private String installationTypeLabel;

    @Schema(description = "구조 타입", example = "residential-solar")
    private String structureType;

    @Schema(description = "구조 타입 라벨", example = "주택용 태양광")
    private String structureTypeLabel;

    @Schema(description = "기본 주소", example = "서울특별시 강남구 테헤란로")
    private String baseAddress;

    @Schema(description = "상세 주소", example = "123번지 456호")
    private String detailAddress;

    @Schema(description = "현재 한전 용량 (kw, 소수점 3자리)", example = "99.760")
    private BigDecimal currentCapacity;

    @Schema(description = "설치 예정 용량 (kw, 소수점 3자리)", example = "3.000")
    private BigDecimal plannedCapacity;

    @Schema(description = "월평균 사용량 (kw, 소수점 3자리)", example = "200.500")
    private BigDecimal monthlyAverageUsage;

    @Schema(description = "기타 요청사항", example = "단독주택, 기와 지붕입니다. 남향으로 설치 부탁드립니다.")
    private String otherRequests;

    @Schema(description = "첨부 이미지 URL 목록")
    private List<String> imageUrls;

    @Schema(description = "마감 시간 (시간)", example = "24")
    private Integer deadlineHours;

    @Schema(description = "입찰 시작일", example = "2025-11-23T10:00:00")
    private LocalDateTime bidStartDate;

    @Schema(description = "마감일", example = "2025-11-24T10:00:00")
    private LocalDateTime deadlineDate;

    @Schema(description = "남은 시간 (시간)", example = "5")
    private Long remainingHours;

    @Schema(description = "상태", example = "BID_WAITING")
    private String status;

    @Schema(description = "상태 라벨", example = "입찰대기")
    private String statusLabel;

    @Schema(description = "입찰 개수", example = "5")
    private Long bidCount;

    @Schema(description = "생성일", example = "2025-11-23T10:00:00")
    private LocalDateTime createdAt;

    /**
     * Quote 엔티티를 QuoteResponse로 변환
     */
    public static QuoteResponse from(Quote quote, List<String> imageUrls, Long bidCount) {
        QuoteResponse.QuoteResponseBuilder builder = QuoteResponse.builder()
                .id(quote.getId())
                .userId(quote.getUser().getId())
                .userName(quote.getUser().getName())
                .installationType(quote.getInstallationType().getValue())
                .installationTypeLabel(quote.getInstallationType().getLabel())
                .structureType(quote.getStructureType().getValue())
                .structureTypeLabel(quote.getStructureType().getLabel())
                .baseAddress(quote.getBaseAddress())
                .detailAddress(quote.getDetailAddress())
                .currentCapacity(quote.getCurrentCapacity())
                .plannedCapacity(quote.getPlannedCapacity())
                .monthlyAverageUsage(quote.getMonthlyAverageUsage())
                .otherRequests(quote.getOtherRequests())
                .imageUrls(imageUrls)
                .deadlineHours(quote.getDeadlineHours())
                .bidStartDate(quote.getBidStartDate())
                .deadlineDate(quote.getDeadlineDate())
                .remainingHours(quote.getRemainingHours())
                .status(quote.getStatus().name())
                .statusLabel(getStatusLabel(quote.getStatus()))
                .bidCount(bidCount != null ? bidCount : 0L)
                .createdAt(quote.getCreatedAt());

        return builder.build();
    }

    private static String getStatusLabel(Quote.Status status) {
        return switch (status) {
            case BID_WAITING -> "입찰대기";
            case BID_COMPLETED -> "입찰완료";
            case CLOSED -> "마감";
            case CANCELLED -> "취소";
        };
    }
}


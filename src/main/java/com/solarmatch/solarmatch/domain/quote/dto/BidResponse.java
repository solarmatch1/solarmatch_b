package com.solarmatch.solarmatch.domain.quote.dto;

import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 입찰 응답 DTO
 */
@Data
@Builder
@Schema(description = "입찰 응답")
public class BidResponse {

    @Schema(description = "입찰 ID", example = "1")
    private Integer id;

    @Schema(description = "견적 ID", example = "1")
    private Integer quoteId;

    @Schema(description = "파트너 ID", example = "1")
    private Integer partnerId;

    @Schema(description = "파트너 회사명", example = "(주)태양광 전문")
    private String companyName;

    @Schema(description = "파트너 로고 URL", example = "https://...")
    private String logoUrl;

    @Schema(description = "입찰 가격 (만원 단위)", example = "500.0")
    private Double bidPrice;

    @Schema(description = "입찰 메모", example = "최선을 다해 시공하겠습니다.")
    private String memo;

    @Schema(description = "상태", example = "PENDING")
    private String status;

    @Schema(description = "상태 라벨", example = "대기 중")
    private String statusLabel;

    @Schema(description = "생성일", example = "2025-11-23T10:00:00")
    private LocalDateTime createdAt;

    /**
     * Bid 엔티티를 BidResponse로 변환
     */
    public static BidResponse from(Bid bid, String logoUrl) {
        return BidResponse.builder()
                .id(bid.getId())
                .quoteId(bid.getQuote().getId())
                .partnerId(bid.getPartner().getId())
                .companyName(bid.getPartner().getCompanyName())
                .logoUrl(logoUrl)
                .bidPrice(bid.getBidPrice())
                .memo(bid.getMemo())
                .status(bid.getStatus().name())
                .statusLabel(getStatusLabel(bid.getStatus()))
                .createdAt(bid.getCreatedAt())
                .build();
    }

    private static String getStatusLabel(Bid.Status status) {
        return switch (status) {
            case PENDING -> "대기 중";
            case ACCEPTED -> "수락됨";
            case REJECTED -> "거절됨";
            case CANCELLED -> "취소됨";
        };
    }
}


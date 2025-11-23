package com.solarmatch.solarmatch.domain.quote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 견적 상세 응답 DTO (입찰 목록 포함)
 */
@Data
@Builder
@Schema(description = "견적 상세 응답 (입찰 목록 포함)")
public class QuoteDetailResponse {

    @Schema(description = "견적 정보")
    private QuoteInfo quote;

    @Schema(description = "입찰 목록 (페이지네이션)")
    private BidListInfo bids;

    @Schema(
            description = "내 견적 여부 (일반 사용자만 해당)\n\n" +
                          "**일반 사용자(USER)인 경우:**\n" +
                          "- 본인의 견적인 경우: `true`\n" +
                          "- 다른 사람의 견적인 경우: `false`\n\n" +
                          "**파트너(PARTNER)인 경우:**\n" +
                          "- `null` (해당 없음)",
            example = "true",
            nullable = true
    )
    private Boolean isMyQuote;

    @Schema(
            description = "파트너 입찰 여부\n\n" +
                          "**일반 사용자(USER)인 경우:**\n" +
                          "- `null` (해당 없음)\n\n" +
                          "**파트너(PARTNER)인 경우:**\n" +
                          "- 입찰한 경우: `true`\n" +
                          "- 입찰하지 않은 경우: `false`",
            example = "true",
            nullable = true
    )
    private Boolean hasMyBid;

    @Schema(
            description = "내 입찰 ID\n\n" +
                          "**일반 사용자(USER)인 경우:**\n" +
                          "- `null` (해당 없음)\n\n" +
                          "**파트너(PARTNER)인 경우:**\n" +
                          "- 입찰한 경우: 입찰 ID (예: `1`)\n" +
                          "- 입찰하지 않은 경우: `null`\n\n" +
                          "**참고:** `hasMyBid`가 `true`일 때만 값이 존재합니다.",
            example = "1",
            nullable = true
    )
    private Integer myBidId;

    @Data
    @Builder
    @Schema(description = "견적 정보")
    public static class QuoteInfo {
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

        @Schema(description = "상태", example = "WAITING")
        private String status;

        @Schema(description = "상태 라벨", example = "입찰대기")
        private String statusLabel;

        @Schema(description = "입찰 개수", example = "5")
        private Long bidCount;

        @Schema(description = "생성일", example = "2025-11-23T10:00:00")
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    @Schema(description = "입찰 목록 정보 (페이지네이션)")
    public static class BidListInfo {
        @Schema(description = "입찰 목록")
        private List<BidSummary> data;

        @Schema(description = "전체 개수", example = "25")
        private Long total;

        @Schema(description = "현재 페이지 (0부터 시작)", example = "0")
        private Integer page;

        @Schema(description = "페이지 크기", example = "9")
        private Integer pageSize;

        @Schema(description = "전체 페이지 수", example = "3")
        private Integer totalPages;

        @Schema(description = "이전 페이지 존재 여부", example = "false")
        private Boolean hasPrevious;

        @Schema(description = "다음 페이지 존재 여부", example = "true")
        private Boolean hasNext;
    }

    @Data
    @Builder
    @Schema(description = "입찰 요약 정보 (카드용)")
    public static class BidSummary {
        @Schema(description = "입찰 ID", example = "1")
        private Integer bidId;

        @Schema(description = "파트너 ID", example = "1")
        private Integer partnerId;

        @Schema(description = "파트너 회사명", example = "(주)미래에너지솔루션")
        private String companyName;

        @Schema(description = "파트너 로고 URL", example = "https://...")
        private String logoUrl;

        @Schema(description = "입찰 가격 (만원 단위, null이면 미입찰)", example = "500.0")
        private Double bidPrice;
    }
}


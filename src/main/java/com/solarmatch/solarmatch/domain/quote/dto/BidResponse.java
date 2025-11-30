package com.solarmatch.solarmatch.domain.quote.dto;

import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import com.solarmatch.solarmatch.global.dto.PageResponse;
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

    @Schema(description = "파트너 회사 소개", example = "태양광 설치 전문 업체입니다. 10년 이상의 경험을 보유하고 있습니다.")
    private String companyIntroduction;

    @Schema(description = "입찰 가격 (만원 단위)", example = "500.0")
    private Double bidPrice;

    @Schema(description = "태양광 모듈", example = "현대에너지 무등급 650 W양면패널")
    private String solarModule;

    @Schema(description = "태양광 모듈 제조국", example = "국내산", allowableValues = {"국내산", "중국산"})
    private String solarModuleOrigin;

    @Schema(description = "인버터", example = "금비전자 3.5W 모델명 [AFKOWKOF]")
    private String inverter;

    @Schema(description = "인버터 제조국", example = "국내산", allowableValues = {"국내산", "중국산"})
    private String inverterOrigin;

    @Schema(description = "구조물", example = "알루미늄 구조물")
    private String structure;

    @Schema(description = "A/S 정보", example = "10년 무상 A/S, 25년 성능 보증")
    private String asInfo;

    @Schema(description = "입찰 메시지", example = "최선을 다해 시공하겠습니다.")
    private String memo;

    @Schema(description = "입찰 상태", example = "WAITING")
    private String bidStatus;

    @Schema(description = "입찰 상태 라벨", example = "입찰대기")
    private String bidStatusLabel;

    @Schema(description = "견적 상태", example = "WAITING")
    private String quoteStatus;

    @Schema(description = "견적 상태 라벨", example = "입찰대기")
    private String quoteStatusLabel;

    @Schema(description = "생성일", example = "2025-11-23T10:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "파트너 시공사례 (페이지네이션)")
    private PageResponse<ContractCaseResponse> contractCases;

    /**
     * Bid 엔티티를 BidResponse로 변환
     */
    public static BidResponse from(Bid bid, String logoUrl, PageResponse<ContractCaseResponse> contractCases) {
        return BidResponse.builder()
                .id(bid.getId())
                .quoteId(bid.getQuote().getId())
                .partnerId(bid.getPartner().getId())
                .companyName(bid.getPartner().getCompanyName())
                .logoUrl(logoUrl)
                .companyIntroduction(bid.getPartner().getCompanyIntroduction())
                .bidPrice(bid.getBidPrice())
                .solarModule(bid.getSolarModule())
                .solarModuleOrigin(bid.getSolarModuleOrigin())
                .inverter(bid.getInverter())
                .inverterOrigin(bid.getInverterOrigin())
                .structure(bid.getStructure())
                .asInfo(bid.getAsInfo())
                .memo(bid.getMemo())
                .bidStatus(bid.getStatus().name())
                .bidStatusLabel(getStatusLabel(bid.getStatus()))
                .quoteStatus(bid.getQuote().getStatus().name())
                .quoteStatusLabel(getQuoteStatusLabel(bid.getQuote().getStatus()))
                .createdAt(bid.getCreatedAt())
                .contractCases(contractCases)
                .build();
    }

    private static String getStatusLabel(Bid.Status status) {
        return switch (status) {
            case WAITING -> "입찰대기";
            case COMPLETED -> "계약완료";
            case CANCELED -> "입찰취소";
        };
    }

    private static String getQuoteStatusLabel(Quote.Status status) {
        return switch (status) {
            case WAITING -> "입찰대기";
            case COMPLETED -> "입찰완료";
            case CLOSED -> "입찰마감";
            case CANCELED -> "입찰취소";
        };
    }
}


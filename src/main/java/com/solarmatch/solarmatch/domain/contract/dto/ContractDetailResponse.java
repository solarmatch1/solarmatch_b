package com.solarmatch.solarmatch.domain.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 계약 상세 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "계약 상세 응답")
public class ContractDetailResponse {

    @Schema(description = "계약 정보")
    private ContractInfo contractInfo;

    @Schema(description = "견적 정보")
    private QuoteInfo quoteInfo;

    @Schema(description = "입찰 정보")
    private BidInfo bidInfo;

    @Schema(description = "고객 정보")
    private CustomerInfo customerInfo;

    @Schema(description = "설치 후기")
    private String installationReview;

    @Schema(description = "시공 사진 목록")
    private List<PhotoInfo> constructionPhotos;

    @Schema(description = "생성일", example = "2025-10-14T10:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일", example = "2025-10-15T10:00:00")
    private LocalDateTime updatedAt;

    /**
     * 견적 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "견적 정보")
    public static class QuoteInfo {
        @Schema(description = "견적명", example = "경상북도 성주군 주택용 150.000kw")
        private String quoteName;

        @Schema(description = "설치 방식", example = "지붕형(기본형)")
        private String installationType;

        @Schema(description = "구조 타입", example = "주택용 태양광")
        private String structureType;

        @Schema(description = "기본 주소", example = "경상북도 성주군")
        private String baseAddress;

        @Schema(description = "상세 주소", example = "성주읍 경산리 123-45")
        private String detailAddress;

        @Schema(description = "설치 예정 용량 (kw)", example = "150.0")
        private BigDecimal plannedCapacity;

        @Schema(description = "현재 한전 용량 (kw)", example = "99.76")
        private BigDecimal currentCapacity;

        @Schema(description = "월평균 사용량 (kw)", example = "99.76")
        private BigDecimal monthlyAverageUsage;

        @Schema(description = "기타", example = "발전소 대부분은 일반 사업주들의 사업장에 설치되어 있습니다.")
        private String other;
    }

    /**
     * 입찰 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "입찰 정보")
    public static class BidInfo {
        @Schema(description = "업체명", example = "(주)미래에너지솔루션")
        private String companyName;

        @Schema(description = "입찰가 (만원)", example = "350")
        private Double bidPrice;

        @Schema(description = "태양광 모듈", example = "현대에너지 무등급 650 W양면패널")
        private String solarModule;

        @Schema(description = "태양광 모듈 제조국", example = "국내산", allowableValues = {"국내산", "중국산"})
        private String solarModuleOrigin;

        @Schema(description = "인버터", example = "금비전자 3.5W 모델명 [AFKOWKOF]")
        private String inverter;

        @Schema(description = "인버터 제조국", example = "국내산", allowableValues = {"국내산", "중국산"})
        private String inverterOrigin;

        @Schema(description = "구조물", example = "포스맥각관")
        private String structure;

        @Schema(description = "A/S 정보", example = "10년 무상 A/S 제공")
        private String asInfo;

        @Schema(description = "입찰 메모", example = "추가 할인 가능합니다.")
        private String memo;
    }

    /**
     * 계약 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "계약 정보")
    public static class ContractInfo {
        @Schema(description = "계약 ID", example = "1")
        private Integer contractId;

        @Schema(description = "계약일", example = "2025-10-14")
        private LocalDate contractDate;

        @Schema(description = "계약 금액 (만원)", example = "350")
        private Double contractAmount;
    }

    /**
     * 고객 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "고객 정보")
    public static class CustomerInfo {
        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "이메일", example = "abcdefg@mail.com")
        private String email;

        @Schema(description = "휴대전화 번호", example = "010-1234-5678")
        private String phone;
    }

    /**
     * 시공 사진 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "시공 사진 정보")
    public static class PhotoInfo {
        @Schema(description = "계약 사진 ID", example = "1")
        private Integer contractPhotoId;

        @Schema(description = "이미지 ID", example = "1")
        private Integer imageId;

        @Schema(description = "이미지 URL", example = "https://...")
        private String imageUrl;

        @Schema(description = "대표 사진 여부", example = "true")
        private Boolean isRepresentative;
    }
}


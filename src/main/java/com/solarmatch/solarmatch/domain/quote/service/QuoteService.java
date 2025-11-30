package com.solarmatch.solarmatch.domain.quote.service;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.domain.quote.dto.*;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import com.solarmatch.solarmatch.domain.quote.repository.BidRepository;
import com.solarmatch.solarmatch.domain.quote.repository.QuoteRepository;
import com.solarmatch.solarmatch.global.config.AwsS3Config;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class QuoteService {

    private final QuoteRepository quoteRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final PartnerRepository partnerRepository;
    private final AwsS3Config awsS3Config;

    /**
     * 견적 생성
     */
    @Transactional
    public QuoteResponse createQuote(Integer userId, QuoteRequest request) {
        log.info("견적 생성 요청 - userId: {}, installationType: {}, structureType: {}",
                userId, request.getInstallationType(), request.getStructureType());

        // 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        // 설치 방식 변환
        Quote.InstallationType installationType = convertInstallationType(request.getInstallationType());
        if (installationType == null) {
            throw new IllegalArgumentException("유효하지 않은 설치 방식입니다.");
        }

        // 구조 타입 변환
        Quote.StructureType structureType = convertStructureType(request.getStructureType());
        if (structureType == null) {
            throw new IllegalArgumentException("유효하지 않은 구조 타입입니다.");
        }

        // 이미지 ID 검증 (최대 10개)
        if (request.getImageIds() != null && request.getImageIds().size() > 10) {
            throw new IllegalArgumentException("이미지는 최대 10개까지 첨부할 수 있습니다.");
        }

        // 견적 생성
        LocalDateTime now = LocalDateTime.now();
        Quote quote = Quote.builder()
                .user(user)
                .installationType(installationType)
                .structureType(structureType)
                .baseAddress(request.getBaseAddress())
                .detailAddress(request.getDetailAddress())
                .currentCapacity(request.getCurrentCapacity())
                .plannedCapacity(request.getPlannedCapacity())
                .monthlyAverageUsage(request.getMonthlyAverageUsage())
                .otherRequests(request.getOtherRequests())
                .imageIds(request.getImageIds() != null ? request.getImageIds() : new ArrayList<>())
                .deadlineHours(24) // 기본값 24시간
                .bidStartDate(now)
                .deadlineDate(now.plusHours(24)) // 마감일 미리 계산
                .status(Quote.Status.WAITING)
                .build();

        quote = quoteRepository.save(quote);
        log.info("견적 생성 완료 - quoteId: {}", quote.getId());

        // 이미지 URL 조회
        List<String> imageUrls = getImageUrls(quote.getImageIds());

        // 입찰 개수 조회
        Long bidCount = bidRepository.countByQuoteId(quote.getId());

        return QuoteResponse.from(quote, imageUrls, bidCount);
    }

    /**
     * 견적 상세 조회
     */
    public QuoteResponse getQuote(Integer quoteId) {
        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        // 이미지 URL 조회
        List<String> imageUrls = getImageUrls(quote.getImageIds());

        // 입찰 개수 조회
        Long bidCount = bidRepository.countByQuoteId(quoteId);

        return QuoteResponse.from(quote, imageUrls, bidCount);
    }

    /**
     * 견적 상세 조회 (입찰 목록 포함)
     */
    public QuoteDetailResponse getQuoteDetail(Integer quoteId, Integer userId, String role, Integer page, Integer size) {
        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        // 이미지 URL 조회
        List<String> imageUrls = getImageUrls(quote.getImageIds());

        // 입찰 개수 조회
        Long bidCount = bidRepository.countByQuoteId(quoteId);

        // 견적 정보 구성
        QuoteDetailResponse.QuoteInfo quoteInfo = QuoteDetailResponse.QuoteInfo.builder()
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
                .bidCount(bidCount)
                .createdAt(quote.getCreatedAt())
                .build();

        // 입찰 목록 조회 (페이지네이션)
        // 페이지는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
        Pageable bidPageable = org.springframework.data.domain.PageRequest.of(page - 1, size);
        Page<Bid> bidPage = bidRepository.findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(quoteId, bidPageable);

        // 입찰 요약 정보 변환
        List<QuoteDetailResponse.BidSummary> bidSummaries = bidPage.getContent().stream()
                .map(bid -> {
                    String logoUrl = getPartnerLogoUrl(bid.getPartner());
                    return QuoteDetailResponse.BidSummary.builder()
                            .bidId(bid.getId())
                            .partnerId(bid.getPartner().getId())
                            .companyName(bid.getPartner().getCompanyName())
                            .logoUrl(logoUrl)
                            .bidPrice(bid.getBidPrice())
                            .build();
                })
                .collect(Collectors.toList());

        QuoteDetailResponse.BidListInfo bidListInfo = QuoteDetailResponse.BidListInfo.builder()
                .data(bidSummaries)
                .total(bidPage.getTotalElements())
                .page(page)
                .pageSize(size)
                .totalPages(bidPage.getTotalPages())
                .hasPrevious(bidPage.hasPrevious())
                .hasNext(bidPage.hasNext())
                .build();

        // 유저의 본인 견적 여부 확인
        Boolean isMyQuote = null;
        if ("USER".equals(role) && userId != null) {
            isMyQuote = quote.getUser().getId().equals(userId);
        }

        // 파트너 입찰 여부 확인 (취소되지 않은 입찰만)
        Boolean hasMyBid = null;
        Integer myBidId = null;
        if ("PARTNER".equals(role) && userId != null) {
            var partnerOpt = partnerRepository.findByUserIdAndDeletedAtIsNull(userId);
            if (partnerOpt.isPresent()) {
                Integer partnerId = partnerOpt.get().getId();
                // 취소되지 않은 활성 입찰만 조회
                var myBidOpt = bidRepository.findActiveBidByQuoteIdAndPartnerId(quoteId, partnerId);
                if (myBidOpt.isPresent()) {
                    hasMyBid = true;
                    myBidId = myBidOpt.get().getId();
                } else {
                    hasMyBid = false;
                }
            }
        }

        return QuoteDetailResponse.builder()
                .quote(quoteInfo)
                .bids(bidListInfo)
                .isMyQuote(isMyQuote)
                .hasMyBid(hasMyBid)
                .myBidId(myBidId)
                .build();
    }

    /**
     * 상태 라벨 조회
     */
    private String getStatusLabel(Quote.Status status) {
        return switch (status) {
            case WAITING -> "입찰대기";
            case COMPLETED -> "입찰완료";
            case CLOSED -> "입찰마감";
            case CANCELED -> "입찰취소";
        };
    }

    /**
     * 파트너 로고 URL 조회
     */
    private String getPartnerLogoUrl(Partner partner) {
        if (partner.getLogoImageId() == null) {
            return awsS3Config.getDefaultLogoUrl();
        }

        return imageRepository.findByIdAndDeletedAtIsNull(partner.getLogoImageId())
                .map(Image::getUrl)
                .orElse(awsS3Config.getDefaultLogoUrl());
    }

    /**
     * 견적 목록 조회 (사용자용 - 내 신청)
     */
    public Page<QuoteResponse> getMyQuotes(Integer userId, Pageable pageable) {
        Page<Quote> quotes = quoteRepository.findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(userId, pageable);
        return quotes.map(quote -> {
            List<String> imageUrls = getImageUrls(quote.getImageIds());
            Long bidCount = bidRepository.countByQuoteId(quote.getId());
            return QuoteResponse.from(quote, imageUrls, bidCount);
        });
    }

    /**
     * 견적 목록 조회 (공개용 - 필터링)
     */
    public Page<QuoteResponse> getQuotes(
            String installationType,
            String structureType,
            String status,
            Boolean myApplication,
            Integer userId,
            String role,
            Pageable pageable) {

        Page<Quote> quotes;

        // 상태, 설치 방식, 구조 타입 변환 (공통)
        Quote.Status statusEnum = null;
        if (status != null && !status.trim().isEmpty()) {
            try {
                statusEnum = Quote.Status.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("유효하지 않은 상태 값: {}", status);
            }
        }

        Quote.InstallationType instType = convertInstallationType(installationType);
        Quote.StructureType structType = convertStructureType(structureType);

        // 내 신청만 보기 (일반 사용자) 또는 내 입찰만 보기 (파트너)
        if (Boolean.TRUE.equals(myApplication) && userId != null) {
            if ("PARTNER".equals(role)) {
                // 파트너인 경우: 파트너 ID를 가져와서 입찰한 견적만 조회 (필터 적용)
                var partnerOpt = partnerRepository.findByUserIdAndDeletedAtIsNull(userId);
                if (partnerOpt.isPresent()) {
                    Integer partnerId = partnerOpt.get().getId();
                    List<Integer> quoteIds = bidRepository.findQuoteIdsByPartnerId(partnerId);
                    if (quoteIds.isEmpty()) {
                        // 입찰한 견적이 없으면 빈 페이지 반환
                        quotes = Page.empty(pageable);
                    } else {
                        // 필터 적용하여 조회
                        quotes = quoteRepository.findQuotesByIdsWithFilters(quoteIds, statusEnum, instType, structType, pageable);
                    }
                } else {
                    // 파트너 정보가 없으면 빈 페이지 반환
                    quotes = Page.empty(pageable);
                }
            } else {
                // 일반 사용자인 경우: 내가 요청한 견적만 조회 (필터 적용)
                quotes = quoteRepository.findQuotesByUserIdWithFilters(userId, statusEnum, instType, structType, pageable);
            }
        }
        // 필터 조합 (status, installationType, structureType)
        else {
            // 동적 필터링 쿼리 사용
            quotes = quoteRepository.findQuotesWithFilters(statusEnum, instType, structType, pageable);
        }

        return quotes.map(quote -> {
            List<String> imageUrls = getImageUrls(quote.getImageIds());
            Long bidCount = bidRepository.countByQuoteId(quote.getId());
            return QuoteResponse.from(quote, imageUrls, bidCount);
        });
    }

    /**
     * 견적 수정 (관리자용 - 마감 시간 변경)
     */
    @Transactional
    public QuoteResponse updateQuote(Integer quoteId, QuoteUpdateRequest request) {
        log.info("견적 수정 요청 - quoteId: {}, deadlineHours: {}",
                quoteId, request.getDeadlineHours());

        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        // 마감 시간 변경 (필수)
        if (request.getDeadlineHours() == null) {
            throw new IllegalArgumentException("마감 시간을 입력해주세요.");
        }

        quote.updateDeadlineHours(request.getDeadlineHours());
        log.info("견적 마감 시간 변경 - quoteId: {}, deadlineHours: {}", quoteId, request.getDeadlineHours());

        quote = quoteRepository.save(quote);

        // 이미지 URL 조회
        List<String> imageUrls = getImageUrls(quote.getImageIds());

        // 입찰 개수 조회
        Long bidCount = bidRepository.countByQuoteId(quoteId);

        return QuoteResponse.from(quote, imageUrls, bidCount);
    }

    /**
     * 견적 삭제 (소프트 삭제)
     */
    @Transactional
    public void deleteQuote(Integer quoteId) {
        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        quote.delete();
        quoteRepository.save(quote);
        log.info("견적 삭제 완료 - quoteId: {}", quoteId);
    }

    /**
     * 설치 방식 변환
     */
    private Quote.InstallationType convertInstallationType(String value) {
        if (value == null) return null;
        return switch (value.toLowerCase()) {
            case "roof" -> Quote.InstallationType.ROOF;
            case "canopy" -> Quote.InstallationType.CANOPY;
            case "building" -> Quote.InstallationType.BUILDING;
            case "design" -> Quote.InstallationType.DESIGN;
            case "small" -> Quote.InstallationType.SMALL;
            default -> null;
        };
    }

    /**
     * 구조 타입 변환
     */
    private Quote.StructureType convertStructureType(String value) {
        if (value == null) return null;
        return switch (value.toLowerCase()) {
            case "residential-solar" -> Quote.StructureType.RESIDENTIAL_SOLAR;
            case "commercial-ppa" -> Quote.StructureType.COMMERCIAL_PPA;
            case "maintenance-as" -> Quote.StructureType.MAINTENANCE_AS;
            case "insurance-warranty" -> Quote.StructureType.INSURANCE_WARRANTY;
            case "mowing-drone" -> Quote.StructureType.MOWING_DRONE;
            default -> null;
        };
    }

    /**
     * 이미지 URL 목록 조회
     */
    private List<String> getImageUrls(List<Integer> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return new ArrayList<>();
        }

        return imageIds.stream()
                .map(imageId -> imageRepository.findByIdAndDeletedAtIsNull(imageId)
                        .map(Image::getUrl)
                        .orElse(null))
                .filter(url -> url != null)
                .collect(Collectors.toList());
    }
}


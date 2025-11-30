package com.solarmatch.solarmatch.domain.quote.service;

import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.contract.service.ContractService;
import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.domain.quote.dto.BidRequest;
import com.solarmatch.solarmatch.domain.quote.dto.BidResponse;
import com.solarmatch.solarmatch.domain.quote.dto.BidStatisticsResponse;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import com.solarmatch.solarmatch.domain.quote.repository.BidRepository;
import com.solarmatch.solarmatch.domain.quote.repository.QuoteRepository;
import com.solarmatch.solarmatch.global.config.AwsS3Config;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class BidService {

    private final BidRepository bidRepository;
    private final QuoteRepository quoteRepository;
    private final PartnerRepository partnerRepository;
    private final ImageRepository imageRepository;
    private final AwsS3Config awsS3Config;
    private final ContractService contractService;

    /**
     * 입찰 생성
     */
    @Transactional
    public BidResponse createBid(Integer partnerId, Integer quoteId, BidRequest request) {
        log.info("입찰 생성 요청 - partnerId: {}, quoteId: {}", partnerId, quoteId);

        // 견적 조회
        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        // 마감 여부 확인
        if (quote.isExpired()) {
            throw new IllegalArgumentException("마감된 견적에는 입찰할 수 없습니다.");
        }

        // 파트너 조회
        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("파트너를 찾을 수 없습니다."));

        // 파트너 승인 여부 확인
        if (partner.getStatus() != Partner.Status.APPROVED) {
            throw new IllegalArgumentException("승인된 파트너만 입찰할 수 있습니다.");
        }

        // 중복 입찰 확인 (하나의 견적당 1개만 가능)
        bidRepository.findByQuoteIdAndPartnerIdAndIsActiveTrueAndDeletedAtIsNull(quoteId, partnerId)
                .ifPresent(bid -> {
                    throw new IllegalArgumentException("이미 입찰한 견적입니다. 하나의 견적당 입찰은 1개만 가능합니다.");
                });

        // 하루 최대 5개 입찰 제한 확인
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        long todayBidCount = bidRepository.countByPartnerIdAndCreatedAtBetween(partnerId, startOfDay, endOfDay);
        if (todayBidCount >= 5) {
            throw new IllegalArgumentException("하루 최대 5개의 입찰만 가능합니다. (오늘 입찰 수: " + todayBidCount + "개)");
        }

        // 입찰 생성
        Bid bid = Bid.builder()
                .quote(quote)
                .partner(partner)
                .bidPrice(request.getBidPrice())
                .solarModule(request.getSolarModule())
                .solarModuleOrigin(request.getSolarModuleOrigin())
                .inverter(request.getInverter())
                .inverterOrigin(request.getInverterOrigin())
                .structure(request.getStructure())
                .asInfo(request.getAsInfo())
                .memo(request.getMemo())
                .status(Bid.Status.WAITING)
                .build();

        bid = bidRepository.save(bid);
        log.info("입찰 생성 완료 - bidId: {}", bid.getId());

        // 파트너 로고 URL 조회
        String logoUrl = getPartnerLogoUrl(partner);

        return BidResponse.from(bid, logoUrl, null);
    }

    /**
     * 견적별 입찰 목록 조회
     */
    public List<BidResponse> getBidsByQuote(Integer quoteId) {
        List<Bid> bids = bidRepository.findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(quoteId);

        return bids.stream()
                .map(bid -> {
                    String logoUrl = getPartnerLogoUrl(bid.getPartner());
                    return BidResponse.from(bid, logoUrl, null);
                })
                .collect(Collectors.toList());
    }

    /**
     * 파트너별 입찰 목록 조회
     */
    public List<BidResponse> getBidsByPartner(Integer partnerId) {
        List<Bid> bids = bidRepository.findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(partnerId);

        return bids.stream()
                .map(bid -> {
                    String logoUrl = getPartnerLogoUrl(bid.getPartner());
                    return BidResponse.from(bid, logoUrl, null);
                })
                .collect(Collectors.toList());
    }

    /**
     * 입찰 상세 조회
     */
    public BidResponse getBidDetail(Integer bidId, Integer casePage, Integer caseSize) {
        Bid bid = bidRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(bidId)
                .orElseThrow(() -> new IllegalArgumentException("입찰을 찾을 수 없습니다."));

        String logoUrl = getPartnerLogoUrl(bid.getPartner());
        
        // 파트너의 시공사례 조회 (페이지네이션)
        PageResponse<ContractCaseResponse> contractCases = null;
        Integer partnerId = bid.getPartner().getId();
        
        // 페이지 번호는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
        Pageable pageable = PageRequest.of(casePage - 1, caseSize, Sort.by(Sort.Direction.DESC, "contractDate"));
        Page<ContractCaseResponse> casePageResult = contractService.getContractCasesByPartnerWithPagination(partnerId, pageable);
        
        contractCases = PageResponse.<ContractCaseResponse>builder()
                .data(casePageResult.getContent())
                .total(casePageResult.getTotalElements())
                .page(casePage)
                .pageSize(caseSize)
                .totalPages(casePageResult.getTotalPages())
                .hasPrevious(casePageResult.hasPrevious())
                .hasNext(casePageResult.hasNext())
                .build();
        
        return BidResponse.from(bid, logoUrl, contractCases);
    }

    /**
     * 입찰 수락 (계약하기)
     */
    @Transactional
    public BidResponse acceptBid(Integer bidId, Integer userId) {
        log.info("입찰 수락 요청 - bidId: {}, userId: {}", bidId, userId);

        Bid bid = bidRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(bidId)
                .orElseThrow(() -> new IllegalArgumentException("입찰을 찾을 수 없습니다."));

        Quote quote = bid.getQuote();

        // 견적 소유자 확인
        if (!quote.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("본인의 견적만 수락할 수 있습니다.");
        }

        // 이미 수락된 입찰이 있는지 확인
        boolean hasCompletedBid = bidRepository.findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(quote.getId())
                .stream()
                .anyMatch(b -> b.getStatus() == Bid.Status.COMPLETED);

        if (hasCompletedBid) {
            throw new IllegalArgumentException("이미 수락된 입찰이 있습니다.");
        }

        // 입찰 수락 처리
        bid.setStatus(Bid.Status.COMPLETED);
        bid = bidRepository.save(bid);

        // 견적 상태를 입찰완료로 변경
        quote.setStatus(Quote.Status.COMPLETED);
        quoteRepository.save(quote);

        // 계약 생성 (입찰 수락 시 자동 생성)
        try {
            contractService.createContract(bid);
            log.info("계약 생성 완료 - bidId: {}", bid.getId());
        } catch (Exception e) {
            log.error("계약 생성 중 오류 발생 - bidId: {}, error: {}", bid.getId(), e.getMessage(), e);
            // 계약 생성 실패해도 입찰 수락은 완료된 것으로 처리
        }

        log.info("입찰 수락 완료 - bidId: {}, quoteId: {}", bid.getId(), quote.getId());

        String logoUrl = getPartnerLogoUrl(bid.getPartner());
        return BidResponse.from(bid, logoUrl, null);
    }

    /**
     * 입찰 취소 (파트너)
     */
    @Transactional
    public void cancelBid(Integer bidId, Integer partnerId) {
        log.info("입찰 취소 요청 - bidId: {}, partnerId: {}", bidId, partnerId);

        Bid bid = bidRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(bidId)
                .orElseThrow(() -> new IllegalArgumentException("입찰을 찾을 수 없습니다."));

        // 파트너 확인
        if (!bid.getPartner().getId().equals(partnerId)) {
            throw new IllegalArgumentException("본인의 입찰만 취소할 수 있습니다.");
        }

        // 이미 수락된 입찰은 취소 불가
        if (bid.getStatus() == Bid.Status.COMPLETED) {
            throw new IllegalArgumentException("수락된 입찰은 취소할 수 없습니다.");
        }

        // 입찰 취소 처리
        bid.setStatus(Bid.Status.CANCELED);
        bidRepository.save(bid);

        log.info("입찰 취소 완료 - bidId: {}", bid.getId());
    }

    /**
     * 입찰 건수 통계 조회
     */
    public BidStatisticsResponse getBidStatistics(String type, LocalDate startDate, LocalDate endDate) {
        log.info("입찰 건수 통계 조회 - type: {}, startDate: {}, endDate: {}", type, startDate, endDate);

        List<BidStatisticsResponse.StatisticsData> dataList = new ArrayList<>();
        long totalCount = 0;

        switch (type.toUpperCase()) {
            case "DAILY":
                List<Object[]> dailyResults = bidRepository.countDailyBids(startDate, endDate);
                for (Object[] result : dailyResults) {
                    // 네이티브 쿼리 결과는 java.sql.Date 또는 LocalDate로 반환될 수 있음
                    LocalDate date;
                    if (result[0] instanceof java.sql.Date) {
                        date = ((java.sql.Date) result[0]).toLocalDate();
                    } else if (result[0] instanceof LocalDate) {
                        date = (LocalDate) result[0];
                    } else {
                        // String으로 반환되는 경우
                        date = LocalDate.parse(result[0].toString());
                    }
                    Long count = ((Number) result[1]).longValue();
                    totalCount += count;
                    dataList.add(BidStatisticsResponse.StatisticsData.builder()
                            .label(date.getMonthValue() + "월 " + date.getDayOfMonth() + "일")
                            .date(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                            .count(count)
                            .build());
                }
                break;

            case "WEEKLY":
                List<Object[]> weeklyResults = bidRepository.countWeeklyBids(startDate, endDate);
                for (Object[] result : weeklyResults) {
                    Integer week = ((Number) result[0]).intValue();
                    Long count = ((Number) result[1]).longValue();
                    totalCount += count;
                    // 주차 계산 (YYYY-WW 형식)
                    int year = week / 100;
                    int weekNum = week % 100;
                    String weekLabel = year + "년 " + weekNum + "주차";
                    String weekDate = String.format("%d-%02d", year, weekNum);
                    dataList.add(BidStatisticsResponse.StatisticsData.builder()
                            .label(weekLabel)
                            .date(weekDate)
                            .count(count)
                            .build());
                }
                break;

            case "MONTHLY":
                List<Object[]> monthlyResults = bidRepository.countMonthlyBids(startDate, endDate);
                for (Object[] result : monthlyResults) {
                    String month = (String) result[0];
                    Long count = ((Number) result[1]).longValue();
                    totalCount += count;
                    // YYYY-MM 형식을 YYYY년 MM월로 변환
                    String[] parts = month.split("-");
                    String monthLabel = parts[0] + "년 " + Integer.parseInt(parts[1]) + "월";
                    dataList.add(BidStatisticsResponse.StatisticsData.builder()
                            .label(monthLabel)
                            .date(month)
                            .count(count)
                            .build());
                }
                break;

            default:
                throw new IllegalArgumentException("지원하지 않는 통계 타입입니다. (DAILY, WEEKLY, MONTHLY)");
        }

        String typeLabel = switch (type.toUpperCase()) {
            case "DAILY" -> "일간";
            case "WEEKLY" -> "주간";
            case "MONTHLY" -> "월간";
            default -> type;
        };

        return BidStatisticsResponse.builder()
                .type(type.toUpperCase())
                .typeLabel(typeLabel)
                .startDate(startDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
                .endDate(endDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
                .data(dataList)
                .totalCount(totalCount)
                .build();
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
}


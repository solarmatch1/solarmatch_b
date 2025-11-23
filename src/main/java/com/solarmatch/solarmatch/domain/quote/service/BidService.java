package com.solarmatch.solarmatch.domain.quote.service;

import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.domain.quote.dto.BidRequest;
import com.solarmatch.solarmatch.domain.quote.dto.BidResponse;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import com.solarmatch.solarmatch.domain.quote.repository.BidRepository;
import com.solarmatch.solarmatch.domain.quote.repository.QuoteRepository;
import com.solarmatch.solarmatch.global.config.AwsS3Config;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        // 중복 입찰 확인
        bidRepository.findByQuoteIdAndPartnerIdAndIsActiveTrueAndDeletedAtIsNull(quoteId, partnerId)
                .ifPresent(bid -> {
                    throw new IllegalArgumentException("이미 입찰한 견적입니다.");
                });

        // 입찰 생성
        Bid bid = Bid.builder()
                .quote(quote)
                .partner(partner)
                .bidPrice(request.getBidPrice())
                .memo(request.getMemo())
                .status(Bid.Status.PENDING)
                .build();

        bid = bidRepository.save(bid);
        log.info("입찰 생성 완료 - bidId: {}", bid.getId());

        // 파트너 로고 URL 조회
        String logoUrl = getPartnerLogoUrl(partner);

        return BidResponse.from(bid, logoUrl);
    }

    /**
     * 견적별 입찰 목록 조회
     */
    public List<BidResponse> getBidsByQuote(Integer quoteId) {
        List<Bid> bids = bidRepository.findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(quoteId);

        return bids.stream()
                .map(bid -> {
                    String logoUrl = getPartnerLogoUrl(bid.getPartner());
                    return BidResponse.from(bid, logoUrl);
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
                    return BidResponse.from(bid, logoUrl);
                })
                .collect(Collectors.toList());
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


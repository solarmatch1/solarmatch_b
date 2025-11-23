package com.solarmatch.solarmatch.domain.quote.service;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.quote.dto.*;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import com.solarmatch.solarmatch.domain.quote.repository.BidRepository;
import com.solarmatch.solarmatch.domain.quote.repository.QuoteRepository;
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
                .status(Quote.Status.BID_WAITING)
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
            Boolean myApplication,
            Integer userId,
            Pageable pageable) {

        Page<Quote> quotes;

        // 내 신청만 보기
        if (Boolean.TRUE.equals(myApplication) && userId != null) {
            quotes = quoteRepository.findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(userId, pageable);
        }
        // 설치 방식과 구조 타입 모두 지정
        else if (installationType != null && structureType != null) {
            Quote.InstallationType instType = convertInstallationType(installationType);
            Quote.StructureType structType = convertStructureType(structureType);
            if (instType != null && structType != null) {
                quotes = quoteRepository.findByInstallationTypeAndStructureTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
                        instType, structType, pageable);
            } else {
                quotes = quoteRepository.findAll(pageable);
            }
        }
        // 설치 방식만 지정
        else if (installationType != null) {
            Quote.InstallationType instType = convertInstallationType(installationType);
            if (instType != null) {
                quotes = quoteRepository.findByInstallationTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(instType, pageable);
            } else {
                quotes = quoteRepository.findAll(pageable);
            }
        }
        // 구조 타입만 지정
        else if (structureType != null) {
            Quote.StructureType structType = convertStructureType(structureType);
            if (structType != null) {
                quotes = quoteRepository.findByStructureTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(structType, pageable);
            } else {
                quotes = quoteRepository.findAll(pageable);
            }
        }
        // 필터 없음
        else {
            quotes = quoteRepository.findAll(pageable);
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
        log.info("견적 수정 요청 - quoteId: {}, deadlineHours: {}, status: {}",
                quoteId, request.getDeadlineHours(), request.getStatus());

        Quote quote = quoteRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("견적을 찾을 수 없습니다."));

        // 마감 시간 변경
        if (request.getDeadlineHours() != null) {
            quote.updateDeadlineHours(request.getDeadlineHours());
            log.info("견적 마감 시간 변경 - quoteId: {}, deadlineHours: {}", quoteId, request.getDeadlineHours());
        }

        // 상태 변경
        if (request.getStatus() != null) {
            try {
                Quote.Status status = Quote.Status.valueOf(request.getStatus());
                quote.setStatus(status);
                log.info("견적 상태 변경 - quoteId: {}, status: {}", quoteId, status);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("유효하지 않은 상태입니다.");
            }
        }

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


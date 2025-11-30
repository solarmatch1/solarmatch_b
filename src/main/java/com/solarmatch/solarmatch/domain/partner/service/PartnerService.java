package com.solarmatch.solarmatch.domain.partner.service;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerRequest;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerResponse;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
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

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartnerService {

    private final PartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final QuoteRepository quoteRepository;
    private final AwsS3Config awsS3Config;

    /**
     * 파트너 신청
     */
    @Transactional
    public PartnerResponse applyPartner(Integer userId, PartnerRequest request) {
        // 사용자 존재 확인
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        // 이미 신청한 파트너가 있는지 확인 (대기 중, 승인된 경우, 또는 반려된 경우)
        partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                .ifPresent(partner -> {
                    log.warn("기존 파트너 신청 발견: userId={}, status={}, partnerId={}", 
                            userId, partner.getStatus(), partner.getId());
                    if (partner.getStatus() == Partner.Status.PENDING) {
                        throw new IllegalArgumentException("이미 파트너 신청이 진행 중입니다.");
                    }
                    if (partner.getStatus() == Partner.Status.APPROVED) {
                        throw new IllegalArgumentException("이미 승인된 파트너입니다.");
                    }
                    if (partner.getStatus() == Partner.Status.REJECTED) {
                        throw new IllegalArgumentException("반려된 파트너 신청이 있습니다. 재신청할 수 없습니다.");
                    }
                });

        // 사용자가 등록한 견적이 있는지 확인
        long quoteCount = quoteRepository.countByUser_IdAndIsActiveTrueAndDeletedAtIsNull(userId);
        if (quoteCount > 0) {
            throw new IllegalArgumentException("견적을 등록한 사용자는 파트너로 지원할 수 없습니다.");
        }

        // 로고 이미지 검증 (logoImageId가 제공된 경우)
        Image logoImage = null;
        if (request.getLogoImageId() != null) {
            logoImage = imageRepository.findByIdAndDeletedAtIsNull(request.getLogoImageId())
                    .orElseThrow(() -> new IllegalArgumentException("로고 이미지를 찾을 수 없습니다."));
            
            // 이미지 타입이 LOGO인지 확인
            if (logoImage.getImageType() != Image.ImageType.LOGO) {
                throw new IllegalArgumentException("로고 이미지 타입이 아닙니다.");
            }
        }

        // 업체 소개글 처리 (빈 문자열인 경우 null로 변환)
        String companyIntroduction = request.getCompanyIntroduction();
        if (companyIntroduction != null && companyIntroduction.trim().isEmpty()) {
            companyIntroduction = null;
        }
        
        log.debug("파트너 신청 데이터: companyIntroduction={}, length={}", 
                companyIntroduction, companyIntroduction != null ? companyIntroduction.length() : 0);
        
        // 파트너 신청 생성
        Partner partner = Partner.builder()
                .user(user)
                .companyName(request.getCompanyName())
                .baseAddress(request.getBaseAddress())
                .detailAddress(request.getDetailAddress())
                .logoImageId(request.getLogoImageId())
                .phone(request.getPhone())
                .representativeName(request.getRepresentativeName())
                .companyEmail(request.getCompanyEmail())
                .experienceYears(request.getExperienceYears())
                .serviceAreas(request.getServiceAreas())
                .companyIntroduction(companyIntroduction)
                .status(Partner.Status.PENDING)
                .build();

        Partner savedPartner = partnerRepository.save(partner);
        
        // 로고 이미지에 파트너 ID 연결 (이미지가 있는 경우)
        if (logoImage != null && logoImage.getPartner() == null) {
            logoImage.setPartner(savedPartner);
            imageRepository.save(logoImage);
        }
        
        log.info("파트너 신청 완료: id={}, userId={}, companyName={}, companyIntroduction={}", 
                savedPartner.getId(), userId, savedPartner.getCompanyName(), savedPartner.getCompanyIntroduction());
        
        // 저장된 파트너를 다시 조회하여 최신 데이터 확인
        Partner refreshedPartner = partnerRepository.findByIdAndDeletedAtIsNull(savedPartner.getId())
                .orElse(savedPartner);
        
        log.debug("조회된 파트너 companyIntroduction: {}", refreshedPartner.getCompanyIntroduction());

        return toPartnerResponse(refreshedPartner);
    }

    /**
     * 관리자용: 파트너 목록 조회 (페이지네이션)
     */
    public PageResponse<PartnerResponse> getAllPartners(int page, int pageSize, Partner.Status status) {
        Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<Partner> partnerPage;
        if (status != null) {
            partnerPage = partnerRepository.findAllByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status, pageable);
        } else {
            partnerPage = partnerRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc(pageable);
        }
        
        log.info("관리자: 파트너 조회 - 페이지: {}, 페이지 크기: {}, 상태: {}, 전체: {}개", 
                page, pageSize, status, partnerPage.getTotalElements());
        
        List<PartnerResponse> partnerList = partnerPage.getContent().stream()
                .map(this::toPartnerResponse)
                .collect(Collectors.toList());
        
        return PageResponse.<PartnerResponse>builder()
                .data(partnerList)
                .total(partnerPage.getTotalElements())
                .page(page)
                .pageSize(pageSize)
                .totalPages(partnerPage.getTotalPages())
                .hasPrevious(partnerPage.hasPrevious())
                .hasNext(partnerPage.hasNext())
                .build();
    }

    /**
     * 관리자용: 파트너 상세 조회
     */
    public PartnerResponse getPartnerById(Integer id) {
        Partner partner = partnerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalArgumentException("파트너를 찾을 수 없습니다."));
        
        log.info("관리자: 파트너 상세 조회 - id={}", id);
        return toPartnerResponse(partner);
    }

    /**
     * 사용자용: 내 파트너 신청 조회
     */
    public PartnerResponse getMyPartnerApplication(Integer userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new IllegalArgumentException("파트너 신청 내역이 없습니다."));
        
        log.info("사용자 파트너 신청 조회: userId={}, id={}", userId, partner.getId());
        return toPartnerResponse(partner);
    }

    /**
     * Partner Entity를 PartnerResponse로 변환 (로고 이미지 URL 포함, 기본 이미지 지원)
     */
    private PartnerResponse toPartnerResponse(Partner partner) {
        String logoUrl = null;
        
        // 로고 이미지 ID가 있으면 해당 이미지 URL 반환
        if (partner.getLogoImageId() != null) {
            logoUrl = imageRepository.findByIdAndDeletedAtIsNull(partner.getLogoImageId())
                    .map(image -> image.getUrl())
                    .orElse(null);
        }
        
        // 로고 이미지 ID가 null이거나 이미지를 찾을 수 없으면 기본 이미지 URL 반환
        if (logoUrl == null) {
            logoUrl = awsS3Config.getDefaultLogoUrl();
        }

        return PartnerResponse.builder()
                .userId(partner.getUser().getId())
                .companyName(partner.getCompanyName())
                .baseAddress(partner.getBaseAddress())
                .detailAddress(partner.getDetailAddress())
                .logoUrl(logoUrl)
                .phone(partner.getPhone())
                .representativeName(partner.getRepresentativeName())
                .companyEmail(partner.getCompanyEmail())
                .experienceYears(partner.getExperienceYears())
                .serviceAreas(partner.getServiceAreas())
                .companyIntroduction(partner.getCompanyIntroduction())
                .status(partner.getStatus().name())
                .createdAt(partner.getCreatedAt())
                .updatedAt(partner.getUpdatedAt())
                .build();
    }
}


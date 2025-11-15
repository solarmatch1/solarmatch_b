package com.solarmatch.solarmatch.domain.partner.service;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerRequest;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerResponse;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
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

    /**
     * 파트너 신청
     */
    @Transactional
    public PartnerResponse applyPartner(Integer userId, PartnerRequest request) {
        // 사용자 존재 확인
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        // 이미 신청한 파트너가 있는지 확인 (대기 중이거나 승인된 경우)
        partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                .ifPresent(partner -> {
                    if (partner.getStatus() == Partner.Status.PENDING) {
                        throw new IllegalArgumentException("이미 파트너 신청이 진행 중입니다.");
                    }
                    if (partner.getStatus() == Partner.Status.APPROVED) {
                        throw new IllegalArgumentException("이미 승인된 파트너입니다.");
                    }
                });

        // 파트너 신청 생성
        Partner partner = Partner.builder()
                .user(user)
                .companyName(request.getCompanyName())
                .address(request.getAddress())
                .phone(request.getPhone())
                .representativeName(request.getRepresentativeName())
                .companyEmail(request.getCompanyEmail())
                .experienceYears(request.getExperienceYears())
                .serviceAreas(request.getServiceAreas())
                .status(Partner.Status.PENDING)
                .build();

        Partner savedPartner = partnerRepository.save(partner);
        log.info("파트너 신청 완료: id={}, userId={}, companyName={}", savedPartner.getId(), userId, savedPartner.getCompanyName());

        return PartnerResponse.from(savedPartner);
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
                .map(PartnerResponse::from)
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
        return PartnerResponse.from(partner);
    }

    /**
     * 사용자용: 내 파트너 신청 조회
     */
    public PartnerResponse getMyPartnerApplication(Integer userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new IllegalArgumentException("파트너 신청 내역이 없습니다."));
        
        log.info("사용자 파트너 신청 조회: userId={}, id={}", userId, partner.getId());
        return PartnerResponse.from(partner);
    }
}


package com.solarmatch.solarmatch.domain.auth.service;

import com.solarmatch.solarmatch.domain.auth.dto.UserAdminDetailResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminListResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminUpdateRequest;
import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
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
public class UserAdminService {

    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;

    /**
     * 관리자용: 회원 목록 조회 (페이지네이션)
     * @param page 페이지 번호 (1부터 시작)
     * @param pageSize 페이지 크기
     * @param type 필터 타입 (USER: 일반 회원, PARTNER: 파트너)
     */
    public PageResponse<UserAdminListResponse> getUserList(int page, int pageSize, String type) {
        Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        List<UserAdminListResponse> resultList;
        long total;
        int totalPages;
        boolean hasPrevious;
        boolean hasNext;
        
        if ("PARTNER".equalsIgnoreCase(type)) {
            // 파트너만 조회
            Page<Partner> partnerPage = partnerRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc(pageable);
            
            resultList = partnerPage.getContent().stream()
                    .map(UserAdminListResponse::fromPartner)
                    .collect(Collectors.toList());
            
            total = partnerPage.getTotalElements();
            totalPages = partnerPage.getTotalPages();
            hasPrevious = partnerPage.hasPrevious();
            hasNext = partnerPage.hasNext();
            
            log.info("관리자: 파트너 목록 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                    page, pageSize, total);
        } else {
            // 일반 회원만 조회 (파트너가 없는 사용자)
            Page<User> userPage = userRepository.findUsersWithoutPartners(pageable);
            
            resultList = userPage.getContent().stream()
                    .map(UserAdminListResponse::fromUser)
                    .collect(Collectors.toList());
            
            total = userPage.getTotalElements();
            totalPages = userPage.getTotalPages();
            hasPrevious = userPage.hasPrevious();
            hasNext = userPage.hasNext();
            
            log.info("관리자: 일반 회원 목록 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                    page, pageSize, total);
        }
        
        return PageResponse.<UserAdminListResponse>builder()
                .data(resultList)
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .totalPages(totalPages)
                .hasPrevious(hasPrevious)
                .hasNext(hasNext)
                .build();
    }

    /**
     * 관리자용: 회원 상세 조회
     */
    public UserAdminDetailResponse getUserDetail(Integer id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
        
        // 파트너 정보 조회 (있는 경우)
        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).orElse(null);
        
        log.info("관리자: 회원 상세 조회 - id={}, hasPartner={}", id, partner != null);
        return UserAdminDetailResponse.from(user, partner);
    }

    /**
     * 관리자용: 회원 정보 수정
     * - 파트너인 경우: 파트너 상태 및 업체 소개글 수정 가능
     */
    @Transactional
    public UserAdminDetailResponse updateUser(Integer id, UserAdminUpdateRequest request) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
        
        // 파트너 정보 조회
        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).orElse(null);
        
        if (partner == null) {
            throw new IllegalArgumentException("파트너 정보가 없습니다. 일반 회원은 수정할 수 없습니다.");
        }
        
        // 파트너 상태 업데이트
        if (request.getPartnerStatus() != null && !request.getPartnerStatus().trim().isEmpty()) {
            try {
                Partner.Status newStatus = Partner.Status.valueOf(request.getPartnerStatus().toUpperCase());
                if (newStatus == Partner.Status.APPROVED) {
                    partner.approve();
                } else if (newStatus == Partner.Status.REJECTED) {
                    partner.reject();
                } else {
                    partner.setStatus(newStatus);
                }
                log.info("관리자: 파트너 상태 변경 - id={}, status={}", partner.getId(), newStatus);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("유효하지 않은 파트너 상태입니다: " + request.getPartnerStatus());
            }
        }
        
        // 업체 소개글 업데이트
        if (request.getCompanyIntroduction() != null) {
            partner.setCompanyIntroduction(request.getCompanyIntroduction());
            log.info("관리자: 업체 소개글 수정 - id={}", partner.getId());
        }
        
        // 저장
        partnerRepository.save(partner);
        
        log.info("관리자: 회원 정보 수정 완료 - id={}", id);
        return UserAdminDetailResponse.from(user, partner);
    }
}


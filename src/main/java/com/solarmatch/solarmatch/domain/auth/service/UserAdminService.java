package com.solarmatch.solarmatch.domain.auth.service;

import com.solarmatch.solarmatch.domain.auth.dto.TodayRegistrationStatsResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminDetailResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminListResponse;
import com.solarmatch.solarmatch.domain.auth.dto.UserAdminUpdateRequest;
import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.contract.service.ContractService;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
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
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserAdminService {

    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;
    private final ImageRepository imageRepository;
    private final AwsS3Config awsS3Config;
    private final ContractService contractService;

    /**
     * 관리자용: 회원 목록 조회 (페이지네이션)
     * @param page 페이지 번호 (1부터 시작)
     * @param pageSize 페이지 크기
     * @param type 필터 타입 (USER: 일반 회원, PARTNER: 파트너)
     * @param showDeletedOnly 탈퇴 회원만 보기 여부 (true: 탈퇴 회원만, false: 전체)
     */
    public PageResponse<UserAdminListResponse> getUserList(int page, int pageSize, String type, Boolean showDeletedOnly) {
        Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        // showDeletedOnly가 null이면 false로 처리
        boolean isDeletedOnly = Boolean.TRUE.equals(showDeletedOnly);
        
        log.info("관리자: 회원 목록 조회 시작 - page: {}, pageSize: {}, type: {}, showDeletedOnly: {}, isDeletedOnly: {}", 
                page, pageSize, type, showDeletedOnly, isDeletedOnly);
        
        List<UserAdminListResponse> resultList;
        long total;
        int totalPages;
        boolean hasPrevious;
        boolean hasNext;
        
        if ("PARTNER".equalsIgnoreCase(type)) {
            Page<Partner> partnerPage;
            
            if (isDeletedOnly) {
                // 탈퇴한 파트너만 조회 (User의 deletedAt가 NOT NULL인 경우)
                partnerPage = partnerRepository.findAllByDeletedAtIsNotNullOrderByCreatedAtDesc(pageable);
                log.info("관리자: 탈퇴한 파트너 목록 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                        page, pageSize, partnerPage.getTotalElements());
            } else {
                // 파트너만 조회 (APPROVED, REJECTED 상태만, 삭제된 파트너 포함)
                // PENDING 상태는 일반 회원 목록에 표시되므로 제외
                partnerPage = partnerRepository.findAllApprovedPartnersOrderByCreatedAtDesc(pageable);
                log.info("관리자: 파트너 목록 조회 (APPROVED, REJECTED) - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                        page, pageSize, partnerPage.getTotalElements());
            }
            
            resultList = partnerPage.getContent().stream()
                    .map(partner -> {
                        String logoUrl = getLogoUrl(partner);
                        return UserAdminListResponse.fromPartner(partner, logoUrl);
                    })
                    .collect(Collectors.toList());
            
            total = partnerPage.getTotalElements();
            totalPages = partnerPage.getTotalPages();
            hasPrevious = partnerPage.hasPrevious();
            hasNext = partnerPage.hasNext();
        } else {
            Page<User> userPage;
            
            if (isDeletedOnly) {
                // 탈퇴한 일반 회원만 조회
                userPage = userRepository.findDeletedUsersWithoutPartners(pageable);
                log.info("관리자: 탈퇴한 일반 회원 목록 조회 - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                        page, pageSize, userPage.getTotalElements());
            } else {
                // 일반 회원만 조회 (파트너가 없는 사용자, 삭제된 회원 포함)
                userPage = userRepository.findUsersWithoutPartnersIncludingDeleted(pageable);
                log.info("관리자: 일반 회원 목록 조회 (전체) - 페이지: {}, 페이지 크기: {}, 전체: {}개", 
                        page, pageSize, userPage.getTotalElements());
            }
            
            resultList = userPage.getContent().stream()
                    .map(user -> {
                        // 파트너 정보 조회 (PENDING 상태인 경우도 포함)
                        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).orElse(null);
                        String partnerStatus = null;
                        if (partner != null) {
                            partnerStatus = partner.getStatus().name();
                        }
                        return UserAdminListResponse.fromUser(user, partnerStatus);
                    })
                    .collect(Collectors.toList());
            
            total = userPage.getTotalElements();
            totalPages = userPage.getTotalPages();
            hasPrevious = userPage.hasPrevious();
            hasNext = userPage.hasNext();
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
     * 탈퇴한 회원도 조회 가능 (관리자용이므로)
     */
    public UserAdminDetailResponse getUserDetail(Integer id, Integer casePage, Integer caseSize) {
        try {
            // 관리자용이므로 탈퇴한 회원도 조회 가능
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
            
            log.info("관리자: 회원 조회 완료 - id={}, role={}, provider={}, isActive={}, deletedAt={}", 
                    id, user.getRole(), user.getProvider(), user.getIsActive(), user.getDeletedAt());
            
            // 파트너 정보 조회 (관리자용이므로 삭제된 파트너도 포함)
            // role이 PARTNER인 경우 파트너 정보가 있어야 하므로 삭제된 것도 조회
            Partner partner = partnerRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId()).orElse(null);
            
            if (partner != null) {
                log.info("관리자: 파트너 정보 조회 완료 - partnerId={}, status={}, serviceAreas={}", 
                        partner.getId(), partner.getStatus(), partner.getServiceAreas());
            }
            
            log.info("관리자: 회원 상세 조회 - id={}, hasPartner={}", id, partner != null);
            String logoUrl = getLogoUrl(partner);
            
            // 파트너인 경우 시공사례 조회 (페이지네이션)
            PageResponse<ContractCaseResponse> contractCases = null;
            if (partner != null) {
                // 페이지 번호는 1부터 시작하므로 0부터 시작하는 인덱스로 변환
                Pageable pageable = PageRequest.of(casePage - 1, caseSize, Sort.by(Sort.Direction.DESC, "contractDate"));
                Page<ContractCaseResponse> casePageResult = contractService.getContractCasesByPartnerWithPagination(partner.getId(), pageable);
                
                contractCases = PageResponse.<ContractCaseResponse>builder()
                        .data(casePageResult.getContent())
                        .total(casePageResult.getTotalElements())
                        .page(casePage)
                        .pageSize(caseSize)
                        .totalPages(casePageResult.getTotalPages())
                        .hasPrevious(casePageResult.hasPrevious())
                        .hasNext(casePageResult.hasNext())
                        .build();
                        
                log.info("관리자: 시공사례 조회 완료 - partnerId={}, page={}, size={}, total={}", 
                        partner.getId(), casePage, caseSize, contractCases.getTotal());
            }
            
            UserAdminDetailResponse response = UserAdminDetailResponse.from(user, partner, logoUrl, contractCases);
            log.info("관리자: DTO 변환 완료 - id={}", id);
            return response;
        } catch (Exception e) {
            log.error("관리자: 회원 상세 조회 중 오류 - id={}, error={}", id, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 관리자용: 회원 정보 수정
     * - 파트너 신청 내역이 있는 회원만 수정 가능 (PENDING, APPROVED, REJECTED 상태 모두 가능)
     * - 파트너 상태, 업체명, 업체 소개글, 로고 이미지 수정 가능
     * - 탈퇴한 회원은 수정할 수 없음
     */
    @Transactional
    public UserAdminDetailResponse updateUser(Integer id, UserAdminUpdateRequest request) {
        // 회원 조회 (탈퇴 여부 확인을 위해 findById 사용)
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
        
        // 탈퇴한 회원인지 확인
        if (user.getDeletedAt() != null) {
            throw new IllegalArgumentException("탈퇴한 회원은 수정할 수 없습니다.");
        }
        
        // 파트너 정보 조회 (PENDING, APPROVED, REJECTED 상태 모두 포함)
        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).orElse(null);
        
        if (partner == null) {
            throw new IllegalArgumentException("파트너 신청 내역이 없습니다. 일반 회원(파트너 신청 내역이 없는 회원)은 수정할 수 없습니다.");
        }
        
        // 파트너 상태 업데이트
        if (request.getPartnerStatus() != null && !request.getPartnerStatus().trim().isEmpty()) {
            try {
                Partner.Status newStatus = Partner.Status.valueOf(request.getPartnerStatus().toUpperCase());
                Partner.Status oldStatus = partner.getStatus();
                
                if (newStatus == Partner.Status.APPROVED) {
                    partner.approve();
                    // 파트너 승인 시 User의 role을 PARTNER로 변경
                    if (oldStatus != Partner.Status.APPROVED) {
                        user.setRole(User.Role.PARTNER);
                        log.info("관리자: 파트너 승인으로 User role 변경 - userId={}, role=PARTNER, approvedAt={}", 
                                user.getId(), partner.getApprovedAt());
                    }
                } else if (newStatus == Partner.Status.REJECTED) {
                    partner.reject();
                    // 파트너 반려 시 User의 role을 USER로 변경
                    if (oldStatus == Partner.Status.APPROVED) {
                        user.setRole(User.Role.USER);
                        log.info("관리자: 파트너 반려로 User role 변경 - userId={}, role=USER", user.getId());
                    }
                } else {
                    partner.setStatus(newStatus);
                }
                log.info("관리자: 파트너 상태 변경 - id={}, status={}", partner.getId(), newStatus);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("유효하지 않은 파트너 상태입니다: " + request.getPartnerStatus());
            }
        }
        
        // 업체명 업데이트
        if (request.getCompanyName() != null && !request.getCompanyName().trim().isEmpty()) {
            partner.setCompanyName(request.getCompanyName().trim());
            log.info("관리자: 업체명 수정 - id={}, companyName={}", partner.getId(), request.getCompanyName());
        }
        
        // 업체 소개글 업데이트
        if (request.getCompanyIntroduction() != null) {
            partner.setCompanyIntroduction(request.getCompanyIntroduction());
            log.info("관리자: 업체 소개글 수정 - id={}", partner.getId());
        }
        
        // 로고 이미지 업데이트 (선택적)
        if (request.getLogoImageId() != null) {
            // -1이면 기본 이미지로 되돌림
            if (request.getLogoImageId() == -1) {
                partner.setLogoImageId(null);
                log.info("관리자: 로고 이미지를 기본 이미지로 되돌림 - partnerId={}", partner.getId());
            } else {
            // 이미지 존재 여부 및 타입 확인
            imageRepository.findByIdAndDeletedAtIsNull(request.getLogoImageId())
                    .ifPresentOrElse(
                            image -> {
                                // 이미지 타입이 LOGO인지 확인
                                if (image.getImageType() != com.solarmatch.solarmatch.domain.image.entity.Image.ImageType.LOGO) {
                                    throw new IllegalArgumentException("로고 이미지 타입이 아닙니다.");
                                }
                                // 파트너 ID 연결 (이미지에 파트너 정보 연결)
                                if (image.getPartner() == null || !image.getPartner().getId().equals(partner.getId())) {
                                    image.setPartner(partner);
                                    imageRepository.save(image);
                                    log.info("관리자: 로고 이미지에 파트너 ID 연결 - imageId={}, partnerId={}", 
                                            image.getId(), partner.getId());
                                }
                                partner.setLogoImageId(request.getLogoImageId());
                                log.info("관리자: 로고 이미지 변경 - partnerId={}, logoImageId={}", 
                                        partner.getId(), request.getLogoImageId());
                            },
                            () -> {
                                throw new IllegalArgumentException("로고 이미지를 찾을 수 없습니다.");
                            }
                    );
            }
        }
        
        // 저장 (User와 Partner 모두 저장)
        userRepository.save(user);
        partnerRepository.save(partner);
        
        log.info("관리자: 회원 정보 수정 완료 - id={}", id);
        String logoUrl = getLogoUrl(partner);
        
        // 파트너인 경우 시공사례 조회
        List<ContractCaseResponse> contractCases = null;
        if (partner != null) {
            contractCases = contractService.getContractCasesByPartner(partner.getId());
        }
        
        return UserAdminDetailResponse.from(user, partner, logoUrl, contractCases);
    }
    
    /**
     * 관리자용: 회원 탈퇴 처리
     */
    @Transactional
    public void deleteUser(Integer id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
        
        // 관리자 계정은 탈퇴 불가
        if (user.getRole() == User.Role.ADMIN) {
            throw new IllegalArgumentException("관리자 계정은 탈퇴시킬 수 없습니다.");
        }
        
        // 탈퇴 처리 (소프트 삭제)
        user.delete();
        userRepository.save(user);
        
        // 파트너 정보가 있으면 함께 삭제 처리
        partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .ifPresent(partner -> {
                    partner.delete();
                    partnerRepository.save(partner);
                    log.info("관리자: 파트너 정보도 함께 삭제 처리 - partnerId={}", partner.getId());
                });
        
        log.info("관리자: 회원 탈퇴 처리 완료 - id={}, email={}", id, user.getEmail());
    }

    /**
     * 관리자용: 회원 목록 전체 조회 (엑셀 추출용, 페이징 없음)
     * @param type 필터 타입 (USER: 일반 회원, PARTNER: 파트너)
     * @param showDeletedOnly 탈퇴 회원만 보기 여부 (true: 탈퇴 회원만, false: 전체)
     */
    public List<UserAdminListResponse> getAllUserListForExcel(String type, Boolean showDeletedOnly) {
        // showDeletedOnly가 null이면 false로 처리
        boolean isDeletedOnly = Boolean.TRUE.equals(showDeletedOnly);
        
        log.info("관리자: 회원 목록 전체 조회 (엑셀용) - type: {}, showDeletedOnly: {}, isDeletedOnly: {}", 
                type, showDeletedOnly, isDeletedOnly);
        
        List<UserAdminListResponse> resultList;
        
        if ("PARTNER".equalsIgnoreCase(type)) {
            List<Partner> partners;
            
            if (isDeletedOnly) {
                // 탈퇴한 파트너만 조회
                partners = partnerRepository.findAllDeletedPartnersOrderByCreatedAtDesc();
                log.info("관리자: 탈퇴한 파트너 목록 전체 조회 - 전체: {}개", partners.size());
            } else {
                // 파트너만 조회 (APPROVED, REJECTED 상태만, 삭제된 파트너 포함)
                // PENDING 상태는 일반 회원 목록에 표시되므로 제외
                partners = partnerRepository.findAllApprovedPartnersOrderByCreatedAtDesc();
                log.info("관리자: 파트너 목록 전체 조회 (APPROVED, REJECTED) - 전체: {}개", partners.size());
            }
            
            resultList = partners.stream()
                    .map(partner -> {
                        String logoUrl = getLogoUrl(partner);
                        return UserAdminListResponse.fromPartner(partner, logoUrl);
                    })
                    .collect(Collectors.toList());
        } else {
            List<User> users;
            
            if (isDeletedOnly) {
                // 탈퇴한 일반 회원만 조회
                users = userRepository.findAllDeletedUsersWithoutPartners();
                log.info("관리자: 탈퇴한 일반 회원 목록 전체 조회 - 전체: {}개", users.size());
            } else {
                // 일반 회원만 조회 (파트너가 없는 사용자, 삭제된 회원 포함)
                users = userRepository.findAllUsersWithoutPartnersIncludingDeleted();
                log.info("관리자: 일반 회원 목록 전체 조회 - 전체: {}개", users.size());
            }
            
            resultList = users.stream()
                    .map(user -> {
                        // 파트너 정보 조회 (PENDING 상태인 경우도 포함)
                        Partner partner = partnerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).orElse(null);
                        String partnerStatus = null;
                        if (partner != null) {
                            partnerStatus = partner.getStatus().name();
                        }
                        return UserAdminListResponse.fromUser(user, partnerStatus);
                    })
                    .collect(Collectors.toList());
        }
        
        return resultList;
    }

    /**
     * 오늘 가입 고객 통계 조회 (관리자용)
     * - 전체: 오늘 가입한 모든 회원 수 (ADMIN 제외, 탈퇴한 회원 제외)
     * - 파트너: 오늘 승인된 파트너 수
     */
    public TodayRegistrationStatsResponse getTodayRegistrationStats() {
        // 한국 시간대(Asia/Seoul) 기준으로 오늘 날짜 계산
        // EC2 인스턴스는 리전과 관계없이 기본 시간대가 UTC이므로 명시적으로 한국 시간대 사용
        java.time.ZoneId koreaZone = java.time.ZoneId.of("Asia/Seoul");
        LocalDate today = LocalDate.now(koreaZone);
        
        // 오늘 00:00:00 ~ 23:59:59.999 범위 계산 (한국 시간 기준)
        // serverTimezone=Asia/Seoul 설정으로 JDBC가 자동 변환하므로 한국 시간으로 직접 계산
        java.time.LocalDateTime startDateTime = today.atStartOfDay();
        java.time.LocalDateTime endDateTime = today.plusDays(1).atStartOfDay();
        
        log.info("오늘 가입 고객 통계 조회 - 기준 날짜 (한국 시간): {}, 범위: {} ~ {}", 
                today, startDateTime, endDateTime);
        
        // 오늘 가입한 전체 회원 수
        Long total = userRepository.countTodayRegistrations(startDateTime, endDateTime);
        
        // 오늘 승인된 파트너 수
        Long partner = partnerRepository.countTodayApprovedPartners(startDateTime, endDateTime);
        
        log.info("오늘 가입 고객 통계 조회 - 전체: {}, 파트너: {}", total, partner);
        
        return TodayRegistrationStatsResponse.builder()
                .total(total)
                .partner(partner)
                .build();
    }

    /**
     * 파트너의 로고 이미지 URL 조회 (기본 이미지 포함)
     */
    private String getLogoUrl(Partner partner) {
        if (partner == null) {
            return null;
        }
        
        // 로고 이미지 ID가 있으면 해당 이미지 URL 반환
        if (partner.getLogoImageId() != null) {
        return imageRepository.findByIdAndDeletedAtIsNull(partner.getLogoImageId())
                .map(image -> image.getUrl())
                .orElse(null);
        }
        
        // 로고 이미지 ID가 null이면 기본 이미지 URL 반환
        return awsS3Config.getDefaultLogoUrl();
    }
}


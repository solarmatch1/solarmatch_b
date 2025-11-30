package com.solarmatch.solarmatch.domain.contract.service;

import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.contract.dto.ContractDetailResponse;
import com.solarmatch.solarmatch.domain.contract.dto.ContractPublicDetailResponse;
import com.solarmatch.solarmatch.domain.contract.dto.ContractResponse;
import com.solarmatch.solarmatch.domain.contract.dto.ContractUpdateRequest;
import com.solarmatch.solarmatch.domain.contract.entity.Contract;
import com.solarmatch.solarmatch.domain.contract.entity.ContractPhoto;
import com.solarmatch.solarmatch.domain.contract.repository.ContractPhotoRepository;
import com.solarmatch.solarmatch.domain.contract.repository.ContractRepository;
import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ContractService {

    private final ContractRepository contractRepository;
    private final ContractPhotoRepository contractPhotoRepository;
    private final ImageRepository imageRepository;

    /**
     * 계약 생성 (입찰 수락 시 자동 생성)
     */
    @Transactional
    public Contract createContract(Bid bid) {
        log.info("계약 생성 요청 - bidId: {}", bid.getId());

        Quote quote = bid.getQuote();

        // 이미 계약이 존재하는지 확인
        contractRepository.findByBidIdAndIsActiveTrueAndDeletedAtIsNull(bid.getId())
                .ifPresent(contract -> {
                    throw new IllegalArgumentException("이미 계약이 존재합니다.");
                });

        // 계약 생성
        Contract contract = Contract.builder()
                .quote(quote)
                .bid(bid)
                .partner(bid.getPartner())
                .user(quote.getUser())
                .contractDate(LocalDate.now())
                .contractAmount(bid.getBidPrice())
                .solarModule(bid.getSolarModule())
                .solarModuleOrigin(bid.getSolarModuleOrigin())
                .inverter(bid.getInverter())
                .inverterOrigin(bid.getInverterOrigin())
                .structure(bid.getStructure())
                .installationReview(null)
                .build();

        contract = contractRepository.save(contract);
        log.info("계약 생성 완료 - contractId: {}", contract.getId());

        return contract;
    }

    /**
     * 계약 목록 조회 (관리자용)
     */
    public Page<ContractResponse> getContracts(Pageable pageable) {
        Page<Contract> contracts = contractRepository.findAllActiveContractsOrderByContractDateDesc(pageable);

        return contracts.map(this::toContractResponse);
    }

    /**
     * 계약 상세 조회
     */
    public ContractDetailResponse getContractDetail(Integer contractId) {
        Contract contract = contractRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(contractId)
                .orElseThrow(() -> new IllegalArgumentException("계약을 찾을 수 없습니다."));

        Quote quote = contract.getQuote();
        Bid bid = contract.getBid();

        // 견적 정보 구성
        ContractDetailResponse.QuoteInfo quoteInfo = ContractDetailResponse.QuoteInfo.builder()
                .quoteName(buildBidName(quote))
                .installationType(quote.getInstallationType().getLabel())
                .structureType(quote.getStructureType().getLabel())
                .baseAddress(quote.getBaseAddress())
                .detailAddress(quote.getDetailAddress())
                .plannedCapacity(quote.getPlannedCapacity())
                .currentCapacity(quote.getCurrentCapacity())
                .monthlyAverageUsage(quote.getMonthlyAverageUsage())
                .other(quote.getOtherRequests())
                .build();

        // 계약 정보 구성
        ContractDetailResponse.ContractInfo contractInfo = ContractDetailResponse.ContractInfo.builder()
                .contractId(contract.getId())
                .contractDate(contract.getContractDate())
                .contractAmount(contract.getContractAmount())
                .build();

        // 입찰 정보 구성 (업체 정보, 시공 자재, A/S 정보, 메모 포함)
        ContractDetailResponse.BidInfo bidInfo = ContractDetailResponse.BidInfo.builder()
                .companyName(contract.getPartner().getCompanyName())
                .bidPrice(bid.getBidPrice())
                .solarModule(contract.getSolarModule())
                .solarModuleOrigin(contract.getSolarModuleOrigin())
                .inverter(contract.getInverter())
                .inverterOrigin(contract.getInverterOrigin())
                .structure(contract.getStructure())
                .asInfo(bid.getAsInfo())
                .memo(bid.getMemo())
                .build();

        // 고객 정보 구성
        ContractDetailResponse.CustomerInfo customerInfo = ContractDetailResponse.CustomerInfo.builder()
                .name(contract.getUser().getName())
                .email(contract.getUser().getEmail())
                .phone(contract.getUser().getPhone())
                .build();

        // 시공 사진 목록 조회
        List<ContractDetailResponse.PhotoInfo> photoInfos = getContractPhotos(contractId);

        return ContractDetailResponse.builder()
                .contractInfo(contractInfo)
                .quoteInfo(quoteInfo)
                .bidInfo(bidInfo)
                .customerInfo(customerInfo)
                .installationReview(contract.getInstallationReview())
                .constructionPhotos(photoInfos)
                .createdAt(contract.getCreatedAt())
                .updatedAt(contract.getUpdatedAt())
                .build();
    }

    /**
     * 계약 상세 조회 (공개용 - 가격 정보 제외)
     */
    public ContractPublicDetailResponse getPublicContractDetail(Integer contractId) {
        Contract contract = contractRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(contractId)
                .orElseThrow(() -> new IllegalArgumentException("계약을 찾을 수 없습니다."));

        Quote quote = contract.getQuote();
        Bid bid = contract.getBid();

        // 견적 정보 구성
        ContractPublicDetailResponse.QuoteInfo quoteInfo = ContractPublicDetailResponse.QuoteInfo.builder()
                .quoteName(buildBidName(quote))
                .installationType(quote.getInstallationType().getLabel())
                .structureType(quote.getStructureType().getLabel())
                .baseAddress(quote.getBaseAddress())
                .detailAddress(quote.getDetailAddress())
                .plannedCapacity(quote.getPlannedCapacity())
                .currentCapacity(quote.getCurrentCapacity())
                .monthlyAverageUsage(quote.getMonthlyAverageUsage())
                .other(quote.getOtherRequests())
                .build();

        // 계약 정보 구성 (가격 정보 제외)
        ContractPublicDetailResponse.ContractInfo contractInfo = ContractPublicDetailResponse.ContractInfo.builder()
                .contractId(contract.getId())
                .contractDate(contract.getContractDate())
                .build();

        // 입찰 정보 구성 (가격 정보 제외)
        ContractPublicDetailResponse.BidInfo bidInfo = ContractPublicDetailResponse.BidInfo.builder()
                .companyName(contract.getPartner().getCompanyName())
                .solarModule(contract.getSolarModule())
                .solarModuleOrigin(contract.getSolarModuleOrigin())
                .inverter(contract.getInverter())
                .inverterOrigin(contract.getInverterOrigin())
                .structure(contract.getStructure())
                .asInfo(bid.getAsInfo())
                .memo(bid.getMemo())
                .build();

        // 시공 사진 목록 조회
        List<ContractPublicDetailResponse.PhotoInfo> photoInfos = getPublicContractPhotos(contractId);

        return ContractPublicDetailResponse.builder()
                .contractInfo(contractInfo)
                .quoteInfo(quoteInfo)
                .bidInfo(bidInfo)
                .installationReview(contract.getInstallationReview())
                .constructionPhotos(photoInfos)
                .createdAt(contract.getCreatedAt())
                .updatedAt(contract.getUpdatedAt())
                .build();
    }

    /**
     * 계약 시공 사진 목록 조회 (공개용)
     */
    private List<ContractPublicDetailResponse.PhotoInfo> getPublicContractPhotos(Integer contractId) {
        // 활성화된 사진만 조회 (is_active = true AND deleted_at IS NULL)
        List<ContractPhoto> contractPhotos = contractPhotoRepository
                .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contractId);

        List<ContractPublicDetailResponse.PhotoInfo> photoInfos = new ArrayList<>();
        for (int i = 0; i < contractPhotos.size(); i++) {
            ContractPhoto photo = contractPhotos.get(i);
            // 활성화된 사진 중 첫 번째 사진(created_at이 가장 빠른 사진)이 대표 사진
            boolean isRepresentative = i == 0;
            
            photoInfos.add(ContractPublicDetailResponse.PhotoInfo.builder()
                    .contractPhotoId(photo.getId())
                    .imageId(photo.getImage().getId())
                    .imageUrl(photo.getImage().getUrl())
                    .isRepresentative(isRepresentative)
                    .build());
        }
        return photoInfos;
    }

    /**
     * 계약 수정 (관리자용 - 시공 자재, 설치 후기, 시공 사진 수정 가능)
     */
    @Transactional
    public ContractDetailResponse updateContract(Integer contractId, ContractUpdateRequest request) {
        log.info("계약 수정 요청 - contractId: {}", contractId);

        Contract contract = contractRepository.findByIdAndIsActiveTrueAndDeletedAtIsNull(contractId)
                .orElseThrow(() -> new IllegalArgumentException("계약을 찾을 수 없습니다."));

        // 시공 자재 수정
        if (request.getSolarModule() != null) {
            contract.setSolarModule(request.getSolarModule());
        }
        if (request.getSolarModuleOrigin() != null) {
            contract.setSolarModuleOrigin(request.getSolarModuleOrigin());
        }
        if (request.getInverter() != null) {
            contract.setInverter(request.getInverter());
        }
        if (request.getInverterOrigin() != null) {
            contract.setInverterOrigin(request.getInverterOrigin());
        }
        if (request.getStructure() != null) {
            contract.setStructure(request.getStructure());
        }

        // 설치 후기 수정
        if (request.getInstallationReview() != null) {
            contract.setInstallationReview(request.getInstallationReview());
        }

        contract = contractRepository.save(contract);

        // 시공 사진 삭제 (imageId로 삭제)
        if (request.getDeletePhotoIds() != null && !request.getDeletePhotoIds().isEmpty()) {
            for (Integer imageId : request.getDeletePhotoIds()) {
                contractPhotoRepository.findByContractIdAndImageIdAndIsActiveTrueAndDeletedAtIsNull(contractId, imageId)
                        .ifPresent(photo -> {
                            photo.delete();
                            contractPhotoRepository.save(photo);
                            log.info("시공 사진 삭제 - contractPhotoId: {}, imageId: {}", 
                                    photo.getId(), photo.getImage().getId());
                        });
            }
            // 삭제 후 즉시 DB에 반영 (같은 트랜잭션 내 조회 시 반영되도록)
            contractPhotoRepository.flush();
        }

        // 시공 사진 추가 (첫 번째로 추가된 사진이 자동으로 대표 사진)
        if (request.getAddPhotoImageIds() != null && !request.getAddPhotoImageIds().isEmpty()) {
            for (Integer imageId : request.getAddPhotoImageIds()) {
                // 이미지 존재 확인
                Image image = imageRepository.findByIdAndDeletedAtIsNull(imageId)
                        .orElseThrow(() -> new IllegalArgumentException("이미지를 찾을 수 없습니다: " + imageId));

                // 중복 체크
                contractPhotoRepository.findByContractIdAndImageIdAndIsActiveTrueAndDeletedAtIsNull(
                                contractId, imageId)
                        .ifPresent(photo -> {
                            throw new IllegalArgumentException("이미 추가된 사진입니다: " + imageId);
                        });

                // 새 사진 추가 (created_at 기준으로 첫 번째 사진이 대표 사진)
                ContractPhoto contractPhoto = ContractPhoto.builder()
                        .contract(contract)
                        .image(image)
                        .build();

                contractPhotoRepository.save(contractPhoto);
                log.info("시공 사진 추가 - contractPhotoId: {}, imageId: {}", 
                        contractPhoto.getId(), imageId);
            }
        }

        log.info("계약 수정 완료 - contractId: {}", contractId);

        return getContractDetail(contractId);
    }


    /**
     * 공개 시공사례 목록 조회 (모든 파트너, 페이지네이션)
     */
    public Page<ContractCaseResponse> getPublicContractCases(Pageable pageable) {
        Page<Contract> contracts = contractRepository.findAllActiveContractsOrderByContractDateDesc(pageable);

        return contracts.map(contract -> {
            // 대표 사진 조회 (활성화된 사진 중 created_at이 가장 빠른 첫 번째 사진)
            String representativePhotoUrl = contractPhotoRepository
                    .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contract.getId())
                    .stream()
                    .findFirst()
                    .map(photo -> photo.getImage().getUrl())
                    .orElse(null);

            Quote quote = contract.getQuote();

            return ContractCaseResponse.builder()
                    .contractId(contract.getId())
                    .title(buildBidName(quote))
                    .baseAddress(quote.getBaseAddress())
                    .detailAddress(quote.getDetailAddress())
                    .plannedCapacity(quote.getPlannedCapacity())
                    .representativePhotoUrl(representativePhotoUrl)
                    .build();
        });
    }

    /**
     * 파트너별 계약 목록 조회 (시공 사례용 - 페이지네이션)
     */
    public Page<ContractCaseResponse> getContractCasesByPartnerWithPagination(Integer partnerId, Pageable pageable) {
        Page<Contract> contracts = contractRepository.findByPartnerIdAndIsActiveTrueAndDeletedAtIsNull(partnerId, pageable);

        return contracts.map(contract -> {
            // 대표 사진 조회 (활성화된 사진 중 created_at이 가장 빠른 첫 번째 사진)
            String representativePhotoUrl = contractPhotoRepository
                    .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contract.getId())
                    .stream()
                    .findFirst()
                    .map(photo -> photo.getImage().getUrl())
                    .orElse(null);

            Quote quote = contract.getQuote();

            return ContractCaseResponse.builder()
                    .contractId(contract.getId())
                    .title(buildBidName(quote))
                    .baseAddress(quote.getBaseAddress())
                    .detailAddress(quote.getDetailAddress())
                    .plannedCapacity(quote.getPlannedCapacity())
                    .representativePhotoUrl(representativePhotoUrl)
                    .build();
        });
    }

    /**
     * 파트너별 계약 목록 조회 (시공 사례용 - 전체 조회, 하위 호환성 유지)
     */
    public List<ContractCaseResponse> getContractCasesByPartner(Integer partnerId) {
        List<Contract> contracts = contractRepository.findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByContractDateDesc(partnerId);

        return contracts.stream()
                .map(contract -> {
                    // 대표 사진 조회 (활성화된 사진 중 created_at이 가장 빠른 첫 번째 사진)
                    String representativePhotoUrl = contractPhotoRepository
                            .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contract.getId())
                            .stream()
                            .findFirst()
                            .map(photo -> photo.getImage().getUrl())
                            .orElse(null);

                    Quote quote = contract.getQuote();

                    return ContractCaseResponse.builder()
                            .contractId(contract.getId())
                            .title(buildBidName(quote))
                            .baseAddress(quote.getBaseAddress())
                            .detailAddress(quote.getDetailAddress())
                            .plannedCapacity(quote.getPlannedCapacity())
                            .representativePhotoUrl(representativePhotoUrl)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 파트너별 최신 계약 목록 조회 (시공 사례용 - 최신 N개)
     */
    public List<ContractCaseResponse> getRecentContractCasesByPartner(Integer partnerId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "contractDate"));
        Page<Contract> contracts = contractRepository.findByPartnerIdAndIsActiveTrueAndDeletedAtIsNull(partnerId, pageable);

        return contracts.getContent().stream()
                .map(contract -> {
                    // 대표 사진 조회 (활성화된 사진 중 created_at이 가장 빠른 첫 번째 사진)
                    String representativePhotoUrl = contractPhotoRepository
                            .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contract.getId())
                            .stream()
                            .findFirst()
                            .map(photo -> photo.getImage().getUrl())
                            .orElse(null);

                    Quote quote = contract.getQuote();

                    return ContractCaseResponse.builder()
                            .contractId(contract.getId())
                            .title(buildBidName(quote))
                            .baseAddress(quote.getBaseAddress())
                            .detailAddress(quote.getDetailAddress())
                            .plannedCapacity(quote.getPlannedCapacity())
                            .representativePhotoUrl(representativePhotoUrl)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * Contract를 ContractResponse로 변환
     */
    private ContractResponse toContractResponse(Contract contract) {
        Quote quote = contract.getQuote();

        return ContractResponse.builder()
                .id(contract.getId())
                .quoteId(quote.getId())
                .bidId(contract.getBid().getId())
                .contractName(buildBidName(quote))
                .structureType(quote.getStructureType().getLabel())
                .installationType(quote.getInstallationType().getLabel())
                .companyName(contract.getPartner().getCompanyName())
                .contractDate(contract.getContractDate())
                .contractAmount(contract.getContractAmount())
                .build();
    }

    /**
     * 입찰명 생성 (구분)
     * 형식: ${baseAddress} ${structureTypeLabel} ${plannedCapacity}kw
     */
    private String buildBidName(Quote quote) {
        return String.format("%s %s %skw",
                quote.getBaseAddress(),
                quote.getStructureType().getLabel(),
                quote.getPlannedCapacity());
    }

    /**
     * 계약 시공 사진 목록 조회 (활성화된 사진 중 생성일순, 첫 번째 사진이 대표 사진)
     */
    private List<ContractDetailResponse.PhotoInfo> getContractPhotos(Integer contractId) {
        // 활성화된 사진만 조회 (is_active = true AND deleted_at IS NULL)
        List<ContractPhoto> contractPhotos = contractPhotoRepository
                .findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(contractId);

        List<ContractDetailResponse.PhotoInfo> photoInfos = new ArrayList<>();
        for (int i = 0; i < contractPhotos.size(); i++) {
            ContractPhoto photo = contractPhotos.get(i);
            // 활성화된 사진 중 첫 번째 사진(created_at이 가장 빠른 사진)이 대표 사진
            boolean isRepresentative = i == 0;
            
            photoInfos.add(ContractDetailResponse.PhotoInfo.builder()
                    .contractPhotoId(photo.getId())
                    .imageId(photo.getImage().getId())
                    .imageUrl(photo.getImage().getUrl())
                    .isRepresentative(isRepresentative)
                    .build());
        }
        return photoInfos;
    }
}


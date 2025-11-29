package com.solarmatch.solarmatch.domain.contract.repository;

import com.solarmatch.solarmatch.domain.contract.entity.Contract;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Integer> {

    /**
     * 삭제되지 않은 활성 계약 조회
     */
    Optional<Contract> findByIdAndIsActiveTrueAndDeletedAtIsNull(Integer id);

    /**
     * 견적별 계약 조회
     */
    Optional<Contract> findByQuoteIdAndIsActiveTrueAndDeletedAtIsNull(Integer quoteId);

    /**
     * 입찰별 계약 조회
     */
    Optional<Contract> findByBidIdAndIsActiveTrueAndDeletedAtIsNull(Integer bidId);

    /**
     * 파트너별 계약 목록 조회 (페이지네이션, 정렬 포함)
     */
    Page<Contract> findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByContractDateDesc(
            Integer partnerId, Pageable pageable);

    /**
     * 파트너별 계약 목록 조회 (페이지네이션, 정렬은 Pageable로 지정)
     */
    Page<Contract> findByPartnerIdAndIsActiveTrueAndDeletedAtIsNull(
            Integer partnerId, Pageable pageable);

    /**
     * 고객(유저)별 계약 목록 조회
     */
    Page<Contract> findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByContractDateDesc(
            Integer userId, Pageable pageable);

    /**
     * 파트너별 계약 목록 조회 (전체) - 계약일순 정렬
     */
    List<Contract> findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByContractDateDesc(Integer partnerId);

    /**
     * 고객(유저)별 계약 목록 조회 (전체)
     */
    List<Contract> findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByContractDateDesc(Integer userId);

    /**
     * 계약일 범위로 계약 목록 조회
     */
    @Query("SELECT c FROM Contract c WHERE c.isActive = true AND c.deletedAt IS NULL " +
           "AND c.contractDate >= :startDate AND c.contractDate <= :endDate " +
           "ORDER BY c.contractDate DESC")
    Page<Contract> findByContractDateBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    /**
     * 파트너별 계약 개수 조회
     */
    @Query("SELECT COUNT(c) FROM Contract c WHERE c.partner.id = :partnerId AND c.isActive = true AND c.deletedAt IS NULL")
    long countByPartnerId(@Param("partnerId") Integer partnerId);

    /**
     * 모든 활성 계약 목록 조회 (관리자용)
     */
    @Query("SELECT c FROM Contract c WHERE c.isActive = true AND c.deletedAt IS NULL ORDER BY c.contractDate DESC")
    Page<Contract> findAllActiveContractsOrderByContractDateDesc(Pageable pageable);
}


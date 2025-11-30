package com.solarmatch.solarmatch.domain.quote.repository;

import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuoteRepository extends JpaRepository<Quote, Integer> {

    /**
     * 삭제되지 않은 활성 견적 조회
     */
    Optional<Quote> findByIdAndIsActiveTrueAndDeletedAtIsNull(Integer id);

    /**
     * 사용자별 견적 목록 조회 (활성화되고 삭제되지 않은 것만)
     */
    Page<Quote> findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(Integer userId, Pageable pageable);

    /**
     * 설치 방식별 견적 목록 조회
     */
    Page<Quote> findByInstallationTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
            Quote.InstallationType installationType, Pageable pageable);

    /**
     * 구조 타입별 견적 목록 조회
     */
    Page<Quote> findByStructureTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
            Quote.StructureType structureType, Pageable pageable);

    /**
     * 설치 방식과 구조 타입으로 견적 목록 조회
     */
    Page<Quote> findByInstallationTypeAndStructureTypeAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
            Quote.InstallationType installationType,
            Quote.StructureType structureType,
            Pageable pageable);

    /**
     * 사용자별 견적 목록 조회 (내 신청)
     */
    Page<Quote> findByUserIdAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(Integer userId, Pageable pageable);

    /**
     * 마감되지 않은 견적 목록 조회
     */
    @Query("SELECT q FROM Quote q WHERE q.isActive = true AND q.deletedAt IS NULL AND q.deadlineDate > :now ORDER BY q.bidStartDate DESC")
    Page<Quote> findActiveQuotes(@Param("now") LocalDateTime now, Pageable pageable);

    /**
     * 마감된 견적 목록 조회
     */
    @Query("SELECT q FROM Quote q WHERE q.isActive = true AND q.deletedAt IS NULL AND q.deadlineDate <= :now ORDER BY q.bidStartDate DESC")
    Page<Quote> findExpiredQuotes(@Param("now") LocalDateTime now, Pageable pageable);

    /**
     * 상태별 견적 목록 조회
     */
    Page<Quote> findByStatusAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
            Quote.Status status, Pageable pageable);

    /**
     * 파트너가 입찰한 견적 목록 조회 (ID 목록으로)
     */
    @Query("SELECT q FROM Quote q WHERE q.id IN :quoteIds AND q.isActive = true AND q.deletedAt IS NULL ORDER BY q.bidStartDate DESC")
    Page<Quote> findByIdInAndIsActiveTrueAndDeletedAtIsNullOrderByBidStartDateDesc(
            @Param("quoteIds") List<Integer> quoteIds, Pageable pageable);

    /**
     * 활성화되고 삭제되지 않은 모든 견적 조회
     */
    @Query("SELECT q FROM Quote q WHERE q.isActive = true AND q.deletedAt IS NULL ORDER BY q.bidStartDate DESC")
    Page<Quote> findAllActiveQuotesOrderByBidStartDateDesc(Pageable pageable);

    /**
     * 상태, 설치 방식, 구조 타입으로 견적 목록 조회 (동적 필터링)
     */
    @Query("SELECT q FROM Quote q WHERE q.isActive = true AND q.deletedAt IS NULL " +
           "AND (:status IS NULL OR q.status = :status) " +
           "AND (:installationType IS NULL OR q.installationType = :installationType) " +
           "AND (:structureType IS NULL OR q.structureType = :structureType) " +
           "ORDER BY q.bidStartDate DESC")
    Page<Quote> findQuotesWithFilters(
            @Param("status") Quote.Status status,
            @Param("installationType") Quote.InstallationType installationType,
            @Param("structureType") Quote.StructureType structureType,
            Pageable pageable);

    /**
     * 사용자 ID, 상태, 설치 방식, 구조 타입으로 견적 목록 조회 (동적 필터링 - 내 신청용)
     */
    @Query("SELECT q FROM Quote q WHERE q.isActive = true AND q.deletedAt IS NULL " +
           "AND q.user.id = :userId " +
           "AND (:status IS NULL OR q.status = :status) " +
           "AND (:installationType IS NULL OR q.installationType = :installationType) " +
           "AND (:structureType IS NULL OR q.structureType = :structureType) " +
           "ORDER BY q.bidStartDate DESC")
    Page<Quote> findQuotesByUserIdWithFilters(
            @Param("userId") Integer userId,
            @Param("status") Quote.Status status,
            @Param("installationType") Quote.InstallationType installationType,
            @Param("structureType") Quote.StructureType structureType,
            Pageable pageable);

    /**
     * 파트너가 입찰한 견적 ID 목록으로 필터링된 견적 조회 (동적 필터링 - 내 입찰용)
     */
    @Query("SELECT q FROM Quote q WHERE q.id IN :quoteIds AND q.isActive = true AND q.deletedAt IS NULL " +
           "AND (:status IS NULL OR q.status = :status) " +
           "AND (:installationType IS NULL OR q.installationType = :installationType) " +
           "AND (:structureType IS NULL OR q.structureType = :structureType) " +
           "ORDER BY q.bidStartDate DESC")
    Page<Quote> findQuotesByIdsWithFilters(
            @Param("quoteIds") List<Integer> quoteIds,
            @Param("status") Quote.Status status,
            @Param("installationType") Quote.InstallationType installationType,
            @Param("structureType") Quote.StructureType structureType,
            Pageable pageable);

    /**
     * 사용자가 등록한 견적 개수 조회 (활성화되고 삭제되지 않은 것만)
     */
    @Query("SELECT COUNT(q) FROM Quote q WHERE q.user.id = :userId AND q.isActive = true AND q.deletedAt IS NULL")
    long countByUser_IdAndIsActiveTrueAndDeletedAtIsNull(@Param("userId") Integer userId);
}


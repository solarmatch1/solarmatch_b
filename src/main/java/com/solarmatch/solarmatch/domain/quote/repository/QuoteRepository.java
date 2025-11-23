package com.solarmatch.solarmatch.domain.quote.repository;

import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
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
}


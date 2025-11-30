package com.solarmatch.solarmatch.domain.quote.repository;

import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BidRepository extends JpaRepository<Bid, Integer> {

    /**
     * 삭제되지 않은 활성 입찰 조회
     */
    Optional<Bid> findByIdAndIsActiveTrueAndDeletedAtIsNull(Integer id);

    /**
     * 견적별 입찰 목록 조회
     */
    List<Bid> findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(Integer quoteId);

    /**
     * 견적별 입찰 목록 조회 (페이지네이션)
     */
    Page<Bid> findByQuoteIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(Integer quoteId, Pageable pageable);

    /**
     * 파트너별 입찰 목록 조회
     */
    List<Bid> findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(Integer partnerId);

    /**
     * 견적과 파트너로 입찰 조회 (중복 체크용)
     */
    Optional<Bid> findByQuoteIdAndPartnerIdAndIsActiveTrueAndDeletedAtIsNull(Integer quoteId, Integer partnerId);

    /**
     * 견적과 파트너로 활성 입찰 조회 (취소되지 않은 입찰만, hasMyBid 확인용)
     */
    @Query("SELECT b FROM Bid b WHERE b.quote.id = :quoteId AND b.partner.id = :partnerId " +
           "AND b.isActive = true AND b.deletedAt IS NULL AND b.status != 'CANCELED'")
    Optional<Bid> findActiveBidByQuoteIdAndPartnerId(
            @Param("quoteId") Integer quoteId,
            @Param("partnerId") Integer partnerId);

    /**
     * 견적별 입찰 개수 조회
     */
    @Query("SELECT COUNT(b) FROM Bid b WHERE b.quote.id = :quoteId AND b.isActive = true AND b.deletedAt IS NULL")
    long countByQuoteId(@Param("quoteId") Integer quoteId);

    /**
     * 파트너가 입찰한 견적 ID 목록 조회
     */
    @Query("SELECT DISTINCT b.quote.id FROM Bid b WHERE b.partner.id = :partnerId AND b.isActive = true AND b.deletedAt IS NULL")
    List<Integer> findQuoteIdsByPartnerId(@Param("partnerId") Integer partnerId);

    /**
     * 특정 날짜 범위 내 파트너의 입찰 개수 조회 (하루 최대 5개 제한용)
     */
    @Query("SELECT COUNT(b) FROM Bid b WHERE b.partner.id = :partnerId " +
           "AND b.isActive = true AND b.deletedAt IS NULL " +
           "AND b.createdAt >= :startDate AND b.createdAt < :endDate")
    long countByPartnerIdAndCreatedAtBetween(
            @Param("partnerId") Integer partnerId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * 일간 입찰 건수 통계 (날짜별 그룹화)
     * 한국 시간대(Asia/Seoul) 기준으로 날짜 비교
     */
    @Query(value = "SELECT CAST(DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) AS DATE) as date, COUNT(b.id) as count " +
           "FROM bids b " +
           "WHERE b.is_active = 1 AND b.deleted_at IS NULL " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) >= :startDate " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) <= :endDate " +
           "GROUP BY DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) " +
           "ORDER BY DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) ASC", nativeQuery = true)
    List<Object[]> countDailyBids(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /**
     * 주간 입찰 건수 통계 (주별 그룹화)
     * 한국 시간대(Asia/Seoul) 기준으로 날짜 비교
     */
    @Query(value = "SELECT YEARWEEK(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), 1) as week, COUNT(b.id) as count " +
           "FROM bids b " +
           "WHERE b.is_active = 1 AND b.deleted_at IS NULL " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) >= :startDate " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) <= :endDate " +
           "GROUP BY YEARWEEK(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), 1) " +
           "ORDER BY YEARWEEK(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), 1) ASC", nativeQuery = true)
    List<Object[]> countWeeklyBids(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /**
     * 월간 입찰 건수 통계 (월별 그룹화)
     * 한국 시간대(Asia/Seoul) 기준으로 날짜 비교
     */
    @Query(value = "SELECT DATE_FORMAT(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), '%Y-%m') as month, COUNT(b.id) as count " +
           "FROM bids b " +
           "WHERE b.is_active = 1 AND b.deleted_at IS NULL " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) >= :startDate " +
           "AND DATE(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul')) <= :endDate " +
           "GROUP BY DATE_FORMAT(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), '%Y-%m') " +
           "ORDER BY DATE_FORMAT(CONVERT_TZ(b.created_at, 'UTC', 'Asia/Seoul'), '%Y-%m') ASC", nativeQuery = true)
    List<Object[]> countMonthlyBids(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}


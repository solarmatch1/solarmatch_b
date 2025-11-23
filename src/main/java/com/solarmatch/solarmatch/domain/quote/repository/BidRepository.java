package com.solarmatch.solarmatch.domain.quote.repository;

import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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
     * 파트너별 입찰 목록 조회
     */
    List<Bid> findByPartnerIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtDesc(Integer partnerId);

    /**
     * 견적과 파트너로 입찰 조회 (중복 체크용)
     */
    Optional<Bid> findByQuoteIdAndPartnerIdAndIsActiveTrueAndDeletedAtIsNull(Integer quoteId, Integer partnerId);

    /**
     * 견적별 입찰 개수 조회
     */
    @Query("SELECT COUNT(b) FROM Bid b WHERE b.quote.id = :quoteId AND b.isActive = true AND b.deletedAt IS NULL")
    long countByQuoteId(@Param("quoteId") Integer quoteId);
}


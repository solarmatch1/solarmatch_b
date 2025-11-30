package com.solarmatch.solarmatch.domain.partner.repository;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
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
public interface PartnerRepository extends JpaRepository<Partner, Integer> {

    /**
     * 삭제되지 않은 파트너 목록 조회 (관리자용 - 페이지네이션)
     */
    Page<Partner> findAllByDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 모든 파트너 목록 조회 (관리자용 - 페이지네이션, 삭제된 파트너 포함)
     * User 정보를 함께 로드하여 N+1 문제 방지
     * @deprecated PENDING 상태 파트너는 일반 회원 목록에 표시되므로, APPROVED 상태만 조회하는 메서드를 사용하세요
     */
    @Deprecated
    @Query(value = "SELECT DISTINCT p FROM Partner p JOIN FETCH p.user ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(DISTINCT p) FROM Partner p")
    Page<Partner> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 승인/반려된 파트너 목록 조회 (관리자용 - 페이지네이션, 삭제된 파트너 포함)
     * User 정보를 함께 로드하여 N+1 문제 방지
     * PENDING 상태는 일반 회원 목록에 표시되므로 제외
     * APPROVED와 REJECTED 상태만 조회
     */
    @Query(value = "SELECT DISTINCT p FROM Partner p JOIN FETCH p.user WHERE p.status IN ('APPROVED', 'REJECTED') ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(DISTINCT p) FROM Partner p WHERE p.status IN ('APPROVED', 'REJECTED')")
    Page<Partner> findAllApprovedPartnersOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 상태별 파트너 목록 조회 (관리자용 - 페이지네이션)
     */
    Page<Partner> findAllByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(Partner.Status status, Pageable pageable);

    /**
     * 사용자별 파트너 신청 조회
     */
    Optional<Partner> findByUserIdAndDeletedAtIsNull(Integer userId);

    /**
     * 사용자별 파트너 신청 목록 조회
     */
    List<Partner> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Integer userId);

    /**
     * 사용자별 파트너 조회 (삭제된 파트너 포함, 관리자용)
     */
    List<Partner> findByUserId(Integer userId);

    /**
     * 사용자별 파트너 조회 (삭제된 파트너 포함, 관리자용 - 최신순 첫 번째)
     */
    @Query("SELECT p FROM Partner p WHERE p.user.id = :userId ORDER BY p.createdAt DESC")
    Optional<Partner> findFirstByUserIdOrderByCreatedAtDesc(Integer userId);

    /**
     * 삭제되지 않은 파트너 상세 조회
     */
    Optional<Partner> findByIdAndDeletedAtIsNull(Integer id);

    /**
     * 승인된 파트너 목록 조회 (사용자용)
     */
    Page<Partner> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(Partner.Status status, Pageable pageable);

    /**
     * 탈퇴한 파트너만 조회 (관리자용 - 페이지네이션)
     * User 정보를 함께 로드하여 N+1 문제 방지
     * User의 isActive = false인 파트너만 조회 (실제 탈퇴 회원)
     */
    @Query(value = "SELECT DISTINCT p FROM Partner p JOIN FETCH p.user WHERE p.user.isActive = false ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(DISTINCT p) FROM Partner p WHERE p.user.isActive = false")
    Page<Partner> findAllByDeletedAtIsNotNullOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 모든 파트너 목록 조회 (관리자용 - 전체 조회, 삭제된 파트너 포함, 엑셀용)
     * User 정보를 함께 로드하여 N+1 문제 방지
     * @deprecated PENDING 상태 파트너는 일반 회원 목록에 표시되므로, APPROVED 상태만 조회하는 메서드를 사용하세요
     */
    @Deprecated
    @Query("SELECT DISTINCT p FROM Partner p JOIN FETCH p.user ORDER BY p.createdAt DESC")
    List<Partner> findAllPartnersOrderByCreatedAtDesc();

    /**
     * 승인/반려된 파트너 목록 조회 (관리자용 - 전체 조회, 삭제된 파트너 포함, 엑셀용)
     * User 정보를 함께 로드하여 N+1 문제 방지
     * PENDING 상태는 일반 회원 목록에 표시되므로 제외
     * APPROVED와 REJECTED 상태만 조회
     */
    @Query("SELECT DISTINCT p FROM Partner p JOIN FETCH p.user WHERE p.status IN ('APPROVED', 'REJECTED') ORDER BY p.createdAt DESC")
    List<Partner> findAllApprovedPartnersOrderByCreatedAtDesc();

    /**
     * 탈퇴한 파트너만 조회 (관리자용 - 전체 조회, 엑셀용)
     * User 정보를 함께 로드하여 N+1 문제 방지
     */
    @Query("SELECT DISTINCT p FROM Partner p JOIN FETCH p.user WHERE p.user.isActive = false ORDER BY p.createdAt DESC")
    List<Partner> findAllDeletedPartnersOrderByCreatedAtDesc();

    /**
     * 오늘 승인된 파트너 수 조회 (관리자용)
     * 삭제되지 않은 파트너만, APPROVED 상태만
     * 한국 시간대(Asia/Seoul) 기준으로 날짜 비교
     * 날짜 범위로 비교 (00:00:00 ~ 23:59:59)
     */
    @Query(value = "SELECT COUNT(*) FROM partners p " +
           "WHERE p.deleted_at IS NULL " +
           "AND p.status = 'APPROVED' " +
           "AND p.approved_at IS NOT NULL " +
           "AND p.approved_at >= :startDateTime " +
           "AND p.approved_at < :endDateTime",
           nativeQuery = true)
    Long countTodayApprovedPartners(
            @Param("startDateTime") java.time.LocalDateTime startDateTime,
            @Param("endDateTime") java.time.LocalDateTime endDateTime);
}


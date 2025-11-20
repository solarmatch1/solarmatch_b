package com.solarmatch.solarmatch.domain.partner.repository;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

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
     */
    @Query(value = "SELECT DISTINCT p FROM Partner p JOIN FETCH p.user ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(DISTINCT p) FROM Partner p")
    Page<Partner> findAllByOrderByCreatedAtDesc(Pageable pageable);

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
     */
    @Query("SELECT DISTINCT p FROM Partner p JOIN FETCH p.user ORDER BY p.createdAt DESC")
    List<Partner> findAllPartnersOrderByCreatedAtDesc();

    /**
     * 탈퇴한 파트너만 조회 (관리자용 - 전체 조회, 엑셀용)
     * User 정보를 함께 로드하여 N+1 문제 방지
     */
    @Query("SELECT DISTINCT p FROM Partner p JOIN FETCH p.user WHERE p.user.isActive = false ORDER BY p.createdAt DESC")
    List<Partner> findAllDeletedPartnersOrderByCreatedAtDesc();
}


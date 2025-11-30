package com.solarmatch.solarmatch.domain.auth.repository;

import com.solarmatch.solarmatch.domain.auth.entity.User;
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
public interface UserRepository extends JpaRepository<User, Integer> {
    
    Optional<User> findByEmail(String email);
    
    List<User> findByPhone(String phone);
    
    Optional<User> findBySocialIdAndProvider(String socialId, User.Provider provider);
    
    boolean existsByEmail(String email);
    
    Optional<User> findByEmailAndDeletedAtIsNull(String email);
    
    // 이름과 전화번호로 조회 (여러 개 가능 - 카카오/로컬)
    List<User> findByNameAndPhone(String name, String phone);

    /**
     * 삭제되지 않은 사용자 목록 조회 (관리자용 - 페이지네이션)
     */
    Page<User> findAllByDeletedAtIsNullAndRoleOrderByCreatedAtDesc(User.Role role, Pageable pageable);

    /**
     * 삭제되지 않은 사용자 목록 조회 (관리자용 - 페이지네이션, ADMIN 제외)
     */
    Page<User> findAllByDeletedAtIsNullAndRoleNotOrderByCreatedAtDesc(User.Role role, Pageable pageable);

    /**
     * 삭제되지 않은 사용자 상세 조회
     */
    Optional<User> findByIdAndDeletedAtIsNull(Integer id);

    /**
     * 파트너가 있는 사용자 목록 조회 (관리자용 - 페이지네이션)
     */
    @Query("SELECT DISTINCT u FROM User u " +
           "INNER JOIN Partner p ON u.id = p.user.id " +
           "WHERE u.deletedAt IS NULL AND p.deletedAt IS NULL " +
           "ORDER BY u.createdAt DESC")
    Page<User> findUsersWithPartners(Pageable pageable);

    /**
     * 파트너가 없는 사용자 목록 조회 (관리자용 - 페이지네이션)
     */
    @Query("SELECT u FROM User u " +
           "WHERE u.deletedAt IS NULL " +
           "AND u.role != 'ADMIN' " +
           "AND NOT EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL) " +
           "ORDER BY u.createdAt DESC")
    Page<User> findUsersWithoutPartners(Pageable pageable);

    /**
     * 파트너가 없거나 파트너 상태가 PENDING인 사용자 목록 조회 (관리자용 - 페이지네이션, 삭제된 회원 포함)
     * 파트너가 APPROVED 상태인 경우는 제외 (PARTNER 목록에 표시됨)
     * role이 PARTNER인 사용자는 제외 (PARTNER 목록에 표시됨)
     */
    @Query("SELECT u FROM User u " +
           "WHERE u.role != 'ADMIN' " +
           "AND u.role != 'PARTNER' " +
           "AND (NOT EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL) " +
           "     OR EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL AND p.status = 'PENDING')) " +
           "ORDER BY u.createdAt DESC")
    Page<User> findUsersWithoutPartnersIncludingDeleted(Pageable pageable);

    /**
     * 탈퇴한 일반 회원만 조회 (관리자용 - 페이지네이션)
     * 파트너가 없거나 파트너 상태가 PENDING인 사용자 중에서 탈퇴한 회원만 조회 (isActive = false)
     * role이 PARTNER인 사용자는 제외 (PARTNER 목록에 표시됨)
     */
    @Query("SELECT u FROM User u " +
           "WHERE u.role != 'ADMIN' " +
           "AND u.role != 'PARTNER' " +
           "AND u.isActive = false " +
           "AND (NOT EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL) " +
           "     OR EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL AND p.status = 'PENDING')) " +
           "ORDER BY u.createdAt DESC")
    Page<User> findDeletedUsersWithoutPartners(Pageable pageable);

    /**
     * 파트너가 없거나 파트너 상태가 PENDING인 사용자 목록 조회 (관리자용 - 전체 조회, 삭제된 회원 포함, 엑셀용)
     * role이 PARTNER인 사용자는 제외 (PARTNER 목록에 표시됨)
     */
    @Query("SELECT u FROM User u " +
           "WHERE u.role != 'ADMIN' " +
           "AND u.role != 'PARTNER' " +
           "AND (NOT EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL) " +
           "     OR EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL AND p.status = 'PENDING')) " +
           "ORDER BY u.createdAt DESC")
    List<User> findAllUsersWithoutPartnersIncludingDeleted();

    /**
     * 탈퇴한 일반 회원만 조회 (관리자용 - 전체 조회, 엑셀용)
     * role이 PARTNER인 사용자는 제외 (PARTNER 목록에 표시됨)
     */
    @Query("SELECT u FROM User u " +
           "WHERE u.role != 'ADMIN' " +
           "AND u.role != 'PARTNER' " +
           "AND u.isActive = false " +
           "AND (NOT EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL) " +
           "     OR EXISTS (SELECT 1 FROM Partner p WHERE p.user.id = u.id AND p.deletedAt IS NULL AND p.status = 'PENDING')) " +
           "ORDER BY u.createdAt DESC")
    List<User> findAllDeletedUsersWithoutPartners();

    /**
     * 오늘 가입한 전체 회원 수 조회 (관리자용)
     * ADMIN 제외, 탈퇴한 회원 제외
     * 한국 시간대(Asia/Seoul) 기준으로 날짜 비교
     * 날짜 범위로 비교 (00:00:00 ~ 23:59:59)
     */
    @Query(value = "SELECT COUNT(*) FROM users u " +
           "WHERE u.role != 'ADMIN' " +
           "AND u.deleted_at IS NULL " +
           "AND u.created_at >= :startDateTime " +
           "AND u.created_at < :endDateTime", 
           nativeQuery = true)
    Long countTodayRegistrations(
            @Param("startDateTime") java.time.LocalDateTime startDateTime,
            @Param("endDateTime") java.time.LocalDateTime endDateTime);
}


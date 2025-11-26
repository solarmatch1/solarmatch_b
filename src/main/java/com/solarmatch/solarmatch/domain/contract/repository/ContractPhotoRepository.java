package com.solarmatch.solarmatch.domain.contract.repository;

import com.solarmatch.solarmatch.domain.contract.entity.ContractPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContractPhotoRepository extends JpaRepository<ContractPhoto, Integer> {

    /**
     * 삭제되지 않은 활성 계약 사진 조회
     */
    Optional<ContractPhoto> findByIdAndIsActiveTrueAndDeletedAtIsNull(Integer id);

    /**
     * 계약별 시공 사진 목록 조회 (활성화된 사진만, 생성일순)
     * 조건: is_active = true AND deleted_at IS NULL
     * 정렬: created_at ASC (가장 빠른 사진이 대표 사진)
     */
    List<ContractPhoto> findByContractIdAndIsActiveTrueAndDeletedAtIsNullOrderByCreatedAtAsc(Integer contractId);


    /**
     * 계약별 시공 사진 개수 조회
     */
    @Query("SELECT COUNT(cp) FROM ContractPhoto cp WHERE cp.contract.id = :contractId " +
           "AND cp.isActive = true AND cp.deletedAt IS NULL")
    long countByContractId(@Param("contractId") Integer contractId);

    /**
     * 계약과 이미지로 시공 사진 조회 (중복 체크용)
     */
    Optional<ContractPhoto> findByContractIdAndImageIdAndIsActiveTrueAndDeletedAtIsNull(
            Integer contractId, Integer imageId);
}


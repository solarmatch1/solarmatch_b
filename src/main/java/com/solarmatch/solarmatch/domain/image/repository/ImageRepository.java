package com.solarmatch.solarmatch.domain.image.repository;

import com.solarmatch.solarmatch.domain.image.entity.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ImageRepository extends JpaRepository<Image, Integer> {

    /**
     * 파트너의 로고 이미지 조회
     */
    Optional<Image> findByPartnerIdAndImageTypeAndDeletedAtIsNull(Integer partnerId, Image.ImageType imageType);

    /**
     * 파트너의 시공사례 사진 목록 조회 (표시 순서 오름차순)
     */
    List<Image> findByPartnerIdAndImageTypeAndDeletedAtIsNullOrderByDisplayOrderAsc(Integer partnerId, Image.ImageType imageType);

    /**
     * ID로 이미지 조회 (삭제되지 않은 것만)
     */
    Optional<Image> findByIdAndDeletedAtIsNull(Integer id);

    /**
     * 파트너의 모든 이미지 조회 (삭제되지 않은 것만)
     */
    List<Image> findByPartnerIdAndDeletedAtIsNullOrderByDisplayOrderAsc(Integer partnerId);
}


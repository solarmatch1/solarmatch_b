package com.solarmatch.solarmatch.domain.image.entity;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 이미지 엔티티
 * 파트너 로고, 시공사례 사진 및 기타 이미지 저장용
 */
@Entity
@Table(name = "images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Image {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 파트너 ID (로고 또는 시공사례 사진인 경우)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id")
    private Partner partner;

    /**
     * 이미지 타입
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "image_type", nullable = false)
    @Builder.Default
    private ImageType imageType = ImageType.OTHER;

    /**
     * S3 이미지 URL
     */
    @Column(nullable = false, length = 500)
    private String url;

    /**
     * 원본 파일명
     */
    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    /**
     * 파일 크기 (bytes)
     */
    @Column(name = "file_size")
    private Long fileSize;

    /**
     * Content-Type
     */
    @Column(name = "content_type", length = 100)
    private String contentType;

    /**
     * S3 폴더 경로
     */
    @Column(length = 100)
    private String folder;

    /**
     * 이미지 제목 (시공사례 제목 등)
     */
    @Column(length = 200)
    private String title;

    /**
     * 이미지 설명
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 표시 순서 (낮을수록 먼저 표시)
     */
    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    /**
     * 업로드한 사용자 ID
     */
    @Column(name = "uploaded_by")
    private Integer uploadedBy;

    /**
     * 생성일
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * 수정일
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * 삭제일 (소프트 삭제)
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * 이미지 타입
     */
    public enum ImageType {
        LOGO,           // 로고
        CASE_STUDY,     // 시공사례
        QUOTE,          // 견적 사진
        OTHER           // 기타
    }

    /**
     * 삭제 처리 (소프트 삭제)
     */
    public void delete() {
        this.deletedAt = LocalDateTime.now();
    }
}


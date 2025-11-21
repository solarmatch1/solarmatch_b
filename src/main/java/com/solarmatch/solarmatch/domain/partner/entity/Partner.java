package com.solarmatch.solarmatch.domain.partner.entity;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 파트너 엔티티
 * 사용자가 파트너로 신청하고 관리자가 승인/반려하는 구조
 */
@Entity
@Table(name = "partners")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Partner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 신청한 사용자
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * 업체명
     */
    @Column(nullable = false, length = 100)
    private String companyName;

    /**
     * 업체 기본 주소
     */
    @Column(name = "base_address", nullable = false, length = 255)
    private String baseAddress;

    /**
     * 업체 상세 주소
     */
    @Column(name = "detail_address", nullable = false, length = 255)
    private String detailAddress;

    /**
     * 로고 이미지 ID (images 테이블 참조)
     */
    @Column(name = "logo_image_id")
    private Integer logoImageId;

    /**
     * 업체 전화번호
     */
    @Column(nullable = false, length = 20)
    private String phone;

    /**
     * 대표자 성명
     */
    @Column(nullable = false, length = 50)
    private String representativeName;

    /**
     * 업체 이메일 주소
     */
    @Column(nullable = false, length = 100)
    private String companyEmail;

    /**
     * 활동경력 (년)
     */
    @Column(nullable = false)
    private Integer experienceYears;

    /**
     * 활동 가능 지역 (최대 3개, JSON 형식으로 저장)
     * 예: ["서울", "경기", "인천"]
     */
    @Column(nullable = false, columnDefinition = "JSON")
    @Convert(converter = StringListConverter.class)
    private List<String> serviceAreas;

    /**
     * 업체 소개글 (관리자가 입력)
     */
    @Column(columnDefinition = "TEXT")
    private String companyIntroduction;

    /**
     * 파트너 신청 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PENDING;

    /**
     * 생성일
     */
    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * 수정일
     */
    @Column
    private LocalDateTime updatedAt;

    /**
     * 삭제일 (소프트 삭제)
     */
    @Column
    private LocalDateTime deletedAt;

    /**
     * 파트너 승인일 (관리자가 승인한 날짜)
     */
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * 파트너 신청 상태
     */
    public enum Status {
        PENDING,    // 대기 중
        APPROVED,   // 승인됨
        REJECTED    // 반려됨
    }

    /**
     * 승인 처리
     */
    public void approve() {
        this.status = Status.APPROVED;
        // 최초 승인 시에만 approvedAt 설정 (재승인 시에는 변경하지 않음)
        if (this.approvedAt == null) {
            this.approvedAt = LocalDateTime.now();
        }
    }

    /**
     * 반려 처리
     */
    public void reject() {
        this.status = Status.REJECTED;
    }

    /**
     * 삭제 처리 (소프트 삭제)
     */
    public void delete() {
        this.deletedAt = LocalDateTime.now();
    }
}


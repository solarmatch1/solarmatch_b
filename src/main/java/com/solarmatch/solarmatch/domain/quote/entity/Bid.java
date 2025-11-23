package com.solarmatch.solarmatch.domain.quote.entity;

import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 입찰(Bid) 엔티티
 * 파트너가 견적에 대해 입찰하는 정보
 */
@Entity
@Table(name = "bids")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 견적 정보
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quote_id", nullable = false)
    private Quote quote;

    /**
     * 입찰한 파트너
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    /**
     * 입찰 가격 (만원 단위)
     */
    @Column(name = "bid_price")
    private Double bidPrice;

    /**
     * 태양광 모듈
     */
    @Column(name = "solar_module", length = 200)
    private String solarModule;

    /**
     * 태양광 모듈 제조국 (국내산/해외산)
     */
    @Column(name = "solar_module_origin", length = 20)
    private String solarModuleOrigin;

    /**
     * 인버터
     */
    @Column(name = "inverter", length = 200)
    private String inverter;

    /**
     * 인버터 제조국 (국내산/해외산)
     */
    @Column(name = "inverter_origin", length = 20)
    private String inverterOrigin;

    /**
     * 구조물
     */
    @Column(name = "structure", length = 200)
    private String structure;

    /**
     * A/S 정보
     */
    @Column(name = "as_info", columnDefinition = "TEXT")
    private String asInfo;

    /**
     * 입찰 메모
     */
    @Column(columnDefinition = "TEXT")
    private String memo;

    /**
     * 입찰 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PENDING;

    /**
     * 활성화 여부
     */
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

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
     * 삭제 처리 (소프트 삭제)
     */
    public void delete() {
        this.isActive = false;
        this.deletedAt = LocalDateTime.now();
    }

    /**
     * 복구 처리
     */
    public void restore() {
        this.isActive = true;
        this.deletedAt = null;
    }

    /**
     * 입찰 상태
     */
    public enum Status {
        PENDING,    // 대기 중
        ACCEPTED,   // 수락됨
        REJECTED,   // 거절됨
        CANCELLED   // 취소됨
    }
}


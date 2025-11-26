package com.solarmatch.solarmatch.domain.contract.entity;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.quote.entity.Bid;
import com.solarmatch.solarmatch.domain.quote.entity.Quote;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 계약(Contract) 엔티티
 * 유저가 입찰을 수락하면 생성되는 계약 정보
 */
@Entity
@Table(name = "contracts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Contract {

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
     * 입찰 정보
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bid_id", nullable = false)
    private Bid bid;

    /**
     * 파트너 (업체)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    /**
     * 고객 (유저)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * 계약일
     */
    @Column(name = "contract_date", nullable = false)
    private LocalDate contractDate;

    /**
     * 계약 금액 (만원 단위)
     */
    @Column(name = "contract_amount", nullable = false)
    private Double contractAmount;

    /**
     * 시공 자재 - 태양광 모듈 (관리자가 수정 가능)
     */
    @Column(name = "solar_module", length = 200)
    private String solarModule;

    /**
     * 시공 자재 - 태양광 모듈 제조국 (관리자가 수정 가능)
     */
    @Column(name = "solar_module_origin", length = 20)
    private String solarModuleOrigin;

    /**
     * 시공 자재 - 인버터 (관리자가 수정 가능)
     */
    @Column(name = "inverter", length = 200)
    private String inverter;

    /**
     * 시공 자재 - 인버터 제조국 (관리자가 수정 가능)
     */
    @Column(name = "inverter_origin", length = 20)
    private String inverterOrigin;

    /**
     * 시공 자재 - 구조물 (관리자가 수정 가능)
     */
    @Column(name = "structure", length = 200)
    private String structure;

    /**
     * 설치 후기 (관리자가 수정 가능)
     */
    @Column(name = "installation_review", columnDefinition = "TEXT")
    private String installationReview;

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
        if (contractDate == null) {
            contractDate = LocalDate.now();
        }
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
}


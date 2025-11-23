package com.solarmatch.solarmatch.domain.quote.entity;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 견적(Quote) 엔티티
 * 사용자가 태양광 설치 견적을 요청하는 정보
 */
@Entity
@Table(name = "quotes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 견적을 요청한 사용자
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * 설치 방식
     * roof(지붕형), canopy(캐노피형), building(건물일체형), design(디자인형), small(소형·발코니형)
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "installation_type", nullable = false, length = 20)
    private InstallationType installationType;

    /**
     * 구조 타입
     * residential-solar(주택용 태양광), commercial-ppa(상업용 PPA), 
     * maintenance-as(유지관리·A/S), insurance-warranty(보험·보증), mowing-drone(예초·드론)
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "structure_type", nullable = false, length = 30)
    private StructureType structureType;

    /**
     * 기본 주소
     */
    @Column(name = "base_address", nullable = false, length = 255)
    private String baseAddress;

    /**
     * 상세 주소
     */
    @Column(name = "detail_address", nullable = false, length = 255)
    private String detailAddress;

    /**
     * 현재 한전 용량 (kw) - 필수, 소수점 3자리
     */
    @Column(name = "current_capacity", nullable = false, precision = 10, scale = 3)
    private BigDecimal currentCapacity;

    /**
     * 설치 예정 용량 (kw) - 필수, 소수점 3자리
     */
    @Column(name = "planned_capacity", nullable = false, precision = 10, scale = 3)
    private BigDecimal plannedCapacity;

    /**
     * 월평균 사용량 (kw) - 선택적, 소수점 3자리
     */
    @Column(name = "monthly_average_usage", precision = 10, scale = 3)
    private BigDecimal monthlyAverageUsage;

    /**
     * 기타 요청사항
     */
    @Column(name = "other_requests", columnDefinition = "TEXT")
    private String otherRequests;

    /**
     * 첨부된 이미지 ID 목록 (images 테이블 참조, JSON 형식으로 저장)
     * 예: [1, 2, 3]
     */
    @Column(name = "image_ids", columnDefinition = "JSON")
    @Convert(converter = IntegerListConverter.class)
    private List<Integer> imageIds;

    /**
     * 마감 시간 (시간 단위: 24, 48, 72)
     */
    @Column(name = "deadline_hours", nullable = false)
    @Builder.Default
    private Integer deadlineHours = 24;

    /**
     * 입찰 시작일
     */
    @Column(name = "bid_start_date", nullable = false)
    private LocalDateTime bidStartDate;

    /**
     * 마감일 (입찰 시작일 + 마감 시간)
     */
    @Column(name = "deadline_date", nullable = false)
    private LocalDateTime deadlineDate;

    /**
     * 견적 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.BID_WAITING;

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
        if (bidStartDate == null) {
            bidStartDate = LocalDateTime.now();
        }
        updateDeadlineDate();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        updateDeadlineDate();
    }

    /**
     * 마감일 자동 계산
     */
    private void updateDeadlineDate() {
        if (bidStartDate != null && deadlineHours != null) {
            this.deadlineDate = bidStartDate.plusHours(deadlineHours);
        }
    }

    /**
     * 마감 시간 변경
     */
    public void updateDeadlineHours(Integer hours) {
        if (hours != null && (hours == 24 || hours == 48 || hours == 72)) {
            this.deadlineHours = hours;
            updateDeadlineDate();
        } else {
            throw new IllegalArgumentException("마감 시간은 24, 48, 72시간 중 하나여야 합니다.");
        }
    }

    /**
     * 마감 여부 확인
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(deadlineDate);
    }

    /**
     * 남은 시간 계산 (시간 단위)
     */
    public long getRemainingHours() {
        if (isExpired()) {
            return 0;
        }
        return java.time.Duration.between(LocalDateTime.now(), deadlineDate).toHours();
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
     * 설치 방식
     */
    public enum InstallationType {
        ROOF("roof", "지붕형(기본형)"),
        CANOPY("canopy", "캐노피형"),
        BUILDING("building", "건물일체형"),
        DESIGN("design", "디자인형"),
        SMALL("small", "소형·발코니형");

        private final String value;
        private final String label;

        InstallationType(String value, String label) {
            this.value = value;
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }
    }

    /**
     * 구조 타입
     */
    public enum StructureType {
        RESIDENTIAL_SOLAR("residential-solar", "주택용 태양광"),
        COMMERCIAL_PPA("commercial-ppa", "상업용 PPA"),
        MAINTENANCE_AS("maintenance-as", "유지관리·A/S"),
        INSURANCE_WARRANTY("insurance-warranty", "보험·보증"),
        MOWING_DRONE("mowing-drone", "예초·드론");

        private final String value;
        private final String label;

        StructureType(String value, String label) {
            this.value = value;
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }
    }

    /**
     * 견적 상태
     */
    public enum Status {
        BID_WAITING,    // 입찰대기
        BID_COMPLETED, // 입찰완료
        CLOSED,        // 마감
        CANCELLED      // 취소
    }
}


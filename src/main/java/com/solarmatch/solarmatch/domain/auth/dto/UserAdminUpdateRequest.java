package com.solarmatch.solarmatch.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 관리자용 회원 정보 수정 요청 DTO
 */
@Data
@Schema(description = "회원 정보 수정 요청 (관리자용)")
public class UserAdminUpdateRequest {

    @Schema(description = "파트너 신청 상태 (파트너 신청 내역이 있는 회원만)", example = "APPROVED", allowableValues = {"PENDING", "APPROVED", "REJECTED"})
    private String partnerStatus;

    @Schema(description = "업체명 (파트너 신청 내역이 있는 회원만)", example = "태양광 전문 설치업체")
    @Size(max = 100, message = "업체명은 100자 이내로 입력해주세요.")
    private String companyName;

    @Schema(description = "업체 소개글 (파트너 신청 내역이 있는 회원만)", example = "태양광 설치 전문 업체입니다.")
    @Size(max = 5000, message = "업체 소개글은 5000자 이내로 입력해주세요.")
    private String companyIntroduction;

    @Schema(
        description = "로고 이미지 ID (선택적)\n\n" +
                     "- **이미지 변경**: 이미지 업로드 API로 업로드 후 받은 ID를 넣어주세요 (예: 123)\n" +
                     "- **기본 이미지로 되돌림**: -1을 넣으면 기본 이미지로 되돌립니다 (logoImageId를 null로 설정)\n" +
                     "- **변경 없음**: 필드를 포함하지 않거나 null로 보내면 로고 이미지는 변경되지 않습니다\n" +
                     "- **응답**: logoImageId가 null이면 기본 이미지 URL이 반환됩니다",
        example = "1"
    )
    private Integer logoImageId;
}


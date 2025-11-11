package com.solarmatch.solarmatch.domain.qna.dto;

import com.solarmatch.solarmatch.domain.qna.entity.Qna;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 관리자용 QnA 수정 응답 DTO (updatedAt 포함)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "QnA 수정 응답 (관리자용)")
public class QnaUpdateResponse {

    @Schema(description = "QnA ID", example = "1")
    private Integer id;

    @Schema(description = "질문", example = "회원가입은 어떻게 하나요?")
    private String question;

    @Schema(description = "답변", example = "상단의 회원가입 버튼을 클릭하여...")
    private String answer;

    @Schema(description = "작성일", example = "2024-01-15T09:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일", example = "2024-01-16T10:00:00")
    private LocalDateTime updatedAt;

    public static QnaUpdateResponse from(Qna qna) {
        return QnaUpdateResponse.builder()
                .id(qna.getId())
                .question(qna.getQuestion())
                .answer(qna.getAnswer())
                .createdAt(qna.getCreatedAt())
                .updatedAt(qna.getUpdatedAt())
                .build();
    }
}

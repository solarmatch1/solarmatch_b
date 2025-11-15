package com.solarmatch.solarmatch.domain.qna.dto.swagger;

import com.solarmatch.solarmatch.domain.qna.dto.QnaPublicResponse;
import com.solarmatch.solarmatch.global.dto.PageResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Swagger 전용: 사용자용 QnA 목록 응답 스키마
 */
@Data
@Schema(name = "QnaPublicListApiResponse", description = "QnA 목록 응답 (사용자용)")
public class QnaPublicListApiResponse {

    @Schema(description = "성공 여부", example = "true")
    private boolean success;

    @Schema(description = "응답 메시지", example = "QnA 목록을 조회했습니다.")
    private String message;

    @Schema(description = "페이지네이션된 QnA 목록")
    private PageResponse<QnaPublicResponse> data;
}

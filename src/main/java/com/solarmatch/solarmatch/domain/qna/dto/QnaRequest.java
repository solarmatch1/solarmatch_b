package com.solarmatch.solarmatch.domain.qna.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * QnA 등록/수정 요청 DTO
 */
@Data
@Schema(description = "QnA 등록/수정 요청")
public class QnaRequest {

    @Schema(description = "질문", example = "회원가입은 어떻게 하나요?", requiredMode = Schema.RequiredMode.REQUIRED)
    private String question;

    @Schema(description = "답변", example = "상단의 회원가입 버튼을 클릭하여 이메일, 비밀번호, 이름, 전화번호를 입력해주세요.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String answer;
}


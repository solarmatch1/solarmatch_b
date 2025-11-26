package com.solarmatch.solarmatch.domain.image.controller;

import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.image.service.ImageService;
import com.solarmatch.solarmatch.global.dto.ApiResponse;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/image")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "12. 사용자 - 이미지 업로드", description = "이미지 업로드 API (S3)")
public class ImageController {
    
    private final ImageService imageService;
    private final ImageRepository imageRepository;
    private final JwtUtil jwtUtil;
    
    /**
     * 파트너 로고 이미지 업로드
     */
    @PostMapping(value = "/partner/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "파트너 로고 이미지 업로드",
        description = "파트너 로고 이미지를 S3에 업로드하고 이미지 ID를 반환합니다.\n\n" +
                      "**지원 형식:**\n" +
                      "- jpg, jpeg, png, gif, webp\n" +
                      "- 최대 크기: 5MB\n\n" +
                      "**응답:**\n" +
                      "- 업로드된 이미지의 ID\n\n" +
                      "**사용 예시:**\n" +
                      "파트너 신청 시 이 ID를 `logoImageId` 필드에 입력하세요."
    )
    public ResponseEntity<ApiResponse<Integer>> uploadPartnerLogo(
            @Parameter(hidden = true) @RequestHeader("Authorization") String authHeader,
            @Parameter(
                description = "업로드할 이미지 파일 (multipart/form-data)",
                required = true
            )
            @RequestParam("file") MultipartFile file) {
        
        // 파일 검증
        if (file.isEmpty()) {
            log.warn("파일이 비어있음");
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("파일이 비어있습니다. 유효한 이미지 파일을 업로드해주세요."));
        }
        
        log.info("파트너 로고 이미지 업로드 요청: filename={}, size={}", 
                file.getOriginalFilename(), file.getSize());
        
        try {
            // Bearer 토큰에서 실제 토큰 추출
            String token = authHeader.replace("Bearer ", "");
            
            // 토큰에서 사용자 ID 추출
            Integer userId = jwtUtil.getUserIdFromToken(token);
            
            // 이미지 업로드 및 저장
            Image image = imageService.uploadAndSaveImage(
                    file, 
                    "partners/logo", 
                    Image.ImageType.LOGO, 
                    null,  // 파트너 ID는 아직 없음 (신청 시 설정)
                    userId
            );
            
            return ResponseEntity.ok(
                ApiResponse.success("이미지가 업로드되었습니다.", image.getId())
            );
            
        } catch (IllegalArgumentException e) {
            log.error("이미지 업로드 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("이미지 업로드 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("이미지 업로드 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 일반 이미지 업로드 (다중 파일)
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "일반 이미지 업로드 (다중 파일)",
        description = "여러 이미지를 S3에 업로드하고 이미지 ID 목록을 반환합니다.\n\n" +
                      "**지원 형식:**\n" +
                      "- jpg, jpeg, png, gif, webp\n" +
                      "- 최대 크기: 5MB (파일당)\n\n" +
                      "**파라미터:**\n" +
                      "- files: 업로드할 이미지 파일들 (필수, 다중 파일 가능)\n" +
                      "  - ⚠️ Swagger UI 제한: Swagger UI에서는 파일 배열을 직접 선택할 수 없습니다\n" +
                      "- type: 이미지 타입 (필수) - CASE_STUDY, QUOTE, OTHER\n\n" +
                      "**타입별 폴더 자동 설정:**\n" +
                      "- CASE_STUDY: partners/case-study/{partnerId} (파트너 폴더 안, 파트너별)\n" +
                      "- QUOTE: quotes/{userId} (사용자별 폴더)\n" +
                      "- OTHER: images\n\n" +
                      "**응답:**\n" +
                      "- 업로드된 이미지 정보 목록 (각 이미지의 ID와 S3 URL 포함)\n" +
                      "- 견적 사진인 경우 이 ID들을 `imageIds` 배열에 추가\n\n" +
                      "**참고:**\n" +
                      "- 로고 이미지는 `/api/image/partner/logo` 엔드포인트를 사용하세요.\n" +
                      "- 실제 API는 다중 파일 업로드를 완벽하게 지원합니다."
    )
    public ResponseEntity<ApiResponse<List<ImageUploadResponse>>> uploadImages(
            @RequestParam("files") MultipartFile[] files,
            @Parameter(
                description = "이미지 타입",
                example = "QUOTE",
                required = true,
                schema = @io.swagger.v3.oas.annotations.media.Schema(
                    type = "string",
                    allowableValues = {"CASE_STUDY", "QUOTE", "OTHER"}
                )
            )
            @RequestParam("type") String imageTypeStr,
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        // 파일 검증
        if (files == null || files.length == 0) {
            log.warn("파일이 비어있음");
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("파일이 비어있습니다. 유효한 이미지 파일을 업로드해주세요."));
        }
        
        // 이미지 타입 검증 및 변환
        Image.ImageType imageType;
        try {
            imageType = Image.ImageType.valueOf(imageTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("유효하지 않은 이미지 타입: {}", imageTypeStr);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("유효하지 않은 이미지 타입입니다. (CASE_STUDY, QUOTE, OTHER 중 하나를 선택해주세요)"));
        }
        
        // LOGO 타입은 허용하지 않음
        if (imageType == Image.ImageType.LOGO) {
            log.warn("LOGO 타입은 이 엔드포인트에서 사용할 수 없음");
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("LOGO 타입은 이 엔드포인트에서 사용할 수 없습니다. /api/image/partner/logo 엔드포인트를 사용하세요."));
        }
        
        log.info("다중 이미지 업로드 요청: 파일 개수={}, type={}", files.length, imageType);
        
        try {
            // Bearer 토큰에서 사용자 ID 추출 (선택적)
            Integer userId = null;
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    String token = authHeader.replace("Bearer ", "");
                    userId = jwtUtil.getUserIdFromToken(token);
                    log.debug("이미지 업로드 - userId 추출 성공: {}", userId);
                } catch (Exception e) {
                    // 토큰 파싱 실패는 무시 (선택적 인증)
                    log.debug("토큰 파싱 실패 (선택적): {}", e.getMessage());
                }
            }
            
            // 각 파일을 업로드하고 응답 데이터 수집
            List<ImageUploadResponse> uploadResults = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.isEmpty()) {
                    log.warn("빈 파일 건너뛰기: {}", file.getOriginalFilename());
                    continue;
                }
                
                try {
                    Image image = imageService.uploadAndSaveImageByType(file, imageType, userId);
                    uploadResults.add(ImageUploadResponse.builder()
                            .id(image.getId())
                            .url(image.getUrl())
                            .build());
                    log.debug("이미지 업로드 성공 - imageId: {}, url: {}, filename: {}", 
                            image.getId(), image.getUrl(), file.getOriginalFilename());
                } catch (Exception e) {
                    log.error("개별 이미지 업로드 실패: filename={}, error={}", file.getOriginalFilename(), e.getMessage());
                    // 개별 파일 실패 시에도 다른 파일은 계속 처리
                }
            }
            
            if (uploadResults.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("업로드에 성공한 이미지가 없습니다."));
            }
            
            log.info("다중 이미지 업로드 성공 - 업로드된 파일 수: {}/{}, results: {}", uploadResults.size(), files.length, uploadResults);
            return ResponseEntity.ok(
                ApiResponse.success("이미지가 업로드되었습니다.", uploadResults)
            );
            
        } catch (IllegalArgumentException e) {
            log.error("이미지 업로드 실패 (검증 오류): {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("이미지 업로드 중 오류 발생: {}", e.getMessage(), e);
            e.printStackTrace(); // 스택 트레이스 출력
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("이미지 업로드 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 이미지 ID로 URL 조회
     */
    @GetMapping("/{imageId}")
    @Operation(
        summary = "이미지 URL 조회",
        description = "이미지 ID로 S3에 업로드된 이미지의 URL을 조회합니다.\n\n" +
                      "**사용 예시:**\n" +
                      "- 파트너 로고 이미지 업로드 후 받은 ID로 URL 확인\n" +
                      "- 이미지 URL이 필요한 경우 사용\n\n" +
                      "**응답:**\n" +
                      "- 이미지 ID\n" +
                      "- 이미지 URL (S3)\n" +
                      "- 이미지 타입\n" +
                      "- 원본 파일명\n" +
                      "- 파일 크기\n" +
                      "- 업로드일"
    )
    public ResponseEntity<ApiResponse<ImageUrlResponse>> getImageUrl(
            @Parameter(description = "이미지 ID", example = "1", required = true)
            @PathVariable Integer imageId) {
        
        log.info("이미지 URL 조회 요청: imageId={}", imageId);
        
        try {
            Image image = imageRepository.findByIdAndDeletedAtIsNull(imageId)
                    .orElseThrow(() -> new IllegalArgumentException("이미지를 찾을 수 없습니다."));
            
            ImageUrlResponse response = ImageUrlResponse.builder()
                    .id(image.getId())
                    .url(image.getUrl())
                    .imageType(image.getImageType().name())
                    .originalFilename(image.getOriginalFilename())
                    .fileSize(image.getFileSize())
                    .contentType(image.getContentType())
                    .folder(image.getFolder())
                    .createdAt(image.getCreatedAt())
                    .build();
            
            return ResponseEntity.ok(
                ApiResponse.success("이미지 URL을 조회했습니다.", response)
            );
            
        } catch (IllegalArgumentException e) {
            log.warn("이미지 URL 조회 실패 (검증 오류): {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
            
        } catch (Exception e) {
            log.error("이미지 URL 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("이미지 URL 조회 중 오류가 발생했습니다."));
        }
    }
    
    /**
     * 이미지 업로드 응답 DTO
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 업로드 응답")
    public static class ImageUploadResponse {
        @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 ID", example = "1")
        private Integer id;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 URL (S3)", example = "https://solarmatch-images.s3.ap-northeast-2.amazonaws.com/quotes/7/uuid.jpg")
        private String url;
    }
    
    /**
     * 이미지 URL 응답 DTO
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 URL 응답")
    public static class ImageUrlResponse {
        @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 ID", example = "1")
        private Integer id;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 URL (S3)", example = "https://solarmatch-images.s3.ap-northeast-2.amazonaws.com/partners/logo/uuid.jpg")
        private String url;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "이미지 타입", example = "LOGO", allowableValues = {"LOGO", "CASE_STUDY", "OTHER"})
        private String imageType;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "원본 파일명", example = "logo.png")
        private String originalFilename;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "파일 크기 (bytes)", example = "102400")
        private Long fileSize;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "Content-Type", example = "image/png")
        private String contentType;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "S3 폴더 경로", example = "partners/logo")
        private String folder;
        
        @io.swagger.v3.oas.annotations.media.Schema(description = "업로드일", example = "2024-01-15T09:30:00")
        private java.time.LocalDateTime createdAt;
    }
}


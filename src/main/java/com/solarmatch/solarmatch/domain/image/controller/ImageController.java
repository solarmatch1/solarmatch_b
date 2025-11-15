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

@RestController
@RequestMapping("/api/image")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "09. 사용자 - 이미지 업로드", description = "이미지 업로드 API (S3)")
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
     * 일반 이미지 업로드 (다양한 용도)
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "일반 이미지 업로드",
        description = "이미지를 S3에 업로드하고 URL을 반환합니다.\n\n" +
                      "**지원 형식:**\n" +
                      "- jpg, jpeg, png, gif, webp\n" +
                      "- 최대 크기: 5MB\n\n" +
                      "**파라미터:**\n" +
                      "- file: 업로드할 이미지 파일\n" +
                      "- folder: 저장할 폴더 경로 (선택사항, 기본값: 'images')"
    )
    public ResponseEntity<ApiResponse<String>> uploadImage(
            @Parameter(
                description = "업로드할 이미지 파일",
                required = true
            )
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "저장할 폴더 경로", example = "images")
            @RequestParam(value = "folder", required = false, defaultValue = "images") String folder) {
        
        // 파일 검증
        if (file.isEmpty()) {
            log.warn("파일이 비어있음");
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("파일이 비어있습니다. 유효한 이미지 파일을 업로드해주세요."));
        }
        
        log.info("이미지 업로드 요청: filename={}, folder={}, size={}", 
                file.getOriginalFilename(), folder, file.getSize());
        
        try {
            String imageUrl = imageService.uploadImage(file, folder);
            return ResponseEntity.ok(
                ApiResponse.success("이미지가 업로드되었습니다.", imageUrl)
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


package com.solarmatch.solarmatch.domain.image.service;

import com.solarmatch.solarmatch.domain.image.entity.Image;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.global.config.AwsS3Config;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService {
    
    private final AwsS3Config awsS3Config;
    private final ImageRepository imageRepository;
    private final PartnerRepository partnerRepository;
    
    // 허용된 이미지 확장자
    private static final String[] ALLOWED_EXTENSIONS = {"jpg", "jpeg", "png", "gif", "webp"};
    // 최대 파일 크기 (5MB)
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    
    /**
     * 이미지를 S3에 업로드하고 URL을 반환 (기존 방식, 호환성 유지)
     * @param file 업로드할 이미지 파일
     * @param folder S3 폴더 경로 (예: "partners/logo", "users/profile")
     * @return 업로드된 이미지의 URL
     */
    public String uploadImage(MultipartFile file, String folder) {
        // 1. 파일 유효성 검증
        validateImageFile(file);
        
        // 2. 파일명 생성 (UUID + 확장자)
        // 원본 파일명이 없어도 Content-Type에서 확장자 추론 가능
        String extension = getFileExtensionFromFile(file);
        String fileName = folder + "/" + UUID.randomUUID().toString() + "." + extension;
        
        try {
            // 3. S3에 업로드
            S3Client s3Client = awsS3Config.getS3Client();
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(awsS3Config.getBucketName())
                    .key(fileName)
                    .contentType(file.getContentType())
                    .build();
            
            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(
                    file.getInputStream(), file.getSize()));
            
            // 4. 업로드된 이미지 URL 생성
            String imageUrl = awsS3Config.getBaseUrl() + "/" + fileName;
            
            log.info("이미지 업로드 완료: {}", imageUrl);
            return imageUrl;
            
        } catch (IOException e) {
            log.error("이미지 업로드 중 IO 오류 발생: {}", e.getMessage(), e);
            throw new RuntimeException("이미지 업로드에 실패했습니다: " + e.getMessage());
        } catch (S3Exception e) {
            log.error("S3 업로드 오류 발생: {}", e.getMessage(), e);
            throw new RuntimeException("S3 업로드에 실패했습니다: " + e.getMessage());
        }
    }
    
    /**
     * 이미지 파일 유효성 검증
     */
    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("파일이 비어있습니다.");
        }
        
        // 파일 크기 검증
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("파일 크기는 5MB 이하여야 합니다.");
        }
        
        // Content-Type 검증 (파일명 없어도 가능)
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("이미지 파일만 업로드 가능합니다.");
        }
        
        // 확장자 검증 (Content-Type 또는 파일명에서 추출)
        String extension = getFileExtensionFromFile(file).toLowerCase();
        boolean isValidExtension = false;
        for (String allowedExt : ALLOWED_EXTENSIONS) {
            if (allowedExt.equals(extension)) {
                isValidExtension = true;
                break;
            }
        }
        
        if (!isValidExtension) {
            throw new IllegalArgumentException("지원하지 않는 파일 형식입니다. (jpg, jpeg, png, gif, webp만 가능)");
        }
    }
    
    /**
     * 파일 확장자 추출 (파일명 또는 Content-Type에서)
     */
    private String getFileExtensionFromFile(MultipartFile file) {
        // 1. 원본 파일명에서 확장자 추출 시도
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null && !originalFilename.isEmpty()) {
            String extension = getFileExtension(originalFilename);
            if (!extension.isEmpty()) {
                return extension;
            }
        }
        
        // 2. 파일명이 없거나 확장자가 없으면 Content-Type에서 추론
        String contentType = file.getContentType();
        if (contentType != null) {
            String extension = getExtensionFromContentType(contentType);
            if (!extension.isEmpty()) {
                return extension;
            }
        }
        
        // 3. 둘 다 실패하면 기본값 (jpg)
        return "jpg";
    }
    
    /**
     * 파일명에서 확장자 추출
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1);
    }
    
    /**
     * Content-Type에서 확장자 추론
     */
    private String getExtensionFromContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        
        // Content-Type 매핑
        switch (contentType.toLowerCase()) {
            case "image/jpeg":
            case "image/jpg":
                return "jpg";
            case "image/png":
                return "png";
            case "image/gif":
                return "gif";
            case "image/webp":
                return "webp";
            default:
                // image/* 형식에서 확장자 추출 시도
                if (contentType.startsWith("image/")) {
                    String type = contentType.substring(6); // "image/" 제거
                    // jpeg -> jpg 변환
                    if (type.equals("jpeg")) {
                        return "jpg";
                    }
                    return type;
                }
                return "";
        }
    }

    /**
     * 이미지 타입에 따른 폴더 경로 반환
     * @param imageType 이미지 타입
     * @param userId 사용자 ID (로고, 견적 이미지인 경우 사용자별 폴더 생성)
     * @param partnerId 파트너 ID (시공사례인 경우 파트너별 폴더 생성)
     * @return S3 폴더 경로
     */
    private String getFolderByImageType(Image.ImageType imageType, Integer userId, Integer partnerId) {
        return switch (imageType) {
            case LOGO -> {
                // 로고는 파트너 폴더 안에 사용자별로 폴더 분리 (파트너 신청 시점에 userId를 알 수 있음)
                if (userId != null) {
                    yield "partners/logo/" + userId;
                } else {
                    yield "partners/logo"; // userId가 없으면 기본 폴더
                }
            }
            case CASE_STUDY -> {
                // 시공사례는 파트너 폴더 안에 파트너별로 폴더 분리 (파트너 승인 후만 업로드 가능)
                if (partnerId != null) {
                    yield "partners/case-study/" + partnerId;
                } else if (userId != null) {
                    // partnerId가 없으면 userId로 (파트너 승인 전 업로드 시나리오 대비)
                    yield "partners/case-study/" + userId;
                } else {
                    yield "partners/case-study"; // 둘 다 없으면 기본 폴더
                }
            }
            case QUOTE -> {
                // 견적 이미지는 사용자별로 폴더 분리
                if (userId != null) {
                    yield "quotes/" + userId;
                } else {
                    yield "quotes/images"; // userId가 없으면 기본 폴더
                }
            }
            case OTHER -> "images";
        };
    }

    /**
     * 이미지 타입에 따라 폴더를 자동 설정하여 업로드 및 저장
     * @param file 업로드할 이미지 파일
     * @param imageType 이미지 타입 (LOGO, CASE_STUDY, QUOTE, OTHER)
     * @param uploadedBy 업로드한 사용자 ID
     * @param partnerId 파트너 ID (시공사례인 경우, 선택적)
     * @return 저장된 Image 엔티티
     */
    @Transactional
    public Image uploadAndSaveImageByType(MultipartFile file, Image.ImageType imageType, Integer uploadedBy, Integer partnerId) {
        // 타입, 사용자 ID, 파트너 ID에 따라 폴더 자동 설정
        String folder = getFolderByImageType(imageType, uploadedBy, partnerId);
        
        return uploadAndSaveImage(file, folder, imageType, partnerId, uploadedBy);
    }

    /**
     * 이미지 타입에 따라 폴더를 자동 설정하여 업로드 및 저장 (partnerId 없이)
     * @param file 업로드할 이미지 파일
     * @param imageType 이미지 타입 (LOGO, CASE_STUDY, QUOTE, OTHER)
     * @param uploadedBy 업로드한 사용자 ID
     * @return 저장된 Image 엔티티
     */
    @Transactional
    public Image uploadAndSaveImageByType(MultipartFile file, Image.ImageType imageType, Integer uploadedBy) {
        return uploadAndSaveImageByType(file, imageType, uploadedBy, null);
    }

    /**
     * 이미지를 S3에 업로드하고 Image 엔티티를 저장
     * @param file 업로드할 이미지 파일
     * @param folder S3 폴더 경로 (예: "partners/logo", "users/profile")
     * @param imageType 이미지 타입 (LOGO, CASE_STUDY, QUOTE, OTHER)
     * @param partnerId 파트너 ID (로고 또는 시공사례인 경우)
     * @param uploadedBy 업로드한 사용자 ID
     * @return 저장된 Image 엔티티
     */
    @Transactional
    public Image uploadAndSaveImage(MultipartFile file, String folder, Image.ImageType imageType, Integer partnerId, Integer uploadedBy) {
        // 1. S3에 업로드
        String imageUrl = uploadImage(file, folder);

        // 2. Partner 엔티티 조회 (partnerId가 있는 경우)
        Partner partner = null;
        if (partnerId != null) {
            partner = partnerRepository.findById(partnerId)
                    .orElseThrow(() -> new IllegalArgumentException("파트너를 찾을 수 없습니다."));
        }

        // 3. Image 엔티티 생성 및 저장
        Image image = Image.builder()
                .partner(partner)
                .imageType(imageType)
                .url(imageUrl)
                .originalFilename(file.getOriginalFilename())
                .fileSize(file.getSize())
                .contentType(file.getContentType())
                .folder(folder)
                .uploadedBy(uploadedBy)
                .build();

        Image savedImage = imageRepository.save(image);

        log.info("이미지 저장 완료: id={}, url={}, type={}, folder={}", savedImage.getId(), imageUrl, imageType, folder);
        return savedImage;
    }
}


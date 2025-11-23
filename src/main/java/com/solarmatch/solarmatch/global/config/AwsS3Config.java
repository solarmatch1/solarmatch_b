package com.solarmatch.solarmatch.global.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration(proxyBeanMethods = false)
@Getter
public class AwsS3Config {
    
    @Value("${aws.s3.access-key}")
    private String accessKey;
    
    @Value("${aws.s3.secret-key}")
    private String secretKey;
    
    @Value("${aws.s3.region}")
    private String region;
    
    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    
    @Value("${aws.s3.base-url}")
    private String baseUrl;
    
    /**
     * 기본 로고 이미지 URL (파트너가 로고 이미지를 등록하지 않은 경우 사용)
     * S3에 정적 파일로 저장된 기본 로고 이미지 URL
     */
    private static final String DEFAULT_LOGO_URL = "https://solarmatch-images.s3.ap-northeast-2.amazonaws.com/default/logo.png";
    
    /**
     * 기본 로고 이미지 URL 반환
     */
    public String getDefaultLogoUrl() {
        return DEFAULT_LOGO_URL;
    }
    
    public S3Client getS3Client() {
        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(accessKey, secretKey);
        
        return S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                .build();
    }
}


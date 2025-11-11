package com.solarmatch.solarmatch.global.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;

@Configuration
@Getter
public class AwsSnsConfig {
    
    @Value("${aws.sns.access-key}")
    private String accessKey;
    
    @Value("${aws.sns.secret-key}")
    private String secretKey;
    
    @Value("${aws.sns.region}")
    private String region;
    
    @Value("${aws.sns.sender-id}")
    private String senderId;
    
    public SnsClient getSnsClient() {
        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(accessKey, secretKey);
        
        return SnsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                .build();
    }
}


package com.solarmatch.solarmatch.service;

import com.solarmatch.solarmatch.entity.EmailVerification;
import com.solarmatch.solarmatch.repository.EmailVerificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {
    
    private final EmailVerificationRepository emailVerificationRepository;
    
    @Value("${aws.ses.access-key}")
    private String awsAccessKey;
    
    @Value("${aws.ses.secret-key}")
    private String awsSecretKey;
    
    @Value("${aws.ses.region}")
    private String awsRegion;
    
    @Value("${aws.ses.from-email}")
    private String fromEmail;
    
    private SesClient getSesClient() {
        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(awsAccessKey, awsSecretKey);
        
        return SesClient.builder()
                .region(Region.of(awsRegion))
                .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                .build();
    }
    
    @Transactional
    public String sendVerificationEmail(String toEmail) {
        try {
            // 기존 인증 코드 확인 및 삭제
            Optional<EmailVerification> existingVerification = emailVerificationRepository.findByEmail(toEmail);
            existingVerification.ifPresent(emailVerificationRepository::delete);
            
            // 6자리 인증 코드 생성
            String code = generateVerificationCode();
            
            // 인증 정보 저장
            EmailVerification emailVerification = EmailVerification.builder()
                    .email(toEmail)
                    .code(code)
                    .build();
            
            emailVerificationRepository.save(emailVerification);
            
            // 이메일 전송
            sendEmail(toEmail, code);
            
            log.info("인증 이메일 전송 완료: {}", toEmail);
            return "인증 이메일이 전송되었습니다.";
            
        } catch (Exception e) {
            log.error("이메일 전송 실패: {}", e.getMessage(), e);
            throw new RuntimeException("이메일 전송에 실패했습니다: " + e.getMessage());
        }
    }
    
    private void sendEmail(String toEmail, String verificationCode) {
        try (SesClient sesClient = getSesClient()) {
            
            String subject = "[SolarMatch] 이메일 인증 코드";
            String htmlBody = buildEmailHtml(verificationCode);
            String textBody = "인증 코드: " + verificationCode + "\n\n이 코드는 3분간 유효합니다.";
            
            SendEmailRequest request = SendEmailRequest.builder()
                    .destination(Destination.builder()
                            .toAddresses(toEmail)
                            .build())
                    .message(Message.builder()
                            .subject(Content.builder()
                                    .charset("UTF-8")
                                    .data(subject)
                                    .build())
                            .body(Body.builder()
                                    .html(Content.builder()
                                            .charset("UTF-8")
                                            .data(htmlBody)
                                            .build())
                                    .text(Content.builder()
                                            .charset("UTF-8")
                                            .data(textBody)
                                            .build())
                                    .build())
                            .build())
                    .source(fromEmail)
                    .build();
            
            SendEmailResponse response = sesClient.sendEmail(request);
            log.info("이메일 전송 성공. Message ID: {}", response.messageId());
            
        } catch (SesException e) {
            log.error("SES 이메일 전송 실패: {}", e.getMessage(), e);
            throw new RuntimeException("이메일 전송에 실패했습니다: " + e.getMessage());
        }
    }
    
    private String buildEmailHtml(String verificationCode) {

        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; background-color: #f4f4f4; padding: 20px; }" +
                ".container { background-color: white; padding: 30px; border-radius: 10px; max-width: 600px; margin: 0 auto; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }" +
                ".header { text-align: center; color: #333; margin-bottom: 30px; }" +
                ".code-box { background-color: #f8f9fa; border: 2px dashed #007bff; padding: 20px; text-align: center; border-radius: 8px; margin: 20px 0; }" +
                ".code { font-size: 32px; font-weight: bold; color: #007bff; letter-spacing: 5px; }" +
                ".info { color: #666; font-size: 14px; line-height: 1.6; }" +
                ".footer { text-align: center; color: #999; font-size: 12px; margin-top: 30px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h1 style='color: #000440; font-weight: 900; font-size: 24px; margin: 0 0 10px 0; letter-spacing: 2px;'>SOLAR MATCH</h1>" +
                "<h2 style='color: #333; margin: 0;'>이메일 인증</h2>" +
                "</div>" +
                "<p class='info'>안녕하세요!<br>아래의 인증 코드를 입력하여 이메일 인증을 완료해주세요.</p>" +
                "<div class='code-box'>" +
                "<div class='code'>" + verificationCode + "</div>" +
                "</div>" +
                "<p class='info'>" +
                "• 이 코드는 <strong>3분간 유효</strong>합니다.<br>" +
                "• 본인이 요청하지 않은 경우, 이 이메일을 무시하셔도 됩니다.<br>" +
                "• 인증 코드를 타인에게 공유하지 마세요." +
                "</p>" +
                "<div class='footer'>" +
                "<p>© 2025 SolarMatch. All rights reserved.</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }

    
    private String generateVerificationCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000); // 6자리 숫자
        return String.valueOf(code);
    }
    
    @Transactional
    public boolean verifyCode(String email, String code) {
        Optional<EmailVerification> verificationOpt = 
                emailVerificationRepository.findByEmailAndCode(email, code);
        
        if (verificationOpt.isEmpty()) {
            log.warn("인증 실패: 이메일 또는 코드 불일치 - {}", email);
            return false;
        }
        
        EmailVerification verification = verificationOpt.get();
        
        // 만료 시간 확인
        if (LocalDateTime.now().isAfter(verification.getExpiresAt())) {
            log.warn("인증 실패: 코드 만료 - {}", email);
            emailVerificationRepository.delete(verification);
            return false;
        }
        
        // 이미 인증된 경우
        if (verification.getIsVerified()) {
            log.info("이미 인증된 이메일 - {}", email);
            return true;
        }
        
        // 인증 완료 처리
        verification.setIsVerified(true);
        emailVerificationRepository.save(verification);
        
        log.info("이메일 인증 완료 - {}", email);
        return true;
    }
    
    @Transactional
    public boolean isEmailVerified(String email) {
        return emailVerificationRepository.existsByEmailAndIsVerifiedTrue(email);
    }
    
    @Transactional
    public void cleanupExpiredVerifications() {
        emailVerificationRepository.deleteByExpiresAtBefore(LocalDateTime.now());
        log.info("만료된 인증 코드 정리 완료");
    }
    
    /**
     * 개발/디버깅용: 이메일로 저장된 인증 코드 조회
     */
    @Transactional(readOnly = true)
    public String getVerificationCodeForDebug(String email) {
        Optional<EmailVerification> verification = emailVerificationRepository.findByEmail(email);
        if (verification.isPresent()) {
            EmailVerification ev = verification.get();
            log.info("디버그: 이메일 {} 의 코드: {}, 만료시간: {}, 인증여부: {}", 
                    email, ev.getCode(), ev.getExpiresAt(), ev.getIsVerified());
            return ev.getCode();
        }
        return null;
    }
}


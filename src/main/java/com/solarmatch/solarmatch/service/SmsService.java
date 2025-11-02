package com.solarmatch.solarmatch.service;

import com.solarmatch.solarmatch.config.AwsSnsConfig;
import com.solarmatch.solarmatch.entity.SmsVerification;
import com.solarmatch.solarmatch.repository.SmsVerificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmsService {
    
    private final SmsVerificationRepository smsVerificationRepository;
    private final AwsSnsConfig awsSnsConfig;
    
    /**
     * SMS 인증 코드 전송
     * @param phoneNumber 전화번호 (010으로 시작하거나 +82 형식)
     * @return 성공 메시지
     */
    @Transactional
    public String sendVerificationSms(String phoneNumber) {
        try {
            // 전화번호 정규화 (010XXXXXXXX -> +8210XXXXXXXX)
            String normalizedPhoneNumber = normalizePhoneNumber(phoneNumber);
            
            // 기존 인증 코드 확인 및 삭제
            Optional<SmsVerification> existingVerification = smsVerificationRepository.findByPhoneNumber(normalizedPhoneNumber);
            existingVerification.ifPresent(smsVerificationRepository::delete);
            
            // 6자리 인증 코드 생성
            String code = generateVerificationCode();
            
            // 인증 정보 저장
            SmsVerification smsVerification = SmsVerification.builder()
                    .phoneNumber(normalizedPhoneNumber)
                    .code(code)
                    .build();
            
            smsVerificationRepository.save(smsVerification);
            
            // SMS 전송
            sendSms(normalizedPhoneNumber, code);
            
            log.info("SMS 인증 코드 전송 완료: {}", maskPhoneNumber(normalizedPhoneNumber));
            return "SMS 인증 코드가 전송되었습니다.";
            
        } catch (IllegalArgumentException e) {
            log.error("SMS 전송 실패 (잘못된 입력): {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("SMS 전송 실패: {}", e.getMessage(), e);
            throw new RuntimeException("SMS 전송에 실패했습니다: " + e.getMessage());
        }
    }
    
    /**
     * AWS SNS를 통한 SMS 전송
     */
    private void sendSms(String phoneNumber, String verificationCode) {
        try (SnsClient snsClient = awsSnsConfig.getSnsClient()) {
            
            String message = String.format("[SolarMatch] 인증번호: %s\n이 코드는 3분간 유효합니다.", verificationCode);
            
            // SMS 속성 설정
            Map<String, MessageAttributeValue> smsAttributes = new HashMap<>();
            
            // SMS 타입 설정 (Transactional: 중요한 메시지, Promotional: 마케팅)
            smsAttributes.put("AWS.SNS.SMS.SMSType", 
                MessageAttributeValue.builder()
                    .stringValue("Transactional")
                    .dataType("String")
                    .build());
            
            // 발신자 ID 설정 (일부 국가에서만 지원)
            smsAttributes.put("AWS.SNS.SMS.SenderID", 
                MessageAttributeValue.builder()
                    .stringValue(awsSnsConfig.getSenderId())
                    .dataType("String")
                    .build());
            
            // SMS 전송 요청
            PublishRequest request = PublishRequest.builder()
                    .message(message)
                    .phoneNumber(phoneNumber)
                    .messageAttributes(smsAttributes)
                    .build();
            
            PublishResponse response = snsClient.publish(request);
            log.info("SMS 전송 성공. Message ID: {}", response.messageId());
            
        } catch (SnsException e) {
            log.error("SNS SMS 전송 실패: {}", e.getMessage(), e);
            throw new RuntimeException("SMS 전송에 실패했습니다: " + e.awsErrorDetails().errorMessage());
        }
    }
    
    /**
     * 인증 코드 검증
     */
    @Transactional
    public boolean verifyCode(String phoneNumber, String code) {
        // 전화번호 정규화
        String normalizedPhoneNumber = normalizePhoneNumber(phoneNumber);
        
        Optional<SmsVerification> verificationOpt = 
                smsVerificationRepository.findByPhoneNumberAndCode(normalizedPhoneNumber, code);
        
        if (verificationOpt.isEmpty()) {
            log.warn("SMS 인증 실패: 전화번호 또는 코드 불일치 - {}", maskPhoneNumber(normalizedPhoneNumber));
            return false;
        }
        
        SmsVerification verification = verificationOpt.get();
        
        // 만료 시간 확인
        if (LocalDateTime.now().isAfter(verification.getExpiresAt())) {
            log.warn("SMS 인증 실패: 코드 만료 - {}", maskPhoneNumber(normalizedPhoneNumber));
            smsVerificationRepository.delete(verification);
            return false;
        }
        
        // 이미 인증된 경우
        if (verification.getIsVerified()) {
            log.info("이미 인증된 전화번호 - {}", maskPhoneNumber(normalizedPhoneNumber));
            return true;
        }
        
        // 인증 완료 처리
        verification.setIsVerified(true);
        smsVerificationRepository.save(verification);
        
        log.info("SMS 인증 완료 - {}", maskPhoneNumber(normalizedPhoneNumber));
        return true;
    }
    
    /**
     * 전화번호 인증 여부 확인
     */
    @Transactional(readOnly = true)
    public boolean isPhoneNumberVerified(String phoneNumber) {
        // 전화번호 정규화
        String normalizedPhoneNumber = normalizePhoneNumber(phoneNumber);
        return smsVerificationRepository.existsByPhoneNumberAndIsVerifiedTrue(normalizedPhoneNumber);
    }
    
    /**
     * 만료된 인증 코드 정리
     */
    @Transactional
    public void cleanupExpiredVerifications() {
        smsVerificationRepository.deleteByExpiresAtBefore(LocalDateTime.now());
        log.info("만료된 SMS 인증 코드 정리 완료");
    }
    
    /**
     * 6자리 인증 코드 생성
     */
    private String generateVerificationCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000); // 100000 ~ 999999
        return String.valueOf(code);
    }
    
    /**
     * 전화번호 정규화
     * 한국 전화번호를 국제 형식으로 변환
     * 예: 01062795026 -> +821062795026
     * 예: 010-6279-5026 -> +821062795026
     * 예: +821062795026 -> +821062795026 (그대로)
     */
    private String normalizePhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            throw new IllegalArgumentException("전화번호를 입력해주세요.");
        }
        
        // 공백과 하이픈 제거
        String cleaned = phoneNumber.replaceAll("[\\s-]", "");
        
        // 이미 국제 형식인 경우 (+82로 시작)
        if (cleaned.startsWith("+82")) {
            // +82 뒤에 0이 있으면 제거 (+8201012345678 -> +821012345678)
            if (cleaned.length() > 3 && cleaned.charAt(3) == '0') {
                cleaned = "+82" + cleaned.substring(4);
            }
            return cleaned;
        }
        
        // 한국 전화번호 형식 (010, 011, 016, 017, 018, 019로 시작)
        if (cleaned.matches("^01[0-9]\\d{7,8}$")) {
            // 010으로 시작하면 0을 제거하고 +82 추가
            return "+82" + cleaned.substring(1);
        }
        
        throw new IllegalArgumentException(
            "유효하지 않은 전화번호 형식입니다. (010XXXXXXXX 또는 +8210XXXXXXXX 형식으로 입력해주세요)");
    }
    
    /**
     * 전화번호 마스킹 (로그용)
     * 예: +821012345678 -> +8210****5678
     */
    private String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() < 8) {
            return phoneNumber;
        }
        
        int length = phoneNumber.length();
        String prefix = phoneNumber.substring(0, length - 8);
        String suffix = phoneNumber.substring(length - 4);
        
        return prefix + "****" + suffix;
    }
    
    /**
     * 개발/디버깅용: 전화번호로 저장된 인증 코드 조회
     */
    @Transactional(readOnly = true)
    public String getVerificationCodeForDebug(String phoneNumber) {
        // 전화번호 정규화
        String normalizedPhoneNumber = normalizePhoneNumber(phoneNumber);
        
        Optional<SmsVerification> verification = smsVerificationRepository.findByPhoneNumber(normalizedPhoneNumber);
        if (verification.isPresent()) {
            SmsVerification sv = verification.get();
            log.info("디버그: 전화번호 {} 의 코드: {}, 만료시간: {}, 인증여부: {}", 
                    maskPhoneNumber(normalizedPhoneNumber), sv.getCode(), sv.getExpiresAt(), sv.getIsVerified());
            return sv.getCode();
        }
        return null;
    }
}


package com.solarmatch.solarmatch.domain.sms.repository;

import com.solarmatch.solarmatch.domain.sms.entity.SmsVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface SmsVerificationRepository extends JpaRepository<SmsVerification, Long> {
    
    Optional<SmsVerification> findByPhoneNumber(String phoneNumber);
    
    Optional<SmsVerification> findTopByPhoneNumberOrderByCreatedAtDesc(String phoneNumber);
    
    Optional<SmsVerification> findByPhoneNumberAndCode(String phoneNumber, String code);
    
    boolean existsByPhoneNumberAndIsVerifiedTrue(String phoneNumber);
    
    void deleteByExpiresAtBefore(LocalDateTime dateTime);
}


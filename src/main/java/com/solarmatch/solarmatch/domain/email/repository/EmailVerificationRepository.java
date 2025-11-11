package com.solarmatch.solarmatch.domain.email.repository;

import com.solarmatch.solarmatch.domain.email.entity.EmailVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Integer> {
    
    Optional<EmailVerification> findByEmail(String email);
    
    Optional<EmailVerification> findTopByEmailOrderByCreatedAtDesc(String email);
    
    Optional<EmailVerification> findByEmailAndCode(String email, String code);
    
    void deleteByExpiresAtBefore(LocalDateTime dateTime);
    
    boolean existsByEmailAndIsVerifiedTrue(String email);
}


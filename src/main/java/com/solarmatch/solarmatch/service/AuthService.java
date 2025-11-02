package com.solarmatch.solarmatch.service;

import com.solarmatch.solarmatch.dto.FindAccountRequest;
import com.solarmatch.solarmatch.dto.FindAccountResponse;
import com.solarmatch.solarmatch.dto.SignupRequest;
import com.solarmatch.solarmatch.dto.SignupResponse;
import com.solarmatch.solarmatch.entity.User;
import com.solarmatch.solarmatch.repository.EmailVerificationRepository;
import com.solarmatch.solarmatch.repository.SmsVerificationRepository;
import com.solarmatch.solarmatch.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    
    private final UserRepository userRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    private final SmsVerificationRepository smsVerificationRepository;
    private final PasswordEncoder passwordEncoder;
    
    /**
     * 회원가입
     */
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        
        // 1. 비밀번호 검증
        validatePassword(request.getPassword());
        
        // 2. 이메일 중복 확인
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
        
        // 3. 이메일 인증 여부 확인
        // 최신 인증 레코드 조회 (이력이 여러 개일 수 있으므로 최신 것만)
        var emailVerification = emailVerificationRepository.findTopByEmailOrderByCreatedAtDesc(request.getEmail());
        if (emailVerification.isEmpty() || !emailVerification.get().getIsVerified()) {
            throw new IllegalArgumentException("이메일 인증이 완료되지 않았습니다.");
        }
        
        // 인증 유효 기간 확인 (10분)
        if (emailVerification.get().getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("이메일 인증이 만료되었습니다. 다시 인증해주세요.");
        }
        
        // 4. 전화번호 인증 여부 확인
        String phoneNumber = request.getPhone();
        
        // 최신 인증 레코드 조회 (이력이 여러 개일 수 있으므로 최신 것만)
        var phoneVerification = smsVerificationRepository.findTopByPhoneNumberOrderByCreatedAtDesc(phoneNumber);
        if (phoneVerification.isEmpty() || !phoneVerification.get().getIsVerified()) {
            throw new IllegalArgumentException("전화번호 인증이 완료되지 않았습니다.");
        }
        
        // 인증 유효 기간 확인 (10분)
        if (phoneVerification.get().getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("전화번호 인증이 만료되었습니다. 다시 인증해주세요.");
        }
        
        // 5. 비밀번호 암호화
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        
        // 6. 사용자 생성 (전화번호는 원본 형식 그대로 저장)
        User user = User.builder()
                .email(request.getEmail())
                .password(encodedPassword)
                .name(request.getName())
                .phone(phoneNumber)
                .provider(User.Provider.LOCAL)
                .isActive(true)
                .build();
        
        User savedUser = userRepository.save(user);
        
        log.info("회원가입 완료: email={}, name={}", savedUser.getEmail(), savedUser.getName());
        
        // 7. 응답 생성
        return SignupResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .name(savedUser.getName())
                .phone(savedUser.getPhone())
                .createdAt(savedUser.getCreatedAt())
                .build();
    }
    
    /**
     * 계정 찾기 (이름 + 휴대폰번호) - 여러 개 반환 가능
     */
    public List<FindAccountResponse> findAccount(FindAccountRequest request) {
        
        // 1. 입력값 검증
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("이름을 입력해주세요.");
        }
        
        if (request.getPhoneNumber() == null || request.getPhoneNumber().trim().isEmpty()) {
            throw new IllegalArgumentException("휴대폰번호를 입력해주세요.");
        }
        
        // 2. 휴대폰 인증 여부 확인
        var phoneVerification = smsVerificationRepository.findTopByPhoneNumberOrderByCreatedAtDesc(request.getPhoneNumber());
        if (phoneVerification.isEmpty() || !phoneVerification.get().getIsVerified()) {
            throw new IllegalArgumentException("휴대폰 인증이 완료되지 않았습니다.");
        }
        
        // 인증 유효 기간 확인 (10분)
        if (phoneVerification.get().getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("휴대폰 인증이 만료되었습니다. 다시 인증해주세요.");
        }
        
        // 3. 사용자 조회 (이름 + 휴대폰번호) - 여러 개 가능 (카카오/로컬)
        List<User> users = userRepository.findByNameAndPhone(
            request.getName().trim(), 
            request.getPhoneNumber().trim()
        );
        
        if (users.isEmpty()) {
            throw new IllegalArgumentException("일치하는 계정을 찾을 수 없습니다.");
        }
        
        // 4. 탈퇴하지 않은 계정만 필터링
        List<User> activeUsers = users.stream()
            .filter(user -> user.getDeletedAt() == null)
            .collect(Collectors.toList());
        
        if (activeUsers.isEmpty()) {
            throw new IllegalArgumentException("일치하는 계정을 찾을 수 없습니다. (모두 탈퇴한 계정)");
        }
        
        log.info("계정 찾기 완료: name={}, phone={}, count={}", 
            request.getName(), maskPhoneNumber(request.getPhoneNumber()), activeUsers.size());
        
        // 5. 응답 생성 (여러 개)
        return activeUsers.stream()
            .map(user -> FindAccountResponse.builder()
                .maskedEmail(maskEmail(user.getEmail()))
                .provider(user.getProvider().name())  // LOCAL, KAKAO (대문자)
                .createdAt(user.getCreatedAt())
                .build())
            .collect(Collectors.toList());
    }
    
    /**
     * 이메일 마스킹 처리
     * 예: test@example.com -> te**@example.com
     *     verylongemail@gmail.com -> very*****@gmail.com
     */
    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        
        String[] parts = email.split("@");
        String localPart = parts[0];  // @ 앞부분
        String domain = parts[1];     // @ 뒷부분
        
        int length = localPart.length();
        String masked;
        
        if (length <= 2) {
            // 2글자 이하: 전부 마스킹
            masked = "*".repeat(length);
        } else if (length <= 4) {
            // 3~4글자: 앞 2글자만 보여주기
            masked = localPart.substring(0, 2) + "*".repeat(length - 2);
        } else {
            // 5글자 이상: 앞 4글자만 보여주기
            masked = localPart.substring(0, 4) + "*".repeat(length - 4);
        }
        
        return masked + "@" + domain;
    }
    
    /**
     * 휴대폰번호 마스킹 (로그용)
     */
    private String maskPhoneNumber(String phone) {
        if (phone == null || phone.length() < 4) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
    
    /**
     * 비밀번호 검증
     * - 8~16자
     * - 영문 포함
     * - 숫자 포함
     * - 특수문자 포함
     */
    private void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("비밀번호를 입력해주세요.");
        }
        
        // 길이 검증 (8~16자)
        if (password.length() < 8 || password.length() > 16) {
            throw new IllegalArgumentException("비밀번호는 8~16자로 입력해주세요.");
        }
        
        // 영문 포함 검증
        if (!password.matches(".*[a-zA-Z].*")) {
            throw new IllegalArgumentException("비밀번호에 영문을 포함해주세요.");
        }
        
        // 숫자 포함 검증
        if (!password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("비밀번호에 숫자를 포함해주세요.");
        }
        
        // 특수문자 포함 검증
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) {
            throw new IllegalArgumentException("비밀번호에 특수문자를 포함해주세요.");
        }
    }
}


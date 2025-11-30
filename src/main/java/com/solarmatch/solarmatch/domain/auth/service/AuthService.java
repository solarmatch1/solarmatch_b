package com.solarmatch.solarmatch.domain.auth.service;

import com.solarmatch.solarmatch.domain.auth.dto.*;
import com.solarmatch.solarmatch.domain.auth.entity.PasswordResetToken;
import com.solarmatch.solarmatch.domain.auth.entity.RefreshToken;
import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.PasswordResetTokenRepository;
import com.solarmatch.solarmatch.domain.auth.repository.RefreshTokenRepository;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.domain.contract.dto.ContractCaseResponse;
import com.solarmatch.solarmatch.domain.contract.service.ContractService;
import com.solarmatch.solarmatch.domain.email.entity.EmailVerification;
import com.solarmatch.solarmatch.domain.email.repository.EmailVerificationRepository;
import com.solarmatch.solarmatch.domain.email.service.EmailService;
import com.solarmatch.solarmatch.domain.sms.entity.SmsVerification;
import com.solarmatch.solarmatch.domain.sms.service.SmsService;
import com.solarmatch.solarmatch.domain.image.repository.ImageRepository;
import com.solarmatch.solarmatch.domain.partner.dto.PartnerResponse;
import com.solarmatch.solarmatch.domain.partner.entity.Partner;
import com.solarmatch.solarmatch.domain.partner.repository.PartnerRepository;
import com.solarmatch.solarmatch.domain.sms.repository.SmsVerificationRepository;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    
    private final UserRepository userRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    private final SmsVerificationRepository smsVerificationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final PartnerRepository partnerRepository;
    private final ImageRepository imageRepository;
    private final KakaoOAuthService kakaoOAuthService;
    private final ContractService contractService;

    @Value("${app.frontend.reset-password-url:https://www.solarmatch.co.kr/reset-password}")
    private String resetPasswordBaseUrl;
    
    /**
     * 회원가입
     * - LOCAL: 로컬 회원가입 (비밀번호 필수)
     * - KAKAO: 카카오 회원가입 (socialId 필수, 비밀번호 불필요)
     */
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        
        // 1. provider 파싱 및 검증
        User.Provider provider;
        try {
            String providerStr = request.getProvider() != null ? request.getProvider().toUpperCase() : "LOCAL";
            provider = User.Provider.valueOf(providerStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("잘못된 가입 방법입니다. (LOCAL 또는 KAKAO만 가능)");
        }
        
        // 2. provider별 필수 필드 검증
        if (provider == User.Provider.KAKAO) {
            // 카카오 회원가입: socialId 필수, password 불필요
            if (request.getSocialId() == null || request.getSocialId().isEmpty()) {
                throw new IllegalArgumentException("카카오 회원가입 시 socialId는 필수입니다.");
            }
            // 카카오 ID 중복 확인
            if (userRepository.findBySocialIdAndProvider(request.getSocialId(), User.Provider.KAKAO).isPresent()) {
                throw new IllegalArgumentException("이미 가입된 카카오 계정입니다.");
            }
        } else {
            // 로컬 회원가입: password 필수
            if (request.getPassword() == null || request.getPassword().isEmpty()) {
                throw new IllegalArgumentException("비밀번호를 입력해주세요.");
            }
            // 비밀번호 검증
            validatePassword(request.getPassword());
        }
        
        // 3. 이메일 정규화 (소문자 변환 및 공백 제거)
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : null;
        if (normalizedEmail == null || normalizedEmail.isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해주세요.");
        }
        
        // 4. 이메일 중복 확인 (탈퇴한 회원 포함)
        if (userRepository.existsByEmail(normalizedEmail)) {
            // 탈퇴한 회원인지 확인
            Optional<User> existingUser = userRepository.findByEmail(normalizedEmail);
            if (existingUser.isPresent() && existingUser.get().getDeletedAt() != null) {
                throw new IllegalArgumentException("탈퇴한 회원의 이메일입니다. 다른 이메일을 사용해주세요.");
            }
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
        
        // 4-1. 전화번호 중복 확인 (탈퇴한 회원 포함)
        String phoneNumber = normalizePhoneNumber(request.getPhone());
        log.info("회원가입 전화번호 중복 체크 - phoneNumber: {}", phoneNumber);
        
        // DB에 저장된 전화번호는 이미 정규화된 형식이므로 직접 비교
        List<User> existingUsersByPhone = userRepository.findByPhone(phoneNumber);
        
        if (!existingUsersByPhone.isEmpty()) {
            // 활성화된 회원이 있는지 확인
            boolean hasActiveUser = existingUsersByPhone.stream()
                    .anyMatch(u -> u.getDeletedAt() == null);
            
            if (hasActiveUser) {
                log.warn("전화번호 중복 발견 (활성 회원) - phoneNumber: {}, count: {}", 
                        phoneNumber, existingUsersByPhone.size());
                throw new IllegalArgumentException("이미 가입된 휴대전화번호입니다.");
            } else {
                log.warn("전화번호 중복 발견 (탈퇴 회원만) - phoneNumber: {}, count: {}", 
                        phoneNumber, existingUsersByPhone.size());
                throw new IllegalArgumentException("탈퇴한 회원의 휴대전화번호입니다. 다른 번호를 사용해주세요.");
            }
        }
        
        log.info("전화번호 중복 체크 통과 - phoneNumber: {}", phoneNumber);
        
        // 5. 이메일 인증 여부 확인
        // 카카오 회원가입의 경우 인증 레코드가 없으면 자동 생성
        LocalDateTime now = LocalDateTime.now();
        int validMinutes = provider == User.Provider.KAKAO ? 30 : 10;
        
        var emailVerification = emailVerificationRepository.findTopByEmailOrderByCreatedAtDesc(normalizedEmail);
        
        // 카카오 회원가입이고 인증 레코드가 없으면 자동 생성
        if (provider == User.Provider.KAKAO && (emailVerification.isEmpty() || !emailVerification.get().getIsVerified())) {
            EmailVerification newEmailVerification = EmailVerification.builder()
                .email(normalizedEmail)
                .code("KAKAO")
                .isVerified(true)
                .createdAt(now)
                .expiresAt(now.plusMinutes(30))
                .build();
            emailVerificationRepository.save(newEmailVerification);
            emailVerification = Optional.of(newEmailVerification);
            log.info("카카오 회원가입: 이메일 인증 레코드 자동 생성 - email={}", normalizedEmail);
        } else if (emailVerification.isEmpty() || !emailVerification.get().getIsVerified()) {
            throw new IllegalArgumentException("이메일 인증이 완료되지 않았습니다.");
        }
        
        // 인증 유효 기간 확인 (카카오는 30분, 로컬은 10분)
        if (emailVerification.get().getCreatedAt().plusMinutes(validMinutes).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("이메일 인증이 만료되었습니다. 다시 인증해주세요.");
        }
        
        // 6. 전화번호 인증 여부 확인
        
        // 최신 인증 레코드 조회 (이력이 여러 개일 수 있으므로 최신 것만)
        var phoneVerification = smsVerificationRepository.findTopByPhoneNumberOrderByCreatedAtDesc(phoneNumber);
        
        // 카카오 회원가입이고 인증 레코드가 없으면 자동 생성
        if (provider == User.Provider.KAKAO && (phoneVerification.isEmpty() || !phoneVerification.get().getIsVerified())) {
            SmsVerification newPhoneVerification = SmsVerification.builder()
                .phoneNumber(phoneNumber)
                .code("KAKAO")
                .isVerified(true)
                .createdAt(now)
                .expiresAt(now.plusMinutes(30))
                .build();
            smsVerificationRepository.save(newPhoneVerification);
            phoneVerification = Optional.of(newPhoneVerification);
            log.info("카카오 회원가입: 전화번호 인증 레코드 자동 생성 - phone={}", phoneNumber);
        } else if (phoneVerification.isEmpty() || !phoneVerification.get().getIsVerified()) {
            throw new IllegalArgumentException("전화번호 인증이 완료되지 않았습니다.");
        }
        
        // 인증 유효 기간 확인 (카카오는 30분, 로컬은 10분)
        if (phoneVerification.get().getCreatedAt().plusMinutes(validMinutes).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("전화번호 인증이 만료되었습니다. 다시 인증해주세요.");
        }
        
        // 7. 비밀번호 처리 (로컬 회원가입만)
        String encodedPassword = null;
        if (provider == User.Provider.LOCAL) {
            encodedPassword = passwordEncoder.encode(request.getPassword());
        }
        
        // 8. 사용자 생성
        User.UserBuilder userBuilder = User.builder()
                .email(normalizedEmail)
                .password(encodedPassword)  // 카카오는 null
                .name(request.getName())
                .phone(phoneNumber)
                .provider(provider)  // 요청받은 provider로 설정
                .role(User.Role.USER)
                .isActive(true);
        
        // 카카오 회원가입인 경우 socialId 설정
        if (provider == User.Provider.KAKAO) {
            userBuilder.socialId(request.getSocialId());
        }
        
        User user = userBuilder.build();
        User savedUser = userRepository.save(user);
        
        log.info("회원가입 완료: userId={}, email={}, name={}, provider={}, socialId={}", 
                savedUser.getId(), savedUser.getEmail(), savedUser.getName(), 
                savedUser.getProvider(), savedUser.getSocialId());
        
        // 8. 응답 생성
        return SignupResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .name(savedUser.getName())
                .phone(savedUser.getPhone())
                .role(savedUser.getRole().name())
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
     * 비밀번호 재설정 이메일 발송
     */
    @Transactional
    public void requestPasswordReset(PasswordResetRequest request) {
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해주세요.");
        }

        // 이메일 정규화 (소문자 변환 및 공백 제거)
        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(() -> new IllegalArgumentException("이메일이 존재하지 않습니다."));

        if (user.getProvider() != User.Provider.LOCAL) {
            throw new IllegalArgumentException("소셜 로그인 계정은 비밀번호를 재설정할 수 없습니다.");
        }

        passwordResetTokenRepository.deleteByUserId(user.getId());
        passwordResetTokenRepository.deleteExpiredOrUsedTokens(LocalDateTime.now());

        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .userId(user.getId())
                .token(token)
                .expiresAt(LocalDateTime.now().plusMinutes(30))
                .build();
        passwordResetTokenRepository.save(resetToken);

        String resetLink = String.format("%s?token=%s", resetPasswordBaseUrl, token);

        emailService.sendPasswordResetEmail(email, resetLink);

        log.info("비밀번호 재설정 링크 발송: userId={}, email={}", user.getId(), email);
    }

    /**
     * 비밀번호 재설정 완료 처리
     */
    @Transactional
    public void resetPassword(PasswordResetConfirmRequest request) {
        if (request.getToken() == null || request.getToken().trim().isEmpty()) {
            throw new IllegalArgumentException("토큰이 필요합니다.");
        }

        validatePassword(request.getNewPassword());

        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getToken().trim())
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 토큰입니다."));

        if (Boolean.TRUE.equals(resetToken.getUsed())) {
            throw new IllegalArgumentException("이미 사용된 토큰입니다.");
        }

        if (resetToken.isExpired()) {
            passwordResetTokenRepository.delete(resetToken);
            throw new IllegalArgumentException("만료된 토큰입니다. 다시 요청해주세요.");
        }

        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetToken.markUsed();
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.findByUserId(user.getId()).ifPresent(refreshTokenRepository::delete);

        log.info("비밀번호 재설정 완료: userId={}, email={}", user.getId(), user.getEmail());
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
     * 로그인
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        return authenticate(request, null);
    }

    /**
     * 관리자 로그인
     */
    @Transactional
    public LoginResponse loginAdmin(LoginRequest request) {
        return authenticate(request, User.Role.ADMIN);
    }

    private LoginResponse authenticate(LoginRequest request, User.Role requiredRole) {
        
        // 1. 이메일로 사용자 조회 (공백 제거만, 대소문자는 DB에서 처리)
        String email = request.getEmail() != null ? request.getEmail().trim() : null;
        
        if (email == null || email.isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해주세요.");
        }
        
        log.info("로그인 시도: email={}", email);
        
        // 1. 이메일로 사용자 조회
        Optional<User> userOpt = userRepository.findByEmailAndDeletedAtIsNull(email);
        
        if (userOpt.isEmpty()) {
            log.warn("로그인 실패: 사용자를 찾을 수 없음 - email={}", email);
            throw new IllegalArgumentException("이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        
        User user = userOpt.get();
        log.info("사용자 조회 성공: userId={}, email={}, provider={}, role={}, isActive={}, hasPassword={}", 
                user.getId(), user.getEmail(), user.getProvider(), user.getRole(), 
                user.getIsActive(), user.getPassword() != null);
        
        // 2. 비밀번호 검증
        if (user.getPassword() == null) {
            log.warn("로그인 실패: 비밀번호가 설정되지 않음 - userId={}, email={}, provider={}", 
                    user.getId(), user.getEmail(), user.getProvider());
            throw new IllegalArgumentException("이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), user.getPassword());
        if (!passwordMatches) {
            log.warn("로그인 실패: 비밀번호 불일치 - userId={}, email={}", user.getId(), user.getEmail());
            throw new IllegalArgumentException("이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        
        // 3. LOCAL 계정만 로그인 가능 (카카오는 별도 처리)
        if (user.getProvider() != User.Provider.LOCAL) {
            log.warn("로그인 실패: LOCAL 계정이 아님 - userId={}, email={}, provider={}", 
                    user.getId(), user.getEmail(), user.getProvider());
            throw new IllegalArgumentException("해당 계정은 " + user.getProvider().name() + " 로그인이 필요합니다.");
        }

        // 4. 역할 검증 (관리자 전용 로그인 시)
        if (requiredRole != null && user.getRole() != requiredRole) {
            throw new IllegalArgumentException("관리자 계정이 아닙니다.");
        }
        if (requiredRole == null && user.getRole() == User.Role.ADMIN) {
            throw new IllegalArgumentException("관리자 로그인은 관리자 전용 경로를 이용해주세요.");
        }

        // 4. 계정 활성화 확인
        if (!user.getIsActive()) {
            throw new IllegalArgumentException("비활성화된 계정입니다. 관리자에게 문의해주세요.");
        }
        
        // 5. 액세스 토큰 및 리프레시 토큰 생성
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getEmail(), user.getRole().name());
        
        // 6. 리프레시 토큰 DB 저장 (기존 토큰이 있으면 업데이트, 없으면 생성)
        RefreshToken refreshTokenEntity = refreshTokenRepository.findByUserId(user.getId())
                .orElse(RefreshToken.builder()
                        .userId(user.getId())
                        .build());
        
        // 토큰 정보 업데이트
        refreshTokenEntity.setToken(refreshToken);
        refreshTokenEntity.setExpiresAt(LocalDateTime.now().plusDays(7));
        
        refreshTokenRepository.save(refreshTokenEntity);
        
        if (requiredRole == User.Role.ADMIN) {
            log.info("관리자 로그인 성공: email={}, userId={}", user.getEmail(), user.getId());
        } else {
            log.info("로그인 성공: email={}, userId={}", user.getEmail(), user.getId());
        }
        
        // 7. 응답 생성
        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().name())
                .build();
    }
    
    /**
     * 토큰 갱신
     */
    @Transactional
    public RefreshTokenResponse refreshAccessToken(RefreshTokenRequest request) {
        return refreshAccessTokenInternal(request, null);
    }

    /**
     * 관리자 토큰 갱신
     */
    @Transactional
    public RefreshTokenResponse refreshAdminAccessToken(RefreshTokenRequest request) {
        return refreshAccessTokenInternal(request, User.Role.ADMIN);
    }

    private RefreshTokenResponse refreshAccessTokenInternal(RefreshTokenRequest request, User.Role requiredRole) {
        
        String refreshToken = request.getRefreshToken();
        
        // 1. 리프레시 토큰 유효성 검증
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new IllegalArgumentException("유효하지 않은 리프레시 토큰입니다.");
        }
        
        // 2. 리프레시 토큰 타입 확인
        if (!"refresh".equals(jwtUtil.getTokenType(refreshToken))) {
            throw new IllegalArgumentException("리프레시 토큰이 아닙니다.");
        }
        
        // 3. DB에서 리프레시 토큰 조회
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 리프레시 토큰입니다."));
        
        // 4. 만료 여부 확인
        if (storedToken.isExpired()) {
            refreshTokenRepository.delete(storedToken);
            throw new IllegalArgumentException("만료된 리프레시 토큰입니다. 다시 로그인해주세요.");
        }
        
        // 5. 사용자 정보 조회
        User user = userRepository.findById(storedToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        if (requiredRole != null && user.getRole() != requiredRole) {
            throw new IllegalArgumentException("관리자 리프레시 토큰이 아닙니다.");
        }
        
        // 6. 새로운 액세스 토큰 생성
        String newAccessToken = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        
        if (requiredRole == User.Role.ADMIN) {
            log.info("관리자 액세스 토큰 갱신 완료: userId={}, email={}", user.getId(), user.getEmail());
        } else {
            log.info("액세스 토큰 갱신 완료: userId={}, email={}", user.getId(), user.getEmail());
        }
        
        // 7. 응답 생성
        return RefreshTokenResponse.builder()
                .accessToken(newAccessToken)
                .tokenType("Bearer")
                .build();
    }
    
    /**
     * 로그아웃
     */
    @Transactional
    public void logout(Integer userId) {
        
        // 1. 리프레시 토큰 삭제
        refreshTokenRepository.findByUserId(userId)
                .ifPresent(refreshTokenRepository::delete);
        
        log.info("로그아웃 완료: userId={}", userId);
    }
    
    /**
     * 내 정보 조회
     */
    public UserInfoResponse getUserInfo(Integer userId) {
        
        // 1. 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        
        // 2. 탈퇴한 계정 확인
        if (user.getDeletedAt() != null) {
            throw new IllegalArgumentException("탈퇴한 계정입니다.");
        }
        
        // 3. 파트너 정보 조회 (있는 경우)
        Optional<Partner> partnerOptional = partnerRepository.findByUserIdAndDeletedAtIsNull(userId);
        PartnerResponse partnerResponse = partnerOptional
                .map(this::toPartnerResponse)
                .orElse(null);
        
        // 4. 파트너 지원 상태 설정
        String partnerStatus = partnerOptional
                .map(partner -> partner.getStatus().name())
                .orElse(null);
        
        // 5. 역할 결정 (파트너가 승인된 경우에만 PARTNER로 설정)
        String role = user.getRole().name();
        
        // ADMIN 역할은 항상 유지
        if (user.getRole() == User.Role.ADMIN) {
            role = User.Role.ADMIN.name();
        } else if (partnerOptional.isPresent()) {
            Partner partner = partnerOptional.get();
            // 파트너가 승인된 경우에만 PARTNER 역할로 설정
            if (partner.getStatus() == Partner.Status.APPROVED) {
                role = User.Role.PARTNER.name();
            } else {
                // PENDING이나 REJECTED인 경우 USER 역할 유지
                role = User.Role.USER.name();
            }
        }
        
        // 6. 파트너인 경우 최신 시공사례 3개 조회
        List<ContractCaseResponse> recentContractCases = null;
        if (partnerOptional.isPresent() && role.equals(User.Role.PARTNER.name())) {
            Partner partner = partnerOptional.get();
            recentContractCases = contractService.getRecentContractCasesByPartner(partner.getId(), 3);
            log.info("파트너 시공사례 조회 완료 - partnerId={}, count={}", 
                    partner.getId(), recentContractCases != null ? recentContractCases.size() : 0);
        }
        
        // 7. 응답 생성
        return UserInfoResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .phone(user.getPhone())
                .provider(user.getProvider().name())
                .role(role)
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .partnerStatus(partnerStatus)
                .partner(partnerResponse)
                .recentContractCases(recentContractCases)
                .build();
    }
    
    /**
     * Partner Entity를 PartnerResponse로 변환 (로고 이미지 URL 포함)
     */
    private PartnerResponse toPartnerResponse(Partner partner) {
        final String[] logoUrl = {null};
        if (partner.getLogoImageId() != null) {
            imageRepository.findByIdAndDeletedAtIsNull(partner.getLogoImageId())
                    .ifPresent(image -> logoUrl[0] = image.getUrl());
        }

        return PartnerResponse.builder()
                .userId(partner.getUser().getId())
                .companyName(partner.getCompanyName())
                .baseAddress(partner.getBaseAddress())
                .detailAddress(partner.getDetailAddress())
                .logoUrl(logoUrl[0])
                .phone(partner.getPhone())
                .representativeName(partner.getRepresentativeName())
                .companyEmail(partner.getCompanyEmail())
                .experienceYears(partner.getExperienceYears())
                .serviceAreas(partner.getServiceAreas())
                .companyIntroduction(partner.getCompanyIntroduction())
                .status(partner.getStatus().name())
                .createdAt(partner.getCreatedAt())
                .updatedAt(partner.getUpdatedAt())
                .build();
    }
    
    /**
     * 회원 탈퇴 (사용자 본인)
     */
    @Transactional
    public void deleteAccount(Integer userId) {
        // 1. 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        
        // 2. 이미 탈퇴한 계정인지 확인
        if (user.getDeletedAt() != null) {
            throw new IllegalArgumentException("이미 탈퇴한 계정입니다.");
        }
        
        // 3. 관리자 계정은 탈퇴 불가
        if (user.getRole() == User.Role.ADMIN) {
            throw new IllegalArgumentException("관리자 계정은 탈퇴할 수 없습니다.");
        }
        
        // 4. 탈퇴 처리 (소프트 삭제)
        user.delete();
        userRepository.save(user);
        
        // 5. 관련 데이터 정리
        // 리프레시 토큰 삭제
        refreshTokenRepository.findByUserId(userId).ifPresent(refreshTokenRepository::delete);
        
        // 비밀번호 재설정 토큰 삭제
        passwordResetTokenRepository.deleteByUserId(userId);
        
        log.info("회원 탈퇴 완료: userId={}, email={}", userId, user.getEmail());
    }
    
    /**
     * 카카오 로그인/회원가입 처리
     * - 기존 사용자: 로그인 처리
     * - 신규 사용자: 회원가입 정보 반환 (회원가입 폼에 자동 채우기)
     */
    @Transactional
    public Object kakaoAuth(String code) {
        // 1. 카카오 인증 코드로 액세스 토큰 발급
        String kakaoAccessToken = kakaoOAuthService.getAccessToken(code);
        
        // 2. 카카오 사용자 정보 조회
        KakaoUserInfoResponse kakaoUserInfo = kakaoOAuthService.getUserInfo(kakaoAccessToken);
        
        // 3. 카카오 ID로 사용자 조회
        String socialId = String.valueOf(kakaoUserInfo.getId());
        String rawEmail = kakaoUserInfo.getKakaoAccount() != null ? kakaoUserInfo.getKakaoAccount().getEmail() : null;
        // 이메일 정규화 (소문자 변환 및 공백 제거)
        String email = rawEmail != null ? rawEmail.trim().toLowerCase() : null;
        // 이름 (name) 필드 사용 (필수 동의 항목, 닉네임은 사용 안 함)
        String name = kakaoUserInfo.getKakaoAccount() != null ? kakaoUserInfo.getKakaoAccount().getName() : null;
        String phone = kakaoUserInfo.getKakaoAccount() != null ? kakaoUserInfo.getKakaoAccount().getPhoneNumber() : null;
        
        Optional<User> existingUser = userRepository.findBySocialIdAndProvider(socialId, User.Provider.KAKAO);
        
        // 4. 기존 사용자면 로그인 처리
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            
            // 계정 활성화 확인
            if (!user.getIsActive()) {
                throw new IllegalArgumentException("비활성화된 계정입니다.");
            }
            
            // JWT 토큰 생성
            String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
            String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getEmail(), user.getRole().name());
            
            // 리프레시 토큰 저장
            refreshTokenRepository.findByUserId(user.getId())
                .ifPresentOrElse(
                    existing -> {
                        existing.setToken(refreshToken);
                        existing.setExpiresAt(LocalDateTime.now().plusDays(7));
                        refreshTokenRepository.save(existing);
                    },
                    () -> {
                        RefreshToken newToken = RefreshToken.builder()
                            .userId(user.getId())
                            .token(refreshToken)
                            .expiresAt(LocalDateTime.now().plusDays(7))
                            .build();
                        refreshTokenRepository.save(newToken);
                    }
                );
            
            log.info("카카오 로그인 성공: userId={}, email={}", user.getId(), user.getEmail());
            
            return LoginResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .role(user.getRole().name())
                .build();
        }
        
        // 5. 신규 사용자면 회원가입 정보 반환
        // 이메일과 전화번호 인증 처리 (카카오에서 가져온 정보이므로 인증된 것으로 처리)
        LocalDateTime now = LocalDateTime.now();
        
        if (email != null && !email.isEmpty()) {
            // 이메일 인증 레코드 생성 (인증 완료 상태)
            // 주의: expiresAt을 충분히 길게 설정 (회원가입 API는 createdAt + 10분을 체크)
            EmailVerification emailVerification = EmailVerification.builder()
                .email(email)
                .code("KAKAO")  // 카카오 인증 표시 (6자 이내)
                .isVerified(true)
                .createdAt(now)
                .expiresAt(now.plusMinutes(30))  // 30분 후 만료 (충분한 시간 확보)
                .build();
            emailVerificationRepository.save(emailVerification);
            log.info("카카오 이메일 인증 레코드 생성: email={}, isVerified=true", email);
        }
        
        String normalizedPhone = null;
        if (phone != null && !phone.isEmpty()) {
            // 전화번호 정규화 (카카오에서 받은 형식을 통일된 형식으로 변환)
            try {
                normalizedPhone = normalizePhoneNumber(phone);
                
                // 전화번호 인증 레코드 생성 (인증 완료 상태, 정규화된 형식으로 저장)
                // 주의: expiresAt을 충분히 길게 설정 (회원가입 API는 createdAt + 10분을 체크)
                SmsVerification smsVerification = SmsVerification.builder()
                    .phoneNumber(normalizedPhone)  // 정규화된 형식으로 저장
                    .code("KAKAO")  // 카카오 인증 표시 (6자 이내)
                    .isVerified(true)
                    .createdAt(now)
                    .expiresAt(now.plusMinutes(30))  // 30분 후 만료 (충분한 시간 확보)
                    .build();
                smsVerificationRepository.save(smsVerification);
                log.info("카카오 전화번호 인증 레코드 생성: original={}, normalized={}, isVerified=true", phone, normalizedPhone);
            } catch (IllegalArgumentException e) {
                log.error("카카오 전화번호 정규화 실패: phone={}, error={}", phone, e.getMessage());
                // 정규화 실패 시 인증 레코드 생성 불가 → 회원가입 시 오류 발생
                // 프론트엔드에서 전화번호를 수정하도록 안내 필요
                throw new IllegalArgumentException("카카오 전화번호 형식이 올바르지 않습니다: " + e.getMessage());
            }
        }
        
        log.info("카카오 회원가입 정보 반환: socialId={}, email={}, name={}, phone={}", socialId, email, name, normalizedPhone);
        
        return KakaoSignupInfoResponse.builder()
            .socialId(socialId)  // 회원가입 시 필수
            .email(email)
            .phone(normalizedPhone != null ? normalizedPhone : phone)  // 정규화된 전화번호 또는 원본
            .name(name != null ? name : "카카오사용자")
            .emailVerified(email != null && !email.isEmpty())
            .phoneVerified(normalizedPhone != null && !normalizedPhone.isEmpty())
            .build();
    }
    
    /**
     * 전화번호 정규화 (010 형식으로 통일)
     * 모든 전화번호를 010XXXXXXXX 형식으로 변환
     * 예: 01012345678 -> 01012345678
     * 예: 010-1234-5678 -> 01012345678
     * 예: +82 10-1234-5678 -> 01012345678
     * 예: +821012345678 -> 01012345678
     */
    private String normalizePhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            throw new IllegalArgumentException("전화번호를 입력해주세요.");
        }
        
        // 공백과 하이픈 제거
        String cleaned = phoneNumber.replaceAll("[\\s-]", "");
        
        // 이미 국제 형식인 경우 (+82로 시작)
        if (cleaned.startsWith("+82")) {
            // +82 제거
            String withoutCountryCode = cleaned.substring(3);
            // +82 뒤에 0이 있으면 그대로, 없으면 0 추가
            if (withoutCountryCode.startsWith("10") || withoutCountryCode.startsWith("11") || 
                withoutCountryCode.startsWith("16") || withoutCountryCode.startsWith("17") ||
                withoutCountryCode.startsWith("18") || withoutCountryCode.startsWith("19")) {
                return "0" + withoutCountryCode;
            }
            // 이미 0으로 시작하면 그대로
            if (withoutCountryCode.startsWith("0")) {
                return withoutCountryCode;
            }
        }
        
        // 한국 전화번호 형식 (010, 011, 016, 017, 018, 019로 시작)
        if (cleaned.matches("^01[0-9]\\d{7,8}$")) {
            return cleaned;
        }
        
        throw new IllegalArgumentException(
            "유효하지 않은 전화번호 형식입니다. (010XXXXXXXX 또는 +8210XXXXXXXX 형식으로 입력해주세요)");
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

    /**
     * 비밀번호 변경 (현재 비밀번호 확인 후 변경)
     */
    @Transactional
    public void changePassword(Integer userId, String currentPassword, String newPassword) {
        // 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        
        // 탈퇴한 계정 확인
        if (user.getDeletedAt() != null) {
            throw new IllegalArgumentException("탈퇴한 계정입니다.");
        }
        
        // 카카오 로그인 사용자는 비밀번호가 없음
        if (user.getProvider() == User.Provider.KAKAO) {
            throw new IllegalArgumentException("카카오 로그인 사용자는 비밀번호를 변경할 수 없습니다.");
        }
        
        // 현재 비밀번호 확인
        if (user.getPassword() == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 올바르지 않습니다.");
        }
        
        // 새 비밀번호가 현재 비밀번호와 동일한지 확인
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("새 비밀번호는 현재 비밀번호와 달라야 합니다.");
        }
        
        // 새 비밀번호 검증
        validatePassword(newPassword);
        
        // 비밀번호 변경
        String encodedNewPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedNewPassword);
        userRepository.save(user);
        
        log.info("비밀번호 변경 완료 - userId: {}", userId);
    }
}


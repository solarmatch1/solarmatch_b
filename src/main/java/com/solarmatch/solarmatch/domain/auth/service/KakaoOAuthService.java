package com.solarmatch.solarmatch.domain.auth.service;

import com.solarmatch.solarmatch.domain.auth.dto.KakaoTokenResponse;
import com.solarmatch.solarmatch.domain.auth.dto.KakaoUserInfoResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class KakaoOAuthService {
    
    @Value("${kakao.client-id}")
    private String clientId;
    
    @Value("${kakao.client-secret}")
    private String clientSecret;
    
    @Value("${kakao.redirect-uri}")
    private String redirectUri;
    
    @Value("${kakao.token-uri}")
    private String tokenUri;
    
    @Value("${kakao.user-info-uri}")
    private String userInfoUri;
    
    private final RestTemplate restTemplate = new RestTemplate();
    
    /**
     * 카카오 인증 코드로 액세스 토큰 발급
     */
    public String getAccessToken(String code) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "authorization_code");
        params.add("client_id", clientId);
        params.add("redirect_uri", redirectUri);
        params.add("code", code);
        params.add("client_secret", clientSecret);
        
        // 디버깅용 로그 (민감 정보는 마스킹)
        log.info("카카오 토큰 발급 요청 - client_id: {}, redirect_uri: {}, code: {}...", 
                clientId != null ? clientId.substring(0, Math.min(10, clientId.length())) + "..." : "null",
                redirectUri,
                code != null && code.length() > 10 ? code.substring(0, 10) + "..." : code);
        
        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);
        
        try {
            ResponseEntity<KakaoTokenResponse> response = restTemplate.postForEntity(
                tokenUri, request, KakaoTokenResponse.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                KakaoTokenResponse tokenResponse = response.getBody();
                if (tokenResponse.getAccessToken() != null) {
                    log.info("카카오 액세스 토큰 발급 성공");
                    return tokenResponse.getAccessToken();
                }
            }
            
            log.error("카카오 토큰 발급 실패 - Status: {}, Body: {}", 
                    response.getStatusCode(), response.getBody());
            throw new RuntimeException("카카오 토큰 발급 실패: " + response.getStatusCode());
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            log.error("카카오 토큰 발급 실패 (HTTP 에러) - Status: {}, Response: {}", 
                    e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("카카오 로그인에 실패했습니다: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            log.error("카카오 토큰 발급 실패: {}", e.getMessage(), e);
            throw new RuntimeException("카카오 로그인에 실패했습니다: " + e.getMessage(), e);
        }
    }
    
    /**
     * 카카오 액세스 토큰으로 사용자 정보 조회
     */
    public KakaoUserInfoResponse getUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        try {
            // 카카오 사용자 정보 API 호출 (property_keys 파라미터 추가하여 닉네임 포함)
            String urlWithParams = userInfoUri + "?property_keys=[\"kakao_account.profile.nickname\",\"kakao_account.email\",\"kakao_account.phone_number\"]";
            log.info("카카오 사용자 정보 조회 URL: {}", urlWithParams);
            
            ResponseEntity<KakaoUserInfoResponse> response = restTemplate.exchange(
                urlWithParams,
                HttpMethod.GET,
                request,
                KakaoUserInfoResponse.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                KakaoUserInfoResponse userInfo = response.getBody();
                if (userInfo.getId() != null) {
                    // 디버깅용 로그 - 카카오에서 받은 정보 확인
                    if (userInfo.getKakaoAccount() != null) {
                        log.info("카카오 사용자 정보 조회 성공: id={}, email={}, name={}, phone={}, profile={}, nickname={}", 
                                userInfo.getId(),
                                userInfo.getKakaoAccount().getEmail(),
                                userInfo.getKakaoAccount().getName(),
                                userInfo.getKakaoAccount().getPhoneNumber(),
                                userInfo.getKakaoAccount().getProfile() != null ? "있음" : "없음",
                                userInfo.getKakaoAccount().getProfile() != null ? userInfo.getKakaoAccount().getProfile().getNickname() : "null");
                    } else {
                        log.info("카카오 사용자 정보 조회 성공: id={}, kakaoAccount=null", userInfo.getId());
                    }
                    return userInfo;
                }
            }
            
            throw new RuntimeException("카카오 사용자 정보 조회 실패: " + response.getStatusCode());
        } catch (Exception e) {
            log.error("카카오 사용자 정보 조회 실패: {}", e.getMessage(), e);
            throw new RuntimeException("카카오 사용자 정보를 가져올 수 없습니다: " + e.getMessage(), e);
        }
    }
}


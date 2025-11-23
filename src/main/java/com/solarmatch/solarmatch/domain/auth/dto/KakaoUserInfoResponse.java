package com.solarmatch.solarmatch.domain.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class KakaoUserInfoResponse {
    private Long id;

    @JsonProperty("kakao_account")
    private KakaoAccount kakaoAccount;

    @Data
    public static class KakaoAccount {
        private String email;
        private String name;  // 이름 (필수 동의 항목)
        private Profile profile;
        
        @JsonProperty("phone_number")
        private String phoneNumber;

        @Data
        public static class Profile {
            private String nickname;
            
            @JsonProperty("profile_image_url")
            private String profileImageUrl;
        }
    }
}


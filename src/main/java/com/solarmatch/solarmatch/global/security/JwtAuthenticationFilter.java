package com.solarmatch.solarmatch.global.security;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import com.solarmatch.solarmatch.domain.auth.repository.UserRepository;
import com.solarmatch.solarmatch.global.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        try {
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            String token = authHeader.substring(7);
            if (!jwtUtil.validateToken(token)) {
                log.debug("JWT 유효성 검증 실패");
                filterChain.doFilter(request, response);
                return;
            }

            if (!"access".equals(jwtUtil.getTokenType(token))) {
                log.debug("액세스 토큰이 아닌 요청: type={}", jwtUtil.getTokenType(token));
                filterChain.doFilter(request, response);
                return;
            }

            Integer userId = jwtUtil.getUserIdFromToken(token);
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                log.debug("토큰 사용자 정보 없음: userId={}", userId);
                filterChain.doFilter(request, response);
                return;
            }

            User user = userOptional.get();
            if (user.getDeletedAt() != null || !Boolean.TRUE.equals(user.getIsActive())) {
                log.debug("비활성/삭제된 사용자 토큰: userId={}", userId);
                filterChain.doFilter(request, response);
                return;
            }

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                String role = user.getRole().name();
                UserDetails principal = org.springframework.security.core.userdetails.User
                        .withUsername(user.getEmail())
                        .password("")
                        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + role)))
                        .accountLocked(false)
                        .disabled(false)
                        .build();

                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        principal.getAuthorities()
                );
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        } catch (Exception e) {
            log.error("JWT 인증 필터 처리 중 오류", e);
        }

        filterChain.doFilter(request, response);
    }
}

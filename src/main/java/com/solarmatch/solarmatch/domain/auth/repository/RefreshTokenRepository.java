package com.solarmatch.solarmatch.domain.auth.repository;

import com.solarmatch.solarmatch.domain.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Integer> {

    Optional<RefreshToken> findByToken(String token);

    Optional<RefreshToken> findByUserId(Integer userId);

    void deleteByUserId(Integer userId);

    void deleteByExpiresAtBefore(LocalDateTime now);
}


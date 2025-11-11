package com.solarmatch.solarmatch.domain.auth.repository;

import com.solarmatch.solarmatch.domain.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    
    Optional<User> findByEmail(String email);
    
    Optional<User> findBySocialIdAndProvider(String socialId, User.Provider provider);
    
    boolean existsByEmail(String email);
    
    Optional<User> findByEmailAndDeletedAtIsNull(String email);
    
    // 이름과 전화번호로 조회 (여러 개 가능 - 카카오/로컬)
    List<User> findByNameAndPhone(String name, String phone);
}


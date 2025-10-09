package com.solarmatch.solarmatch.repository;

import com.solarmatch.solarmatch.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    
    Optional<User> findByEmail(String email);
    
    Optional<User> findBySocialIdAndProvider(String socialId, User.Provider provider);
    
    boolean existsByEmail(String email);
    
    Optional<User> findByEmailAndDeletedAtIsNull(String email);
}


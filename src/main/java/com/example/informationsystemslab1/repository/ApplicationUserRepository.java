package com.example.informationsystemslab1.repository;

import com.example.informationsystemslab1.entity.ApplicationUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ApplicationUserRepository extends JpaRepository<ApplicationUser, Long> {

    Optional<ApplicationUser> findByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM ApplicationUser u WHERE u.id = :id")
    Optional<ApplicationUser> findByIdForPromotion(@Param("id") Long id);

    boolean existsByUsername(String username);
}

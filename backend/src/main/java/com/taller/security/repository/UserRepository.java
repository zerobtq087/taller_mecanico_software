package com.taller.security.repository;

import com.taller.security.model.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByPasswordResetToken(String passwordResetToken);

    boolean existsByEmail(String email);

    @Query("""
            select u from User u
            where :isManager = true or not exists (
                select r from User managed join managed.roles r
                where managed = u and r = com.taller.security.model.Role.GERENTE
            )
            """)
    Page<User> findVisibleForAdministration(boolean isManager, Pageable pageable);
}

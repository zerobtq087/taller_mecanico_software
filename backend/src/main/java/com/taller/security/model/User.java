package com.taller.security.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_email", columnNames = "email")
})
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 40)
    private Set<Role> roles = EnumSet.of(Role.AUXILIAR);

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(length = 96)
    private String passwordResetToken;

    private Instant passwordResetExpiresAt;

    @Column(length = 96)
    private String loginVerificationCode;
    private Instant loginVerificationExpiresAt;
    private Integer loginVerificationAttempts = 0;
    private Integer loginVerificationResends = 0;
    private Instant loginVerificationSentAt;

    @Column(nullable = false)
    private long sessionVersion;

    private Instant passwordChangedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Set<Role> getRoles() {
        return roles;
    }

    public void setRoles(Set<Role> roles) {
        this.roles = roles;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getPasswordResetToken() {
        return passwordResetToken;
    }

    public void setPasswordResetToken(String passwordResetToken) {
        this.passwordResetToken = passwordResetToken;
    }

    public Instant getPasswordResetExpiresAt() {
        return passwordResetExpiresAt;
    }

    public void setPasswordResetExpiresAt(Instant passwordResetExpiresAt) {
        this.passwordResetExpiresAt = passwordResetExpiresAt;
    }
    public String getLoginVerificationCode() { return loginVerificationCode; }
    public void setLoginVerificationCode(String loginVerificationCode) { this.loginVerificationCode = loginVerificationCode; }
    public Instant getLoginVerificationExpiresAt() { return loginVerificationExpiresAt; }
    public void setLoginVerificationExpiresAt(Instant loginVerificationExpiresAt) { this.loginVerificationExpiresAt = loginVerificationExpiresAt; }
    public Integer getLoginVerificationAttempts() { return loginVerificationAttempts; }
    public void setLoginVerificationAttempts(Integer loginVerificationAttempts) { this.loginVerificationAttempts = loginVerificationAttempts; }
    public Integer getLoginVerificationResends() { return loginVerificationResends; }
    public void setLoginVerificationResends(Integer loginVerificationResends) { this.loginVerificationResends = loginVerificationResends; }
    public Instant getLoginVerificationSentAt() { return loginVerificationSentAt; }
    public void setLoginVerificationSentAt(Instant loginVerificationSentAt) { this.loginVerificationSentAt = loginVerificationSentAt; }

    public long getSessionVersion() {
        return sessionVersion;
    }

    public void incrementSessionVersion() {
        sessionVersion++;
    }

    public Instant getPasswordChangedAt() {
        return passwordChangedAt;
    }

    public void setPasswordChangedAt(Instant passwordChangedAt) {
        this.passwordChangedAt = passwordChangedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

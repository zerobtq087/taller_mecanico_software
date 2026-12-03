package com.taller.security.service;

import com.taller.security.dto.AuthDtos;
import com.taller.security.dto.AuthDtos.UserResponse;
import com.taller.security.model.Role;
import com.taller.security.model.User;
import com.taller.security.repository.UserRepository;
import com.taller.security.security.JwtService;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.taller.security.dto.UserDtos.AdminPasswordResetRequest;
import com.taller.security.dto.UserDtos.UpdateUserRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final MailNotificationService mailNotificationService;
    private final boolean exposeResetToken;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            LoginAttemptService loginAttemptService,
            MailNotificationService mailNotificationService,
            @org.springframework.beans.factory.annotation.Value("${app.security.expose-reset-token:false}") boolean exposeResetToken
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
        this.mailNotificationService = mailNotificationService;
        this.exposeResetToken = exposeResetToken;
    }

    @Transactional
    public UserResponse createUser(AuthDtos.RegisterRequest request, Set<Role> roles, Authentication actor) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("El correo ya esta registrado");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(Instant.now());
        user.setRoles(resolveAllowedRoles(roles, actor));
        userRepository.save(user);
        return toResponse(user);
    }

    @Transactional
    public AuthDtos.LoginStartResponse login(AuthDtos.LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        loginAttemptService.assertAllowed(email);
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException exception) {
            loginAttemptService.registerFailure(email);
            throw new org.springframework.security.authentication.BadCredentialsException("Correo o contraseña inválidos");
        }
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();
        issueVerificationCode(user);
        return new AuthDtos.LoginStartResponse("Revisa tu correo e ingresa el código de 6 dígitos.", true);
    }

    @Transactional
    public AuthDtos.AuthResponse verifyLogin(AuthDtos.LoginVerificationRequest request) {
        String email = request.email().trim().toLowerCase();
        loginAttemptService.assertAllowed(email);
        User user = userRepository.findByEmail(email).orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Código inválido"));
        if (user.getLoginVerificationExpiresAt() == null || user.getLoginVerificationExpiresAt().isBefore(Instant.now())
                || user.getLoginVerificationCode() == null) {
            throw new IllegalArgumentException("El código expiró. Solicita uno nuevo.");
        }
        if (user.getLoginVerificationAttempts() >= 5 || !passwordEncoder.matches(request.code(), user.getLoginVerificationCode())) {
            user.setLoginVerificationAttempts(user.getLoginVerificationAttempts() + 1);
            loginAttemptService.registerFailure(email);
            throw new org.springframework.security.authentication.BadCredentialsException("Código inválido");
        }
        user.setLoginVerificationCode(null); user.setLoginVerificationExpiresAt(null); user.setLoginVerificationAttempts(0); user.setLoginVerificationResends(0);
        loginAttemptService.clear(email);
        return new AuthDtos.AuthResponse(jwtService.generate(user), toResponse(user));
    }

    @Transactional
    public AuthDtos.LoginStartResponse resendVerificationCode(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("No hay una verificación pendiente"));
        if (user.getLoginVerificationCode() == null || user.getLoginVerificationExpiresAt() == null || user.getLoginVerificationExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Inicia sesión nuevamente para solicitar un código.");
        }
        if (user.getLoginVerificationResends() >= 3) throw new IllegalArgumentException("Alcanzaste el límite de reenvíos. Intenta más tarde.");
        issueVerificationCode(user);
        user.setLoginVerificationResends(user.getLoginVerificationResends() + 1);
        return new AuthDtos.LoginStartResponse("Enviamos un código nuevo a tu correo.", true);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Authentication actor, Pageable pageable) {
        boolean isManager = actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_GERENTE"::equals);
        return userRepository.findVisibleForAdministration(isManager, pageable).map(this::toResponse);
    }

    @Transactional
    public UserResponse updateRoles(Long id, Set<Role> roles) {
        User user = userRepository.findById(id).orElseThrow();
        user.setRoles(roles == null || roles.isEmpty() ? EnumSet.of(Role.AUXILIAR) : EnumSet.copyOf(roles));
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request, Authentication actor) {
        User user = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        ensureActorCanManage(actor, user, request.roles());
        String email = request.email().trim().toLowerCase();
        userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new IllegalArgumentException("El correo ya esta registrado"); });
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setRoles(EnumSet.copyOf(request.roles()));
        user.setEnabled(request.enabled());
        // Revoca la sesión vigente cuando cambian datos que impactan autorización o identidad.
        user.incrementSessionVersion();
        return toResponse(user);
    }

    @Transactional
    public void resetPasswordByAdministrator(Long id, AdminPasswordResetRequest request, Authentication actor) {
        User user = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        ensureActorCanManage(actor, user, user.getRoles());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        user.incrementSessionVersion();
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiresAt(null);
    }

    @Transactional
    public AuthDtos.ResetTokenResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase()).orElse(null);
        if (user == null) {
            return new AuthDtos.ResetTokenResponse("Si el correo existe, se enviara un enlace de recuperacion.", null);
        }
        String token = randomToken();
        user.setPasswordResetToken(hashToken(token));
        user.setPasswordResetExpiresAt(Instant.now().plusSeconds(30 * 60));
        return new AuthDtos.ResetTokenResponse(
                "Si el correo existe, se enviara un enlace de recuperacion.",
                exposeResetToken ? token : null
        );
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(hashToken(request.token()))
                .orElseThrow(() -> new IllegalArgumentException("Token invalido"));
        if (user.getPasswordResetExpiresAt() == null || user.getPasswordResetExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Token expirado");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        user.incrementSessionVersion();
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiresAt(null);
    }

    @Transactional
    public void changePassword(String email, AuthDtos.ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email).orElseThrow();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("La contrasena actual no coincide");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        user.incrementSessionVersion();
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRoles(), user.isEnabled(), user.getCreatedAt());
    }

    private String randomToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void issueVerificationCode(User user) {
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        user.setLoginVerificationCode(passwordEncoder.encode(code));
        user.setLoginVerificationExpiresAt(Instant.now().plusSeconds(10 * 60));
        user.setLoginVerificationAttempts(0);
        user.setLoginVerificationSentAt(Instant.now());
        if (user.getLoginVerificationResends() == null) user.setLoginVerificationResends(0);
        mailNotificationService.sendVerificationCode(user.getEmail(), code);
    }

    private Set<Role> resolveAllowedRoles(Set<Role> requestedRoles, Authentication actor) {
        EnumSet<Role> roles = requestedRoles == null || requestedRoles.isEmpty()
                ? EnumSet.of(Role.AUXILIAR)
                : EnumSet.copyOf(requestedRoles);
        boolean isManager = actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_GERENTE"::equals);
        if (!isManager && roles.contains(Role.GERENTE)) {
            throw new IllegalArgumentException("Solo gerencia puede crear usuarios con rol GERENTE");
        }
        return roles;
    }

    private void ensureActorCanManage(Authentication actor, User target, Set<Role> requestedRoles) {
        boolean isManager = actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_GERENTE"::equals);
        if (isManager) {
            return;
        }
        if (target.getRoles().contains(Role.GERENTE) || requestedRoles.contains(Role.GERENTE)) {
            throw new IllegalArgumentException("Secretaría no puede modificar cuentas de gerencia");
        }
    }

    private String hashToken(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No se encontro SHA-256", exception);
        }
    }
}

package com.taller.security.controller;

import com.taller.security.dto.AuthDtos;
import com.taller.security.facade.AuthFacade;
import com.taller.security.security.JwtService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.csrf.CsrfToken;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthFacade authFacade;
    private final JwtService jwtService;
    private final boolean secureCookie;

    public AuthController(
            AuthFacade authFacade,
            JwtService jwtService,
            @Value("${app.jwt.cookie-secure:false}") boolean secureCookie
    ) {
        this.authFacade = authFacade;
        this.jwtService = jwtService;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.LoginStartResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(authFacade.login(request));
    }

    @PostMapping("/login/verify")
    public ResponseEntity<AuthDtos.AuthResponse> verifyLogin(@Valid @RequestBody AuthDtos.LoginVerificationRequest request, HttpServletResponse response) {
        AuthDtos.AuthResponse authenticated = authFacade.verifyLogin(request);
        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie(authenticated.token()).toString());
        return ResponseEntity.ok(new AuthDtos.AuthResponse(null, authenticated.user()));
    }

    @PostMapping("/login/resend")
    public ResponseEntity<AuthDtos.LoginStartResponse> resendLoginCode(@RequestBody java.util.Map<String, String> request) {
        return ResponseEntity.ok(authFacade.resendVerificationCode(request.getOrDefault("email", "")));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<AuthDtos.ResetTokenResponse> forgotPassword(
            @Valid @RequestBody AuthDtos.ForgotPasswordRequest request
    ) {
        return ResponseEntity.ok(authFacade.forgotPassword(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        authFacade.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Contrasena actualizada"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            Principal principal,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest request
    ) {
        authFacade.changePassword(principal.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Contrasena cambiada"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, expiredSessionCookie().toString());
        return ResponseEntity.ok(Map.of("message", "Sesion cerrada"));
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok(Map.of(
                "headerName", csrfToken.getHeaderName(),
                "token", csrfToken.getToken()
        ));
    }

    private ResponseCookie sessionCookie(String value) {
        return ResponseCookie.from(JwtService.SESSION_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api")
                .maxAge(jwtService.expirationSeconds())
                .build();
    }

    private ResponseCookie expiredSessionCookie() {
        return ResponseCookie.from(JwtService.SESSION_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api")
                .maxAge(0)
                .build();
    }
}

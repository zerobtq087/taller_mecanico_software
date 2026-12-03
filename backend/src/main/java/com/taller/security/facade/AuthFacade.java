package com.taller.security.facade;

import com.taller.security.dto.AuthDtos;
import com.taller.security.dto.AuthDtos.UserResponse;
import com.taller.security.model.Role;
import com.taller.security.service.AuthService;
import com.taller.security.dto.UserDtos.AdminPasswordResetRequest;
import com.taller.security.dto.UserDtos.UpdateUserRequest;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class AuthFacade {
    private final AuthService authService;

    public AuthFacade(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Centraliza el login solicitado por Vue y devuelve el JWT con los datos del usuario.
     */
    public AuthDtos.LoginStartResponse login(AuthDtos.LoginRequest request) {
        return authService.login(request);
    }
    public AuthDtos.AuthResponse verifyLogin(AuthDtos.LoginVerificationRequest request) { return authService.verifyLogin(request); }
    public AuthDtos.LoginStartResponse resendVerificationCode(String email) { return authService.resendVerificationCode(email); }

    /**
     * Orquesta el alta protegida de usuarios desde gerencia o recepcion.
     */
    public UserResponse createUser(AuthDtos.RegisterRequest request, Set<Role> roles, Authentication actor) {
        return authService.createUser(request, roles, actor);
    }

    /**
     * Lista usuarios para administracion sin exponer el repository a la capa REST.
     */
    public Page<UserResponse> listUsers(Authentication actor, Pageable pageable) {
        return authService.listUsers(actor, pageable);
    }

    /**
     * Actualiza roles desde el facade para mantener la orquestacion fuera del controller.
     */
    public UserResponse updateRoles(Long id, Set<Role> roles) {
        return authService.updateRoles(id, roles);
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request, Authentication actor) {
        return authService.updateUser(id, request, actor);
    }

    public void resetPasswordByAdministrator(Long id, AdminPasswordResetRequest request, Authentication actor) {
        authService.resetPasswordByAdministrator(id, request, actor);
    }

    /**
     * Inicia la recuperacion de contrasena sin exponer detalles del servicio a la capa REST.
     */
    public AuthDtos.ResetTokenResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        return authService.forgotPassword(request);
    }

    /**
     * Completa el cambio de contrasena por token de recuperacion.
     */
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    /**
     * Cambia la contrasena de un usuario autenticado validando la contrasena actual.
     */
    public void changePassword(String email, AuthDtos.ChangePasswordRequest request) {
        authService.changePassword(email, request);
    }
}

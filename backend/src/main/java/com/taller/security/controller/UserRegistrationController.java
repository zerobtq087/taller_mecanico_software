package com.taller.security.controller;

import com.taller.security.dto.AuthDtos.RegisterRequest;
import com.taller.security.dto.AuthDtos.UserResponse;
import com.taller.security.dto.UserDtos.CreateUserRequest;
import com.taller.security.dto.UserDtos.AdminPasswordResetRequest;
import com.taller.security.dto.UserDtos.UpdateUserRequest;
import com.taller.security.facade.AuthFacade;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/secretaria/users")
public class UserRegistrationController {
    private final AuthFacade authFacade;

    public UserRegistrationController(AuthFacade authFacade) {
        this.authFacade = authFacade;
    }

    /**
     * Crea usuarios nuevos cuando el actor autenticado es GERENTE o SECRETARIO.
     */
    @PostMapping
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request, Authentication authentication) {
        return authFacade.createUser(
                new RegisterRequest(request.name(), request.email(), request.password()),
                request.roles(),
                authentication
        );
    }

    @GetMapping
    public java.util.List<UserResponse> listUsers(Authentication authentication) {
        return authFacade.listUsers(authentication);
    }

    @PatchMapping("/{id}")
    public UserResponse updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            Authentication authentication
    ) {
        return authFacade.updateUser(id, request, authentication);
    }

    @PatchMapping("/{id}/password")
    public void resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody AdminPasswordResetRequest request,
            Authentication authentication
    ) {
        authFacade.resetPasswordByAdministrator(id, request, authentication);
    }
}

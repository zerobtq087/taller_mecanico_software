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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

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
    public Page<UserResponse> listUsers(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        String safeSort = java.util.Set.of("id", "name", "email", "enabled", "createdAt").contains(sortBy) ? sortBy : "id";
        Sort sort = Sort.by(safeSort);
        return authFacade.listUsers(authentication, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                "desc".equalsIgnoreCase(direction) ? sort.descending() : sort.ascending()));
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

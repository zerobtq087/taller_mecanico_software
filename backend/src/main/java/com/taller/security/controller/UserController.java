package com.taller.security.controller;

import com.taller.security.dto.AuthDtos.UserResponse;
import com.taller.security.dto.UserDtos.UpdateRolesRequest;
import com.taller.security.dto.UserDtos.AdminPasswordResetRequest;
import com.taller.security.dto.UserDtos.UpdateUserRequest;
import com.taller.security.facade.AuthFacade;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserController {
    private final AuthFacade authFacade;

    public UserController(AuthFacade authFacade) {
        this.authFacade = authFacade;
    }

    @GetMapping
    public Page<UserResponse> listUsers(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return authFacade.listUsers(authentication, pageable(page, size, sortBy, direction));
    }

    @PatchMapping("/{id}/roles")
    public UserResponse updateRoles(@PathVariable Long id, @Valid @RequestBody UpdateRolesRequest request) {
        return authFacade.updateRoles(id, request.roles());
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

    private PageRequest pageable(int page, int size, String sortBy, String direction) {
        String safeSort = java.util.Set.of("id", "name", "email", "enabled", "createdAt").contains(sortBy) ? sortBy : "id";
        Sort sort = Sort.by(safeSort);
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                "desc".equalsIgnoreCase(direction) ? sort.descending() : sort.ascending());
    }
}

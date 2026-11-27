package com.taller.security.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taller.security.model.User;
import com.taller.security.repository.UserRepository;
import jakarta.servlet.FilterChain;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {
    @Mock private JwtService jwtService;
    @Mock private UserRepository userRepository;
    @Mock private TallerUserDetailsService userDetailsService;
    @Mock private FilterChain filterChain;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesEnabledUserWithValidJwt() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userRepository, userDetailsService);
        MockHttpServletRequest request = requestWithBearerToken();
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserDetails enabledUser = org.springframework.security.core.userdetails.User
                .withUsername("secretaria@taller.local")
                .password("hash")
                .authorities("ROLE_SECRETARIO")
                .build();
        when(jwtService.subject("valid-token")).thenReturn("secretaria@taller.local");
        when(userRepository.findByEmail("secretaria@taller.local")).thenReturn(Optional.of(new User()));
        when(userDetailsService.loadUserByUsername("secretaria@taller.local")).thenReturn(enabledUser);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doesNotAuthenticateDisabledUserWithValidJwt() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userRepository, userDetailsService);
        MockHttpServletRequest request = requestWithBearerToken();
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserDetails disabledUser = org.springframework.security.core.userdetails.User
                .withUsername("suspendido@taller.local")
                .password("hash")
                .authorities("ROLE_SECRETARIO")
                .disabled(true)
                .build();
        when(jwtService.subject("valid-token")).thenReturn("suspendido@taller.local");
        when(userRepository.findByEmail("suspendido@taller.local")).thenReturn(Optional.of(new User()));
        when(userDetailsService.loadUserByUsername("suspendido@taller.local")).thenReturn(disabledUser);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    private MockHttpServletRequest requestWithBearerToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        return request;
    }
}

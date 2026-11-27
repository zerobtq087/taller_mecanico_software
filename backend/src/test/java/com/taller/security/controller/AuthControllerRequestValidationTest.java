package com.taller.security.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taller.security.config.SecurityConfig;
import com.taller.security.facade.AuthFacade;
import com.taller.security.repository.UserRepository;
import com.taller.security.security.JwtAuthenticationFilter;
import com.taller.security.security.JwtService;
import com.taller.security.security.TallerUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestExceptionHandler.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class AuthControllerRequestValidationTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private AuthFacade authFacade;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private TallerUserDetailsService userDetailsService;

    @Test
    void loginWithoutBodyReturnsBadRequestWithoutInternalDetails() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType("application/json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La peticion contiene JSON invalido o datos no soportados"));
    }

    @Test
    void loginWithUnsupportedContentTypeReturns415() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType("text/plain")
                        .content("email=persona%40ejemplo.test&password=secreto"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("El tipo de contenido no es compatible con este endpoint"));
    }
}

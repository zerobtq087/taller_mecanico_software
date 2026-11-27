package com.taller.security.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taller.security.config.SecurityConfig;
import com.taller.security.dto.VehicleDtos.VehicleLookupResponse;
import com.taller.security.dto.VehicleDtos.VehicleOwnerResponse;
import com.taller.security.dto.VehicleDtos.VehicleWorkshopResponse;
import com.taller.security.repository.UserRepository;
import com.taller.security.security.JwtAuthenticationFilter;
import com.taller.security.security.JwtService;
import com.taller.security.security.TallerUserDetailsService;
import com.taller.security.facade.VehicleFacade;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = VehicleLookupController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class VehicleLookupControllerSecurityTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private VehicleFacade vehicleFacade;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private TallerUserDetailsService userDetailsService;

    @Test
    void allowsManagerAndDoesNotExposeOwnerContactData() throws Exception {
        when(vehicleFacade.lookupVehicle(any(), isNull())).thenReturn(lookupResponse());

        mockMvc.perform(get("/api/secretaria/vehiculos/consulta")
                        .param("vin", "3N1CN8AP3NK238145")
                        .with(user("gerente@taller.local").roles("GERENTE")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; base-uri 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(jsonPath("$.customer.fullName").value("Ana López"))
                .andExpect(jsonPath("$.customer.status").value("ACTIVO"))
                .andExpect(jsonPath("$.customer.email").doesNotExist())
                .andExpect(jsonPath("$.customer.contactPhone").doesNotExist())
                .andExpect(jsonPath("$.customer.id").doesNotExist());
    }

    @Test
    void allowsSecretary() throws Exception {
        when(vehicleFacade.lookupVehicle(any(), isNull())).thenReturn(lookupResponse());

        mockMvc.perform(get("/api/secretaria/vehiculos/consulta")
                        .param("vin", "3N1CN8AP3NK238145")
                        .with(user("secretaria@taller.local").roles("SECRETARIO")))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsMechanic() throws Exception {
        mockMvc.perform(get("/api/secretaria/vehiculos/consulta")
                        .param("vin", "3N1CN8AP3NK238145")
                        .with(user("mecanico@taller.local").roles("MECANICO")))
                .andExpect(status().isForbidden());
    }

    private VehicleLookupResponse lookupResponse() {
        return new VehicleLookupResponse(
                1L,
                "3N1CN8AP3NK238145",
                "ABC-1234",
                "Nissan",
                "Versa",
                2024,
                "Sense",
                "Blanco",
                1000,
                "SERIE-001",
                "ACTIVO",
                new VehicleOwnerResponse("Ana López", "ACTIVO"),
                List.of(new VehicleWorkshopResponse(1L, "Tula"))
        );
    }
}

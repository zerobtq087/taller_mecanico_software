package com.taller.security.controller;

import com.taller.security.dto.ServiceOrderDtos.CreateServiceOrderRequest;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.facade.ServiceOrderFacade;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/secretaria/ordenes")
@PreAuthorize("hasAnyRole('GERENTE', 'SECRETARIO')")
public class ServiceOrderController {
    private final ServiceOrderFacade serviceOrderFacade;

    public ServiceOrderController(ServiceOrderFacade serviceOrderFacade) {
        this.serviceOrderFacade = serviceOrderFacade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceOrderResponse createOrder(
            @Valid @RequestBody CreateServiceOrderRequest request,
            Principal principal
    ) {
        return serviceOrderFacade.createOrder(request, principal.getName());
    }
}

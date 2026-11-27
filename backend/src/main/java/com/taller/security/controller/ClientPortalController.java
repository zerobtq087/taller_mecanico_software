package com.taller.security.controller;

import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.facade.ServiceOrderFacade;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cliente")
public class ClientPortalController {
    private final ServiceOrderFacade serviceOrderFacade;

    public ClientPortalController(ServiceOrderFacade serviceOrderFacade) {
        this.serviceOrderFacade = serviceOrderFacade;
    }

    @GetMapping("/ordenes")
    public List<ServiceOrderResponse> listOrders(Principal principal) {
        return serviceOrderFacade.listForCustomer(principal.getName());
    }
}

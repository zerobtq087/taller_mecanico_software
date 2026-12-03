package com.taller.security.controller;

import com.taller.security.dto.ServiceOrderDtos.CreateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.UpdateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderStatusRequest;
import com.taller.security.dto.ServiceOrderDtos.SaveInspectionRequest;
import com.taller.security.dto.ServiceOrderDtos.InspectionResponse;
import com.taller.security.facade.ServiceOrderFacade;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/tecnico/ordenes")
public class TechnicianOrderController {
    private final ServiceOrderFacade serviceOrderFacade;

    public TechnicianOrderController(ServiceOrderFacade serviceOrderFacade) {
        this.serviceOrderFacade = serviceOrderFacade;
    }

    @GetMapping
    public List<ServiceOrderResponse> listOrders(Principal principal) {
        return serviceOrderFacade.listForMechanic(principal.getName());
    }

    @PatchMapping("/{orderId}/estatus")
    public ServiceOrderResponse updateStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateServiceOrderStatusRequest request,
            Principal principal
    ) {
        return serviceOrderFacade.updateOrderStatus(orderId, request, principal.getName());
    }

    @PostMapping("/{orderId}/fallas")
    public FaultResponse addFault(
            @PathVariable Long orderId,
            @Valid @RequestBody CreateFaultRequest request,
            Principal principal
    ) {
        return serviceOrderFacade.addFault(orderId, request, principal.getName());
    }

    @PatchMapping("/{orderId}/fallas/{faultId}")
    public FaultResponse updateFault(
            @PathVariable Long orderId,
            @PathVariable Long faultId,
            @Valid @RequestBody UpdateFaultRequest request,
            Principal principal
    ) {
        return serviceOrderFacade.updateFault(orderId, faultId, request, principal.getName());
    }

    @PutMapping("/{orderId}/checklist")
    public ServiceOrderResponse saveChecklist(@PathVariable Long orderId, @Valid @RequestBody SaveInspectionRequest request, Principal principal) {
        return serviceOrderFacade.saveInspection(orderId, request, principal.getName());
    }

    @PostMapping(path = "/{orderId}/checklist/{code}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public InspectionResponse addChecklistPhoto(@PathVariable Long orderId, @PathVariable String code, @RequestPart("photo") MultipartFile photo, Principal principal) {
        return serviceOrderFacade.addInspectionPhoto(orderId, code, photo, principal.getName());
    }
}

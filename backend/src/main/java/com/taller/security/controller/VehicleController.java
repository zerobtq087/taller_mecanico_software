package com.taller.security.controller;

import com.taller.security.dto.VehicleDtos.VehicleAuditResponse;
import com.taller.security.dto.VehicleDtos.VehicleRequest;
import com.taller.security.dto.VehicleDtos.VehicleResponse;
import com.taller.security.dto.VehicleDtos.VehicleOwnershipHistoryResponse;
import com.taller.security.dto.VehicleDtos.VehicleStatusRequest;
import com.taller.security.dto.VehicleDtos.VehicleTransferRequest;
import com.taller.security.dto.VehicleDtos.VehicleUpdateRequest;
import com.taller.security.facade.VehicleFacade;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/secretaria/clientes/{customerId}/vehiculos")
@PreAuthorize("hasAnyRole('GERENTE', 'SECRETARIO')")
public class VehicleController {
    private final VehicleFacade vehicleFacade;

    public VehicleController(VehicleFacade vehicleFacade) {
        this.vehicleFacade = vehicleFacade;
    }

    @GetMapping
    public List<VehicleResponse> listVehicles(@PathVariable Long customerId) {
        return vehicleFacade.listVehicles(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse createVehicle(
            @PathVariable Long customerId,
            Principal principal,
            @Valid @RequestBody VehicleRequest request
    ) {
        return vehicleFacade.createVehicle(customerId, request, principal.getName());
    }

    @PutMapping("/{vehicleId}")
    public VehicleResponse updateVehicle(
            @PathVariable Long customerId,
            @PathVariable Long vehicleId,
            Principal principal,
            @Valid @RequestBody VehicleUpdateRequest request
    ) {
        return vehicleFacade.updateVehicle(customerId, vehicleId, request, principal.getName());
    }

    @PatchMapping("/{vehicleId}/desactivar")
    public VehicleResponse deactivateVehicle(
            @PathVariable Long customerId,
            @PathVariable Long vehicleId,
            Principal principal,
            @Valid @RequestBody VehicleStatusRequest request
    ) {
        return vehicleFacade.deactivateVehicle(customerId, vehicleId, request, principal.getName());
    }

    @PatchMapping("/{vehicleId}/activar")
    public VehicleResponse activateVehicle(
            @PathVariable Long customerId,
            @PathVariable Long vehicleId,
            Principal principal,
            @Valid @RequestBody VehicleStatusRequest request
    ) {
        return vehicleFacade.activateVehicle(customerId, vehicleId, request, principal.getName());
    }

    @PatchMapping("/{vehicleId}/transferir")
    public VehicleResponse transferVehicle(
            @PathVariable Long customerId,
            @PathVariable Long vehicleId,
            Principal principal,
            @Valid @RequestBody VehicleTransferRequest request
    ) {
        return vehicleFacade.transferVehicle(customerId, vehicleId, request, principal.getName());
    }

    @GetMapping("/{vehicleId}/historial-propietarios")
    public List<VehicleOwnershipHistoryResponse> listOwnershipHistory(
            @PathVariable Long customerId,
            @PathVariable Long vehicleId
    ) {
        return vehicleFacade.listOwnershipHistory(customerId, vehicleId);
    }

    @GetMapping("/{vehicleId}/historial-auditoria")
    public List<VehicleAuditResponse> listAuditHistory(@PathVariable Long customerId, @PathVariable Long vehicleId) {
        return vehicleFacade.listAuditHistory(customerId, vehicleId);
    }
}

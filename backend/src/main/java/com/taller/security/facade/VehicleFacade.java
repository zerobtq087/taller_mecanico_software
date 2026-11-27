package com.taller.security.facade;

import com.taller.security.dto.VehicleDtos.VehicleAuditResponse;
import com.taller.security.dto.VehicleDtos.VehicleLookupResponse;
import com.taller.security.dto.VehicleDtos.VehicleOwnershipHistoryResponse;
import com.taller.security.dto.VehicleDtos.VehicleRequest;
import com.taller.security.dto.VehicleDtos.VehicleResponse;
import com.taller.security.dto.VehicleDtos.VehicleStatusRequest;
import com.taller.security.dto.VehicleDtos.VehicleTransferRequest;
import com.taller.security.dto.VehicleDtos.VehicleUpdateRequest;
import com.taller.security.service.VehicleService;
import java.util.List;
import org.springframework.stereotype.Component;

/** Coordina el contrato HTTP de vehículos con sus reglas de dominio. */
@Component
public class VehicleFacade {
    private final VehicleService vehicleService;

    public VehicleFacade(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    public List<VehicleResponse> listVehicles(Long customerId) { return vehicleService.listVehicles(customerId); }
    public VehicleLookupResponse lookupVehicle(String vin, String plate) { return vehicleService.lookupVehicle(vin, plate); }
    public VehicleResponse createVehicle(Long customerId, VehicleRequest request, String actorEmail) { return vehicleService.createVehicle(customerId, request, actorEmail); }
    public VehicleResponse updateVehicle(Long customerId, Long vehicleId, VehicleUpdateRequest request, String actorEmail) { return vehicleService.updateVehicle(customerId, vehicleId, request, actorEmail); }
    public VehicleResponse deactivateVehicle(Long customerId, Long vehicleId, VehicleStatusRequest request, String actorEmail) { return vehicleService.deactivateVehicle(customerId, vehicleId, request, actorEmail); }
    public VehicleResponse activateVehicle(Long customerId, Long vehicleId, VehicleStatusRequest request, String actorEmail) { return vehicleService.activateVehicle(customerId, vehicleId, request, actorEmail); }
    public VehicleResponse transferVehicle(Long customerId, Long vehicleId, VehicleTransferRequest request, String actorEmail) { return vehicleService.transferVehicle(customerId, vehicleId, request, actorEmail); }
    public List<VehicleOwnershipHistoryResponse> listOwnershipHistory(Long customerId, Long vehicleId) { return vehicleService.listOwnershipHistory(customerId, vehicleId); }
    public List<VehicleAuditResponse> listAuditHistory(Long customerId, Long vehicleId) { return vehicleService.listAuditHistory(customerId, vehicleId); }
}

package com.taller.security.controller;

import com.taller.security.dto.VehicleDtos.VehicleLookupResponse;
import com.taller.security.facade.VehicleFacade;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Consulta operativa de vehiculos por identificadores unicos. */
@RestController
@RequestMapping("/api/secretaria/vehiculos")
@PreAuthorize("hasAnyRole('GERENTE', 'SECRETARIO')")
public class VehicleLookupController {
    private final VehicleFacade vehicleFacade;

    public VehicleLookupController(VehicleFacade vehicleFacade) {
        this.vehicleFacade = vehicleFacade;
    }

    @GetMapping("/consulta")
    public VehicleLookupResponse lookupVehicle(
            @RequestParam(required = false) String vin,
            @RequestParam(required = false) String plate
    ) {
        return vehicleFacade.lookupVehicle(vin, plate);
    }
}

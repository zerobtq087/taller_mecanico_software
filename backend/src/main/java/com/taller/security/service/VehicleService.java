package com.taller.security.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taller.security.dto.VehicleDtos.VehicleAuditResponse;
import com.taller.security.dto.VehicleDtos.VehicleRequest;
import com.taller.security.dto.VehicleDtos.VehicleResponse;
import com.taller.security.dto.VehicleDtos.VehicleLookupResponse;
import com.taller.security.dto.VehicleDtos.VehicleOwnershipHistoryResponse;
import com.taller.security.dto.VehicleDtos.VehicleOwnerResponse;
import com.taller.security.dto.VehicleDtos.VehicleTransferRequest;
import com.taller.security.dto.VehicleDtos.VehicleStatusRequest;
import com.taller.security.dto.VehicleDtos.VehicleUpdateRequest;
import com.taller.security.dto.VehicleDtos.VehicleWorkshopResponse;
import com.taller.security.model.Customer;
import com.taller.security.model.CustomerWorkshop;
import com.taller.security.model.StatusCatalog;
import com.taller.security.model.User;
import com.taller.security.model.Vehicle;
import com.taller.security.model.VehicleAudit;
import com.taller.security.model.VehicleOwnershipHistory;
import com.taller.security.repository.CustomerRepository;
import com.taller.security.repository.CustomerWorkshopRepository;
import com.taller.security.repository.UserRepository;
import com.taller.security.repository.VehicleOwnershipHistoryRepository;
import com.taller.security.repository.VehicleAuditRepository;
import com.taller.security.repository.VehicleRepository;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final CustomerWorkshopRepository customerWorkshopRepository;
    private final StatusCatalogService statusCatalogService;
    private final VehicleOwnershipHistoryRepository ownershipHistoryRepository;
    private final VehicleAuditRepository vehicleAuditRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public VehicleService(
            VehicleRepository vehicleRepository,
            CustomerRepository customerRepository,
            CustomerWorkshopRepository customerWorkshopRepository,
            StatusCatalogService statusCatalogService,
            VehicleOwnershipHistoryRepository ownershipHistoryRepository,
            VehicleAuditRepository vehicleAuditRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.customerWorkshopRepository = customerWorkshopRepository;
        this.statusCatalogService = statusCatalogService;
        this.ownershipHistoryRepository = ownershipHistoryRepository;
        this.vehicleAuditRepository = vehicleAuditRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles(Long customerId) {
        return vehicleRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Busca un vehiculo por una identificacion unica y solo expone los datos
     * necesarios de su propietario actual y de sus talleres asociados.
     */
    @Transactional(readOnly = true)
    public VehicleLookupResponse lookupVehicle(String vin, String plate) {
        boolean hasVin = vin != null && !vin.isBlank();
        boolean hasPlate = plate != null && !plate.isBlank();
        if (hasVin == hasPlate) {
            throw new IllegalArgumentException("Indica solo un VIN o unas placas para consultar");
        }

        Vehicle vehicle;
        if (hasVin) {
            String normalizedVin = normalizeUpper(vin);
            if (!normalizedVin.matches("^[A-HJ-NPR-Z0-9]{17}$")) {
                throw new IllegalArgumentException("El VIN debe contener 17 caracteres validos, sin I, O ni Q");
            }
            vehicle = vehicleRepository.findByVin(normalizedVin)
                    .orElseThrow(() -> new VehicleNotFoundException("No se encontro un vehiculo con ese VIN"));
        } else {
            String normalizedPlate = normalizePlate(plate);
            if (!normalizedPlate.matches("^[A-Z0-9-]{5,10}$")) {
                throw new IllegalArgumentException("Las placas deben tener de 5 a 10 caracteres en mayusculas, numeros o guion");
            }
            vehicle = vehicleRepository.findByPlate(normalizedPlate)
                    .orElseThrow(() -> new VehicleNotFoundException("No se encontro un vehiculo con esas placas"));
        }
        return toLookupResponse(vehicle);
    }

    @Transactional
    public VehicleResponse createVehicle(Long customerId, VehicleRequest request, String actorEmail) {
        Customer customer = getActiveCustomer(customerId);
        String vin = normalizeUpper(request.vin());
        String plate = normalizePlate(request.plate());
        ensureVehicleIsNotDuplicated(customerId, vin, plate, null);
        Vehicle vehicle = new Vehicle();
        vehicle.setCustomer(customer);
        applyRequest(vehicle, request);
        vehicle.setStatus(statusCatalogService.getRequired(StatusCatalogService.ACTIVO));
        Vehicle saved = vehicleRepository.save(vehicle);
        registerOwnership(saved, customer, getAuthenticatedUser(actorEmail), saved.getCreatedAt());
        return toResponse(saved);
    }

    @Transactional
    public VehicleResponse updateVehicle(Long customerId, Long vehicleId, VehicleUpdateRequest request, String actorEmail) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado para el cliente"));
        String plate = normalizePlate(request.plate());
        ensureVehicleIsNotDuplicated(customerId, vehicle.getVin(), plate, vehicleId);
        String beforeSnapshot = snapshot(vehicle);
        applyUpdateRequest(vehicle, request);
        registerAudit(vehicle, VehicleAudit.ACTUALIZACION, beforeSnapshot, null, getAuthenticatedUser(actorEmail));
        return toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse deactivateVehicle(
            Long customerId,
            Long vehicleId,
            VehicleStatusRequest request,
            String actorEmail
    ) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado para el cliente"));
        if (!StatusCatalogService.ACTIVO.equals(vehicle.getStatus().getStrValor())) {
            throw new IllegalArgumentException("Solo se pueden desactivar vehiculos activos");
        }
        String beforeSnapshot = snapshot(vehicle);
        vehicle.setStatus(statusCatalogService.getRequired(StatusCatalogService.SUSPENDIDO));
        registerAudit(vehicle, VehicleAudit.DESACTIVACION, beforeSnapshot, normalizeReason(request.reason()), getAuthenticatedUser(actorEmail));
        return toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse activateVehicle(
            Long customerId,
            Long vehicleId,
            VehicleStatusRequest request,
            String actorEmail
    ) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado para el cliente"));
        if (!StatusCatalogService.SUSPENDIDO.equals(vehicle.getStatus().getStrValor())) {
            throw new IllegalArgumentException("Solo se pueden activar vehiculos suspendidos");
        }
        String beforeSnapshot = snapshot(vehicle);
        vehicle.setStatus(statusCatalogService.getRequired(StatusCatalogService.ACTIVO));
        registerAudit(vehicle, VehicleAudit.ACTIVACION, beforeSnapshot, normalizeReason(request.reason()), getAuthenticatedUser(actorEmail));
        return toResponse(vehicle);
    }

    /**
     * Cambia el propietario actual de un vehiculo y conserva la baja del propietario anterior.
     */
    @Transactional
    public VehicleResponse transferVehicle(
            Long currentCustomerId,
            Long vehicleId,
            VehicleTransferRequest request,
            String actorEmail
    ) {
        Vehicle vehicle = vehicleRepository.findByIdForTransfer(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado"));
        if (!vehicle.getCustomer().getId().equals(currentCustomerId)) {
            throw new IllegalArgumentException("El vehiculo no pertenece al cliente seleccionado");
        }
        if (!StatusCatalogService.ACTIVO.equals(vehicle.getStatus().getStrValor())) {
            throw new IllegalArgumentException("Solo se pueden transferir vehiculos activos");
        }
        if (currentCustomerId.equals(request.newCustomerId())) {
            throw new IllegalArgumentException("El nuevo propietario debe ser diferente al propietario actual");
        }

        Customer newCustomer = getActiveCustomer(request.newCustomerId());
        User actor = getAuthenticatedUser(actorEmail);
        Instant now = Instant.now();
        VehicleOwnershipHistory previousOwnership = ownershipHistoryRepository
                .findByVehicleIdAndReleasedAtIsNull(vehicleId)
                .orElseGet(() -> registerOwnership(
                        vehicle,
                        vehicle.getCustomer(),
                        vehicle.getCustomer().getCreatedBy(),
                        vehicle.getCreatedAt()
                ));

        previousOwnership.setOwnershipStatus(VehicleOwnershipHistory.BAJA);
        previousOwnership.setReleasedAt(now);
        previousOwnership.setReleaseReason(normalizeReason(request.reason()));
        previousOwnership.setReleasedBy(actor);

        vehicle.setCustomer(newCustomer);
        registerOwnership(vehicle, newCustomer, actor, now);
        return toResponse(vehicle);
    }

    /**
     * Consulta las titularidades de un vehiculo sin eliminar propietarios anteriores.
     */
    @Transactional(readOnly = true)
    public List<VehicleOwnershipHistoryResponse> listOwnershipHistory(Long customerId, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado para el cliente"));
        return ownershipHistoryRepository.findByVehicleIdOrderByAssignedAtDesc(vehicle.getId()).stream()
                .map(this::toOwnershipHistoryResponse)
                .toList();
    }

    /** Devuelve el rastro inmutable de edición y cambios de estatus de la ficha. */
    @Transactional(readOnly = true)
    public List<VehicleAuditResponse> listAuditHistory(Long customerId, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Vehiculo no encontrado para el cliente"));
        return vehicleAuditRepository.findByVehicleIdOrderByPerformedAtDesc(vehicle.getId()).stream()
                .map(audit -> new VehicleAuditResponse(
                        audit.getId(),
                        audit.getAction(),
                        audit.getReason(),
                        audit.getPerformedAt(),
                        audit.getPerformedBy().getName(),
                        audit.getBeforeSnapshot(),
                        audit.getAfterSnapshot()
                ))
                .toList();
    }

    private Customer getActiveCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        if (!StatusCatalogService.ACTIVO.equals(customer.getStatus().getStrValor())) {
            throw new IllegalArgumentException("El cliente debe estar activo para registrar o recibir vehiculos");
        }
        return customer;
    }

    private User getAuthenticatedUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado"));
    }

    private void ensureVehicleIsNotDuplicated(Long customerId, String vin, String plate, Long excludedVehicleId) {
        Vehicle existing = vehicleRepository.findByVin(vin)
                .filter(vehicle -> !vehicle.getId().equals(excludedVehicleId))
                .or(() -> vehicleRepository.findByPlate(plate)
                        .filter(vehicle -> !vehicle.getId().equals(excludedVehicleId)))
                .orElse(null);
        if (existing == null) {
            return;
        }
        boolean belongsToSelectedCustomer = existing.getCustomer().getId().equals(customerId);
        String message = belongsToSelectedCustomer
                ? "Este vehiculo ya esta registrado para el cliente seleccionado"
                : "Este vehiculo ya esta registrado para otro cliente. No se muestran datos del propietario";
        throw new VehicleDuplicateException(message);
    }

    private VehicleOwnershipHistory registerOwnership(
            Vehicle vehicle,
            Customer customer,
            User assignedBy,
            Instant assignedAt
    ) {
        VehicleOwnershipHistory ownership = new VehicleOwnershipHistory();
        ownership.setVehicle(vehicle);
        ownership.setCustomer(customer);
        ownership.setOwnershipStatus(VehicleOwnershipHistory.ACTIVO);
        ownership.setAssignedBy(assignedBy);
        ownership.setAssignedAt(assignedAt);
        return ownershipHistoryRepository.save(ownership);
    }

    private void applyRequest(Vehicle vehicle, VehicleRequest request) {
        vehicle.setVin(normalizeUpper(request.vin()));
        vehicle.setPlate(normalizePlate(request.plate()));
        vehicle.setMake(normalizeText(request.make()));
        vehicle.setModel(normalizeText(request.model()));
        vehicle.setYear(request.year());
        vehicle.setVersion(normalizeText(request.version()));
        vehicle.setColor(normalizeText(request.color()));
        vehicle.setMileage(request.mileage());
        vehicle.setSerialNumber(normalizeUpper(request.serialNumber()));
    }

    /** Aplica únicamente atributos editables; el VIN no forma parte del contrato. */
    private void applyUpdateRequest(Vehicle vehicle, VehicleUpdateRequest request) {
        vehicle.setPlate(normalizePlate(request.plate()));
        vehicle.setMake(normalizeText(request.make()));
        vehicle.setModel(normalizeText(request.model()));
        vehicle.setYear(request.year());
        vehicle.setVersion(normalizeText(request.version()));
        vehicle.setColor(normalizeText(request.color()));
        vehicle.setMileage(request.mileage());
        vehicle.setSerialNumber(normalizeUpper(request.serialNumber()));
    }

    /** Persiste el antes/después de la ficha sin tocar registros de otros módulos. */
    private void registerAudit(Vehicle vehicle, String action, String beforeSnapshot, String reason, User actor) {
        VehicleAudit audit = new VehicleAudit();
        audit.setVehicle(vehicle);
        audit.setAction(action);
        audit.setBeforeSnapshot(beforeSnapshot);
        audit.setAfterSnapshot(snapshot(vehicle));
        audit.setReason(reason);
        audit.setPerformedBy(actor);
        vehicleAuditRepository.save(audit);
    }

    private String snapshot(Vehicle vehicle) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("vin", vehicle.getVin());
        values.put("plate", vehicle.getPlate());
        values.put("make", vehicle.getMake());
        values.put("model", vehicle.getModel());
        values.put("year", vehicle.getYear());
        values.put("version", vehicle.getVersion());
        values.put("color", vehicle.getColor());
        values.put("mileage", vehicle.getMileage());
        values.put("serialNumber", vehicle.getSerialNumber());
        values.put("status", vehicle.getStatus().getStrValor());
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("No se pudo generar la auditoria del vehiculo", exception);
        }
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        StatusCatalog status = vehicle.getStatus();
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getCustomer().getId(),
                vehicle.getVin(),
                vehicle.getPlate(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getYear(),
                vehicle.getVersion(),
                vehicle.getColor(),
                vehicle.getMileage(),
                vehicle.getSerialNumber(),
                status.getId(),
                status.getStrValor(),
                vehicle.getCreatedAt()
        );
    }

    private VehicleLookupResponse toLookupResponse(Vehicle vehicle) {
        Customer customer = vehicle.getCustomer();
        List<VehicleWorkshopResponse> workshops = customerWorkshopRepository
                .findByCustomerIdOrderByWorkshopNameAsc(customer.getId())
                .stream()
                .map(CustomerWorkshop::getWorkshop)
                .map(workshop -> new VehicleWorkshopResponse(workshop.getId(), workshop.getName()))
                .toList();
        return new VehicleLookupResponse(
                vehicle.getId(),
                vehicle.getVin(),
                vehicle.getPlate(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getYear(),
                vehicle.getVersion(),
                vehicle.getColor(),
                vehicle.getMileage(),
                vehicle.getSerialNumber(),
                vehicle.getStatus().getStrValor(),
                new VehicleOwnerResponse(
                        String.join(" ", customer.getFirstName(), customer.getLastName(), customer.getSecondLastName()),
                        customer.getStatus().getStrValor()
                ),
                workshops
        );
    }

    private VehicleOwnershipHistoryResponse toOwnershipHistoryResponse(VehicleOwnershipHistory ownership) {
        Customer customer = ownership.getCustomer();
        return new VehicleOwnershipHistoryResponse(
                ownership.getId(),
                customer.getId(),
                String.join(" ", customer.getFirstName(), customer.getLastName(), customer.getSecondLastName()),
                ownership.getOwnershipStatus(),
                ownership.getAssignedAt(),
                ownership.getAssignedBy().getName(),
                ownership.getReleasedAt(),
                ownership.getReleaseReason(),
                ownership.getReleasedBy() == null ? null : ownership.getReleasedBy().getName()
        );
    }

    private String normalizeText(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private String normalizeUpper(String value) {
        return value.trim().replaceAll("\\s+", "").toUpperCase();
    }

    private String normalizePlate(String value) {
        return value.trim().replaceAll("\\s+", "").toUpperCase();
    }

    private String normalizeReason(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }
}

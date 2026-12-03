package com.taller.security.dto;

import com.taller.security.model.ServiceFaultStatus;
import com.taller.security.model.ServiceOrderStatus;
import com.taller.security.model.InspectionResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ServiceOrderDtos {
    private ServiceOrderDtos() { }
    public record WorkRequest(@NotBlank @Size(max = 400) String description) { }
    public record PartRequest(@NotBlank @Size(max = 240) String description, @NotNull @Min(1) Integer quantity, @Pattern(regexp = "TALLER|CLIENTE") String suppliedBy, boolean returnOldPart) { }
    public record CreateServiceOrderRequest(@NotNull Long customerId, @NotNull Long vehicleId, @NotNull Long workshopId, @NotNull Long mechanicUserId, @NotBlank @Size(max = 600) String reportedIssue, @NotBlank @Pattern(regexp = "MANTENIMIENTO|REPARACION|REVISION|GARANTIA") String serviceType, @NotBlank @Pattern(regexp = "NORMAL|URGENTE") String priority, @NotNull @Min(0) Integer receivedMileage, @NotBlank @Pattern(regexp = "RESERVA|CUARTO|MITAD|TRES_CUARTOS|LLENO") String fuelLevel, boolean hasJack, boolean hasSpareTire, boolean damageDents, boolean damageScratches, boolean damageBrokenGlass, boolean damageDamagedHeadlight, boolean damageOther, @Size(max = 1200) String damageDetails, @NotBlank @Size(max = 1200) String workDescription, @Size(max = 1200) String belongings, @Size(max = 1200) String generalNotes, @NotNull Instant estimatedDeliveryAt, @Valid List<WorkRequest> works, @Valid List<PartRequest> parts) { }
    public record UpdateServiceOrderRequest(@NotBlank @Size(max = 600) String reportedIssue, @NotBlank @Pattern(regexp = "MANTENIMIENTO|REPARACION|REVISION|GARANTIA") String serviceType, @NotBlank @Pattern(regexp = "NORMAL|URGENTE") String priority, @NotNull @Min(0) Integer receivedMileage, @NotBlank @Pattern(regexp = "RESERVA|CUARTO|MITAD|TRES_CUARTOS|LLENO") String fuelLevel, boolean hasJack, boolean hasSpareTire, boolean damageDents, boolean damageScratches, boolean damageBrokenGlass, boolean damageDamagedHeadlight, boolean damageOther, @Size(max = 1200) String damageDetails, @NotBlank @Size(max = 1200) String workDescription, @Size(max = 1200) String belongings, @Size(max = 1200) String generalNotes, @NotNull Instant estimatedDeliveryAt, @Valid List<WorkRequest> works, @Valid List<PartRequest> parts) { }
    public record AssignMechanicRequest(@NotNull Long mechanicUserId) { }
    public record CancelOrderRequest(@NotBlank @Size(max = 600) String reason) { }
    public record DeliverOrderRequest() { }
    public record QuoteLineRequest(@NotBlank @Pattern(regexp = "PIEZA|MANO_OBRA|TRABAJO_EXTRA") String lineType, @NotBlank @Size(max = 300) String description, @NotNull @DecimalMin("0.01") BigDecimal quantity, @NotNull @DecimalMin("0.00") BigDecimal unitPrice, @DecimalMin("0.00") BigDecimal laborUnitPrice, @Pattern(regexp = "TALLER|CLIENTE") String providedBy) { }
    public record CreateQuoteRequest(@NotNull Instant validUntil, @NotEmpty @Valid List<QuoteLineRequest> lines) { }
    public record RejectQuoteRequest(@NotBlank @Size(max = 600) String reason) { }
    public record QuoteDecisionRequest(@Size(max = 600) String reason, @Pattern(regexp = "PORTAL|TELEFONO|PRESENCIAL") String channel) { }
    public record InspectionRequest(@NotBlank @Pattern(regexp = "FRENOS|BOLSAS_AIRE|ACEITE_LIQUIDOS|LUCES|LLANTAS_ROTACION|FILTRO_AIRE|BATERIA|SUSPENSION|OTROS") String code, @NotNull InspectionResult result, @Size(max = 1000) String comment) { }
    public record SaveInspectionRequest(@NotEmpty @Valid List<InspectionRequest> items, @Size(max = 1600) String generalFindings) { }
    public record UpdateServiceOrderStatusRequest(@NotNull ServiceOrderStatus status) { }
    public record CreateFaultRequest(@NotBlank @Size(max = 500) String description) { }
    public record UpdateFaultRequest(@Size(max = 1000) String diagnosis, @NotNull ServiceFaultStatus status) { }
    public record FaultResponse(Long id, String description, String diagnosis, ServiceFaultStatus status, String reportedByName, Instant createdAt, Instant updatedAt) { }
    public record WorkResponse(Long id, String description) { }
    public record PartResponse(Long id, String description, Integer quantity, String suppliedBy, boolean returnOldPart) { }
    public record PhotoResponse(Long id, String photoPath, String uploadedByName, Instant createdAt) { }
    public record HistoryResponse(Long id, String action, String detail, String performedByName, Instant performedAt) { }
    public record QuoteLineResponse(Long id, String lineType, String description, String providedBy, BigDecimal quantity, BigDecimal unitPrice, BigDecimal laborUnitPrice, BigDecimal lineTotal) { }
    public record QuoteResponse(Long id, String folio, Integer versionNumber, String status, String decisionReason, String decisionChannel, Instant decidedAt, String decidedByName, Instant validUntil, BigDecimal subtotal, BigDecimal tax, BigDecimal total, Instant createdAt, List<QuoteLineResponse> lines) { }
    public record InspectionResponse(Long id, String code, InspectionResult result, String comment, String photoPath, Instant updatedAt) { }
    public record ServiceOrderResponse(Long id, String folio, Long customerId, String customerName, String customerPhone, String customerEmail, Long vehicleId, String vehicleLabel, String vehicleVin, String vehicleColor, Integer vehicleYear, String vehicleVersion, String vehiclePlate, Long workshopId, String workshopName, String workshopLegalName, String workshopRfc, String workshopStreet, String workshopNeighborhood, String workshopMunicipality, String workshopState, String workshopPostalCode, String workshopPhone, String workshopEmail, Long mechanicUserId, String mechanicName, String createdByName, String reportedIssue, String serviceType, String priority, Integer receivedMileage, String fuelLevel, boolean hasJack, boolean hasSpareTire, boolean damageDents, boolean damageScratches, boolean damageBrokenGlass, boolean damageDamagedHeadlight, boolean damageOther, String damageDetails, String workDescription, String belongings, String generalNotes, String diagnosisSummary, Instant estimatedDeliveryAt, Instant deliveredAt, ServiceOrderStatus status, Instant openedAt, Instant updatedAt, Instant closedAt, List<WorkResponse> works, List<PartResponse> parts, List<PhotoResponse> photos, List<FaultResponse> faults, List<InspectionResponse> inspections, List<QuoteResponse> quotes) { }
}

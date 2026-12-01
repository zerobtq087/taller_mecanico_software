package com.taller.security.dto;

import com.taller.security.model.ServiceFaultStatus;
import com.taller.security.model.ServiceOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ServiceOrderDtos {
    private ServiceOrderDtos() { }
    public record WorkRequest(@NotBlank @Size(max = 400) String description) { }
    public record PartRequest(@NotBlank @Size(max = 240) String description, @NotNull @Min(1) Integer quantity, @Pattern(regexp = "TALLER|CLIENTE") String suppliedBy, boolean returnOldPart) { }
    public record CreateServiceOrderRequest(@NotNull Long customerId, @NotNull Long vehicleId, @NotNull Long workshopId, Long mechanicUserId, @NotBlank @Size(max = 600) String reportedIssue, @NotBlank @Pattern(regexp = "MANTENIMIENTO|REPARACION|REVISION|GARANTIA") String serviceType, @NotBlank @Pattern(regexp = "NORMAL|URGENTE") String priority, @Min(0) Integer receivedMileage, @Size(max = 30) String fuelLevel, @Size(max = 1200) String vehicleCondition, @Size(max = 1200) String belongings, @Size(max = 1200) String generalNotes, Instant estimatedDeliveryAt, @Valid List<WorkRequest> works, @Valid List<PartRequest> parts) { }
    public record UpdateServiceOrderRequest(@NotBlank @Size(max = 600) String reportedIssue, @NotBlank @Pattern(regexp = "MANTENIMIENTO|REPARACION|REVISION|GARANTIA") String serviceType, @NotBlank @Pattern(regexp = "NORMAL|URGENTE") String priority, @Min(0) Integer receivedMileage, @Size(max = 30) String fuelLevel, @Size(max = 1200) String vehicleCondition, @Size(max = 1200) String belongings, @Size(max = 1200) String generalNotes, Instant estimatedDeliveryAt, @Valid List<WorkRequest> works, @Valid List<PartRequest> parts) { }
    public record AssignMechanicRequest(@NotNull Long mechanicUserId) { }
    public record CancelOrderRequest(@NotBlank @Size(max = 600) String reason) { }
    public record QuoteLineRequest(@NotBlank @Pattern(regexp = "TRABAJO|REFACCION|MANO_OBRA") String lineType, @NotBlank @Size(max = 300) String description, @NotNull @DecimalMin("0.01") BigDecimal quantity, @NotNull @DecimalMin("0.00") BigDecimal unitPrice) { }
    public record CreateQuoteRequest(@NotNull Instant validUntil, @NotEmpty @Valid List<QuoteLineRequest> lines) { }
    public record UpdateServiceOrderStatusRequest(@NotNull ServiceOrderStatus status) { }
    public record CreateFaultRequest(@NotBlank @Size(max = 500) String description) { }
    public record UpdateFaultRequest(@Size(max = 1000) String diagnosis, @NotNull ServiceFaultStatus status) { }
    public record FaultResponse(Long id, String description, String diagnosis, ServiceFaultStatus status, String reportedByName, Instant createdAt, Instant updatedAt) { }
    public record WorkResponse(Long id, String description) { }
    public record PartResponse(Long id, String description, Integer quantity, String suppliedBy, boolean returnOldPart) { }
    public record PhotoResponse(Long id, String photoPath, String uploadedByName, Instant createdAt) { }
    public record HistoryResponse(Long id, String action, String detail, String performedByName, Instant performedAt) { }
    public record QuoteLineResponse(Long id, String lineType, String description, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal) { }
    public record QuoteResponse(Long id, String folio, Integer versionNumber, Instant validUntil, BigDecimal subtotal, BigDecimal tax, BigDecimal total, Instant createdAt, List<QuoteLineResponse> lines) { }
    public record ServiceOrderResponse(Long id, String folio, Long customerId, String customerName, String customerPhone, String customerEmail, Long vehicleId, String vehicleLabel, String vehicleVin, String vehicleColor, Long workshopId, String workshopName, Long mechanicUserId, String mechanicName, String createdByName, String reportedIssue, String serviceType, String priority, Integer receivedMileage, String fuelLevel, String vehicleCondition, String belongings, String generalNotes, Instant estimatedDeliveryAt, ServiceOrderStatus status, Instant openedAt, Instant updatedAt, Instant closedAt, List<WorkResponse> works, List<PartResponse> parts, List<PhotoResponse> photos, List<FaultResponse> faults, List<QuoteResponse> quotes) { }
}

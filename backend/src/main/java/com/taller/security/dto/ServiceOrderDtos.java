package com.taller.security.dto;

import com.taller.security.model.ServiceFaultStatus;
import com.taller.security.model.ServiceOrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ServiceOrderDtos {
    private ServiceOrderDtos() {
    }

    public record CreateServiceOrderRequest(
            @NotNull Long customerId,
            @NotNull Long vehicleId,
            @NotNull Long workshopId,
            @NotNull Long mechanicUserId,
            @NotBlank @Size(max = 600) String reportedIssue
    ) {
    }

    public record UpdateServiceOrderStatusRequest(@NotNull ServiceOrderStatus status) {
    }

    public record CreateFaultRequest(@NotBlank @Size(max = 500) String description) {
    }

    public record UpdateFaultRequest(
            @Size(max = 1000) String diagnosis,
            @NotNull ServiceFaultStatus status
    ) {
    }

    public record FaultResponse(
            Long id,
            String description,
            String diagnosis,
            ServiceFaultStatus status,
            String reportedByName,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ServiceOrderResponse(
            Long id,
            Long customerId,
            String customerName,
            Long vehicleId,
            String vehicleLabel,
            Long workshopId,
            String workshopName,
            Long mechanicUserId,
            String mechanicName,
            String reportedIssue,
            ServiceOrderStatus status,
            Instant openedAt,
            Instant updatedAt,
            Instant closedAt,
            List<FaultResponse> faults
    ) {
    }
}

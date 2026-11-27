package com.taller.security.facade;

import com.taller.security.dto.ServiceOrderDtos.CreateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.CreateServiceOrderRequest;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.UpdateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderStatusRequest;
import com.taller.security.service.ServiceOrderService;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ServiceOrderFacade {
    private final ServiceOrderService serviceOrderService;

    public ServiceOrderFacade(ServiceOrderService serviceOrderService) {
        this.serviceOrderService = serviceOrderService;
    }

    public ServiceOrderResponse createOrder(CreateServiceOrderRequest request, String actorEmail) { return serviceOrderService.createOrder(request, actorEmail); }
    public List<ServiceOrderResponse> listForMechanic(String email) { return serviceOrderService.listForMechanic(email); }
    public List<ServiceOrderResponse> listForCustomer(String email) { return serviceOrderService.listForCustomer(email); }
    public ServiceOrderResponse updateOrderStatus(Long id, UpdateServiceOrderStatusRequest request, String email) { return serviceOrderService.updateOrderStatus(id, request, email); }
    public FaultResponse addFault(Long orderId, CreateFaultRequest request, String email) { return serviceOrderService.addFault(orderId, request, email); }
    public FaultResponse updateFault(Long orderId, Long faultId, UpdateFaultRequest request, String email) { return serviceOrderService.updateFault(orderId, faultId, request, email); }
}

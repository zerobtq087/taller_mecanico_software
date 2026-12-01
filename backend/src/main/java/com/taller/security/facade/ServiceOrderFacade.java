package com.taller.security.facade;

import com.taller.security.dto.ServiceOrderDtos.CreateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.CreateServiceOrderRequest;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.UpdateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderStatusRequest;
import com.taller.security.service.ServiceOrderService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import com.taller.security.service.OrderPdfService;
import org.springframework.stereotype.Component;

@Component
public class ServiceOrderFacade {
    private final ServiceOrderService serviceOrderService;
    private final OrderPdfService orderPdfService;

    public ServiceOrderFacade(ServiceOrderService serviceOrderService, OrderPdfService orderPdfService) {
        this.serviceOrderService = serviceOrderService;
        this.orderPdfService = orderPdfService;
    }

    public ServiceOrderResponse createOrder(CreateServiceOrderRequest request, String actorEmail) { return serviceOrderService.createOrder(request, actorEmail); }
    public List<ServiceOrderResponse> listForMechanic(String email) { return serviceOrderService.listForMechanic(email); }
    public List<ServiceOrderResponse> listForCustomer(String email) { return serviceOrderService.listForCustomer(email); }
    public ServiceOrderResponse updateOrderStatus(Long id, UpdateServiceOrderStatusRequest request, String email) { return serviceOrderService.updateOrderStatus(id, request, email); }
    public FaultResponse addFault(Long orderId, CreateFaultRequest request, String email) { return serviceOrderService.addFault(orderId, request, email); }
    public FaultResponse updateFault(Long orderId, Long faultId, UpdateFaultRequest request, String email) { return serviceOrderService.updateFault(orderId, faultId, request, email); }
    public Page<ServiceOrderResponse> search(String search, com.taller.security.model.ServiceOrderStatus status, Long mechanicId, Pageable pageable) { return serviceOrderService.search(search, status, mechanicId, pageable); }
    public ServiceOrderResponse get(Long id) { return serviceOrderService.get(id); }
    public java.util.List<com.taller.security.dto.ServiceOrderDtos.HistoryResponse> history(Long id) { return serviceOrderService.history(id); }
    public ServiceOrderResponse updateOrder(Long id, com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderRequest request, String email) { return serviceOrderService.updateOrder(id, request, email); }
    public ServiceOrderResponse assignMechanic(Long id, com.taller.security.dto.ServiceOrderDtos.AssignMechanicRequest request, String email) { return serviceOrderService.assignMechanic(id, request, email); }
    public ServiceOrderResponse startDiagnosis(Long id, String email) { return serviceOrderService.startDiagnosis(id, email); }
    public com.taller.security.dto.ServiceOrderDtos.PhotoResponse addPhoto(Long id, MultipartFile photo, String email) { return serviceOrderService.addPhoto(id, photo, email); }
    public ServiceOrderResponse finishDiagnosis(Long id, String email) { return serviceOrderService.finishDiagnosis(id, email); }
    public com.taller.security.dto.ServiceOrderDtos.QuoteResponse createQuote(Long id, com.taller.security.dto.ServiceOrderDtos.CreateQuoteRequest request, String email) { return serviceOrderService.createQuote(id, request, email); }
    public ServiceOrderResponse cancel(Long id, com.taller.security.dto.ServiceOrderDtos.CancelOrderRequest request, String email) { return serviceOrderService.cancel(id, request, email); }
    public byte[] receiptPdf(Long id) { return orderPdfService.receipt(serviceOrderService.get(id)); }
    public byte[] quotePdf(Long id, Long quoteId) { var order=serviceOrderService.get(id); var quote=order.quotes().stream().filter(item -> item.id().equals(quoteId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada")); return orderPdfService.quote(order, quote); }
    public byte[] clientReceiptPdf(Long id, String email) { return orderPdfService.receipt(serviceOrderService.getForCustomer(id, email)); }
    public byte[] clientQuotePdf(Long id, Long quoteId, String email) { var order=serviceOrderService.getForCustomer(id,email);var quote=order.quotes().stream().filter(item -> item.id().equals(quoteId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada"));return orderPdfService.quote(order,quote); }
}

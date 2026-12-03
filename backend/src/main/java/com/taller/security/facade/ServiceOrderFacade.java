package com.taller.security.facade;

import com.taller.security.dto.ServiceOrderDtos.CreateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.CreateServiceOrderRequest;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.UpdateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderStatusRequest;
import com.taller.security.service.ServiceOrderService;
import com.taller.security.service.FileStorageService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import com.taller.security.service.OrderPdfService;
import com.taller.security.service.MailNotificationService;
import org.springframework.stereotype.Component;

@Component
public class ServiceOrderFacade {
    private final ServiceOrderService serviceOrderService;
    private final OrderPdfService orderPdfService;
    private final FileStorageService fileStorageService;
    private final MailNotificationService notifications;

    public ServiceOrderFacade(ServiceOrderService serviceOrderService, OrderPdfService orderPdfService, FileStorageService fileStorageService, MailNotificationService notifications) {
        this.serviceOrderService = serviceOrderService;
        this.orderPdfService = orderPdfService;
        this.fileStorageService = fileStorageService;
        this.notifications = notifications;
    }

    public ServiceOrderResponse createOrder(CreateServiceOrderRequest request, List<MultipartFile> photos, String actorEmail) {
        ServiceOrderResponse order = serviceOrderService.createOrder(request, photos, actorEmail);
        notify(order, "Confirmación de recepción " + order.folio(), "Recibimos tu vehículo. Adjuntamos el comprobante de recepción.", null);
        return order;
    }
    public List<ServiceOrderResponse> listForMechanic(String email) { return serviceOrderService.listForMechanic(email); }
    public List<ServiceOrderResponse> listForCustomer(String email) { return serviceOrderService.listForCustomer(email); }
    public ServiceOrderResponse updateOrderStatus(Long id, UpdateServiceOrderStatusRequest request, String email) { return serviceOrderService.updateOrderStatus(id, request, email); }
    public FaultResponse addFault(Long orderId, CreateFaultRequest request, String email) { return serviceOrderService.addFault(orderId, request, email); }
    public FaultResponse updateFault(Long orderId, Long faultId, UpdateFaultRequest request, String email) { return serviceOrderService.updateFault(orderId, faultId, request, email); }
    public ServiceOrderResponse saveInspection(Long orderId, com.taller.security.dto.ServiceOrderDtos.SaveInspectionRequest request, String email) { return serviceOrderService.saveInspection(orderId, request, email); }
    public com.taller.security.dto.ServiceOrderDtos.InspectionResponse addInspectionPhoto(Long orderId, String code, MultipartFile photo, String email) { return serviceOrderService.addInspectionPhoto(orderId, code, photo, email); }
    public Page<ServiceOrderResponse> search(String search, com.taller.security.model.ServiceOrderStatus status, Long mechanicId, Pageable pageable) { return serviceOrderService.search(search, status, mechanicId, pageable); }
    public ServiceOrderResponse get(Long id) { return serviceOrderService.get(id); }
    public java.util.List<com.taller.security.dto.ServiceOrderDtos.HistoryResponse> history(Long id) { return serviceOrderService.history(id); }
    public FileStorageService.StoredImage photo(Long orderId, Long photoId) { return fileStorageService.openStoredImage(serviceOrderService.photoPath(orderId, photoId)); }
    public ServiceOrderResponse updateOrder(Long id, com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderRequest request, String email) { return serviceOrderService.updateOrder(id, request, email); }
    public ServiceOrderResponse assignMechanic(Long id, com.taller.security.dto.ServiceOrderDtos.AssignMechanicRequest request, String email) { return serviceOrderService.assignMechanic(id, request, email); }
    public ServiceOrderResponse startDiagnosis(Long id, String email) { return serviceOrderService.startDiagnosis(id, email); }
    public ServiceOrderResponse startDiagnosisForMechanic(Long id, String email) { return serviceOrderService.startDiagnosisForMechanic(id, email); }
    public com.taller.security.dto.ServiceOrderDtos.PhotoResponse addPhoto(Long id, MultipartFile photo, String email) { return serviceOrderService.addPhoto(id, photo, email); }
    public ServiceOrderResponse finishDiagnosis(Long id, String email) { return serviceOrderService.finishDiagnosis(id, email); }
    public com.taller.security.dto.ServiceOrderDtos.QuoteResponse createQuote(Long id, com.taller.security.dto.ServiceOrderDtos.CreateQuoteRequest request, String email) { var quote=serviceOrderService.createQuote(id, request, email); ServiceOrderResponse order=serviceOrderService.get(id); notify(order, "Cotización " + quote.folio(), "Tu cotización está lista. Adjuntamos el checklist y la cotización.", quote); return quote; }
    public ServiceOrderResponse approveQuote(Long id, String email) { var order=serviceOrderService.approveQuote(id, email); notify(order, "Cotización aprobada " + order.folio(), "Registramos la aprobación de tu cotización.", order.quotes().getFirst()); return order; }
    public ServiceOrderResponse rejectQuote(Long id, com.taller.security.dto.ServiceOrderDtos.RejectQuoteRequest request, String email) { var order=serviceOrderService.rejectQuote(id, request, email); notify(order, "Cotización rechazada " + order.folio(), "Registramos el rechazo de tu cotización.", order.quotes().getFirst()); return order; }
    public ServiceOrderResponse approveQuoteForCustomer(Long id, String email) { var order=serviceOrderService.approveQuoteForCustomer(id, email); notify(order, "Cotización aprobada " + order.folio(), "Registramos tu aprobación.", order.quotes().getFirst()); return order; }
    public ServiceOrderResponse rejectQuoteForCustomer(Long id, com.taller.security.dto.ServiceOrderDtos.RejectQuoteRequest request, String email) { var order=serviceOrderService.rejectQuoteForCustomer(id, request, email); notify(order, "Cotización rechazada " + order.folio(), "Registramos tu respuesta.", order.quotes().getFirst()); return order; }
    public ServiceOrderResponse cancel(Long id, com.taller.security.dto.ServiceOrderDtos.CancelOrderRequest request, String email) { return serviceOrderService.cancel(id, request, email); }
    public ServiceOrderResponse deliver(Long id, String email) { return serviceOrderService.deliver(id, email); }
    public byte[] receiptPdf(Long id) { return orderPdfService.receipt(serviceOrderService.get(id)); }
    public byte[] quotePdf(Long id, Long quoteId) { var order=serviceOrderService.get(id); var quote=order.quotes().stream().filter(item -> item.id().equals(quoteId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada")); return orderPdfService.quote(order, quote); }
    public byte[] clientReceiptPdf(Long id, String email) { return orderPdfService.receipt(serviceOrderService.getForCustomer(id, email)); }
    public byte[] clientQuotePdf(Long id, Long quoteId, String email) { var order=serviceOrderService.getForCustomer(id,email);var quote=order.quotes().stream().filter(item -> item.id().equals(quoteId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada"));return orderPdfService.quote(order,quote); }
    private void notify(ServiceOrderResponse order, String subject, String message, com.taller.security.dto.ServiceOrderDtos.QuoteResponse quote) {
        var attachments = new java.util.ArrayList<MailNotificationService.Attachment>();
        attachments.add(new MailNotificationService.Attachment("orden-" + order.folio() + ".pdf", orderPdfService.receipt(order), "application/pdf"));
        if (quote != null) attachments.add(new MailNotificationService.Attachment("cotizacion-" + quote.folio() + ".pdf", orderPdfService.quote(order, quote), "application/pdf"));
        notifications.send(order.customerEmail(), subject, message, attachments);
    }
}

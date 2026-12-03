package com.taller.security.controller;

import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.RejectQuoteRequest;
import com.taller.security.facade.ServiceOrderFacade;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cliente")
public class ClientPortalController {
    private final ServiceOrderFacade serviceOrderFacade;

    public ClientPortalController(ServiceOrderFacade serviceOrderFacade) {
        this.serviceOrderFacade = serviceOrderFacade;
    }

    @GetMapping("/ordenes")
    public List<ServiceOrderResponse> listOrders(Principal principal) {
        return serviceOrderFacade.listForCustomer(principal.getName());
    }

    @GetMapping("/ordenes/{id}/comprobante.pdf")
    public ResponseEntity<byte[]> receiptPdf(@PathVariable Long id, Principal principal) {
        return pdf(serviceOrderFacade.clientReceiptPdf(id, principal.getName()), "comprobante-" + id + ".pdf");
    }

    @GetMapping("/ordenes/{id}/cotizaciones/{quoteId}.pdf")
    public ResponseEntity<byte[]> quotePdf(@PathVariable Long id, @PathVariable Long quoteId, Principal principal) {
        return pdf(serviceOrderFacade.clientQuotePdf(id, quoteId, principal.getName()), "cotizacion-" + quoteId + ".pdf");
    }

    @PatchMapping("/ordenes/{id}/cotizaciones/aprobar")
    public ServiceOrderResponse approveQuote(@PathVariable Long id, Principal principal) {
        return serviceOrderFacade.approveQuoteForCustomer(id, principal.getName());
    }

    @PatchMapping("/ordenes/{id}/cotizaciones/rechazar")
    public ServiceOrderResponse rejectQuote(@PathVariable Long id, @Valid @RequestBody RejectQuoteRequest request, Principal principal) {
        return serviceOrderFacade.rejectQuoteForCustomer(id, request, principal.getName());
    }

    private ResponseEntity<byte[]> pdf(byte[] bytes, String name) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(MediaType.APPLICATION_PDF).body(bytes);
    }
}

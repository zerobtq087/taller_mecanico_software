package com.taller.security.controller;

import com.taller.security.dto.ServiceOrderDtos.*;
import com.taller.security.facade.ServiceOrderFacade;
import com.taller.security.model.ServiceOrderStatus;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/secretaria/ordenes")
@PreAuthorize("hasAnyRole('GERENTE','SECRETARIO','RECEPCIONISTA')")
public class ServiceOrderController {
    private final ServiceOrderFacade facade;
    public ServiceOrderController(ServiceOrderFacade facade) { this.facade = facade; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public ServiceOrderResponse createOrder(@Valid @RequestBody CreateServiceOrderRequest r, Principal p){return facade.createOrder(r,p.getName());}
    @GetMapping public Page<ServiceOrderResponse> list(@RequestParam(defaultValue="") String search,@RequestParam(required=false) ServiceOrderStatus status,@RequestParam(required=false) Long mechanicId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size){return facade.search(search,status,mechanicId,PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size)),Sort.by(Sort.Direction.DESC,"updatedAt")));}
    @GetMapping("/{id}") public ServiceOrderResponse get(@PathVariable Long id){return facade.get(id);}
    @GetMapping("/{id}/historial") public java.util.List<HistoryResponse> history(@PathVariable Long id){return facade.history(id);}
    @PutMapping("/{id}") public ServiceOrderResponse update(@PathVariable Long id,@Valid @RequestBody UpdateServiceOrderRequest r,Principal p){return facade.updateOrder(id,r,p.getName());}
    @PatchMapping("/{id}/asignar") public ServiceOrderResponse assign(@PathVariable Long id,@Valid @RequestBody AssignMechanicRequest r,Principal p){return facade.assignMechanic(id,r,p.getName());}
    @PatchMapping("/{id}/diagnostico") public ServiceOrderResponse startDiagnosis(@PathVariable Long id,Principal p){return facade.startDiagnosis(id,p.getName());}
    @PostMapping(path="/{id}/fotos",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public PhotoResponse photo(@PathVariable Long id,@RequestPart("photo") MultipartFile photo,Principal p){return facade.addPhoto(id,photo,p.getName());}
    @PostMapping("/{id}/cotizaciones") public QuoteResponse quote(@PathVariable Long id,@Valid @RequestBody CreateQuoteRequest r,Principal p){return facade.createQuote(id,r,p.getName());}
    @GetMapping("/{id}/comprobante.pdf") public ResponseEntity<byte[]> receiptPdf(@PathVariable Long id){return pdf(facade.receiptPdf(id),"comprobante-"+id+".pdf");}
    @GetMapping("/{id}/cotizaciones/{quoteId}.pdf") public ResponseEntity<byte[]> quotePdf(@PathVariable Long id,@PathVariable Long quoteId){return pdf(facade.quotePdf(id,quoteId),"cotizacion-"+quoteId+".pdf");}
    @PatchMapping("/{id}/cancelar") @PreAuthorize("hasRole('GERENTE')") public ServiceOrderResponse cancel(@PathVariable Long id,@Valid @RequestBody CancelOrderRequest r,Principal p){return facade.cancel(id,r,p.getName());}
    private ResponseEntity<byte[]> pdf(byte[] bytes,String name){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+name+"\"").contentType(MediaType.APPLICATION_PDF).body(bytes);}
}

package com.taller.security.service;

import com.taller.security.dto.ServiceOrderDtos.*;
import com.taller.security.model.*;
import com.taller.security.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ServiceOrderService {
    private static final BigDecimal IVA = new BigDecimal("0.16");
    private static final BigDecimal INSTALLATION_LABOR_RATE = new BigDecimal("0.15");
    private final ServiceOrderRepository orders; private final ServiceOrderFaultRepository faults;
    private final ServiceOrderWorkRepository works; private final ServiceOrderPartRepository parts;
    private final ServiceOrderPhotoRepository photos; private final ServiceOrderHistoryRepository history;
    private final ServiceOrderInspectionRepository inspections;
    private final ServiceQuoteRepository quotes; private final ServiceQuoteLineRepository quoteLines;
    private final CustomerRepository customers; private final VehicleRepository vehicles; private final WorkshopRepository workshops;
    private final UserRepository users; private final FileStorageService files;
    public ServiceOrderService(ServiceOrderRepository orders, ServiceOrderFaultRepository faults, ServiceOrderWorkRepository works, ServiceOrderPartRepository parts, ServiceOrderPhotoRepository photos, ServiceOrderHistoryRepository history, ServiceOrderInspectionRepository inspections, ServiceQuoteRepository quotes, ServiceQuoteLineRepository quoteLines, CustomerRepository customers, VehicleRepository vehicles, WorkshopRepository workshops, UserRepository users, FileStorageService files) {
        this.orders=orders; this.faults=faults; this.works=works; this.parts=parts; this.photos=photos; this.history=history; this.inspections=inspections; this.quotes=quotes; this.quoteLines=quoteLines; this.customers=customers; this.vehicles=vehicles; this.workshops=workshops; this.users=users; this.files=files;
    }
    @Transactional
    public ServiceOrderResponse createOrder(CreateServiceOrderRequest r, List<MultipartFile> initialPhotos, String email) {
        Customer customer = customers.findById(r.customerId()).orElseThrow(() -> bad("Cliente no encontrado"));
        Vehicle vehicle = vehicles.findByIdAndCustomerId(r.vehicleId(), customer.getId()).orElseThrow(() -> bad("El vehículo no pertenece al cliente seleccionado"));
        if (orders.existsByVehicleIdAndStatusNot(vehicle.getId(), ServiceOrderStatus.CANCELADA)) throw bad("El vehículo ya tiene una orden abierta");
        ServiceOrder order = new ServiceOrder(); order.setCustomer(customer); order.setVehicle(vehicle);
        order.setWorkshop(workshops.findById(r.workshopId()).orElseThrow(() -> bad("Taller no encontrado")));
        if (initialPhotos == null || initialPhotos.isEmpty()) throw bad("Agrega al menos una fotografía de recepción");
        User actor = actor(email); order.setCreatedBy(actor); apply(order, r);
        order.setAssignedMechanic(mechanic(r.mechanicUserId())); order.setStatus(ServiceOrderStatus.ASIGNADA);
        orders.saveAndFlush(order); order.setFolio(String.format("OR-%s-%06d", Year.now().getValue(), order.getId())); replaceDetails(order, r.works(), r.parts());
        for (MultipartFile photo : initialPhotos) savePhoto(order, photo, actor);
        audit(order, actor, "ORDEN_CREADA", "Orden recibida"); audit(order, actor, "MECANICO_ASIGNADO", order.getAssignedMechanic().getName());
        return detail(order);
    }
    @Transactional
    public ServiceOrderResponse updateOrder(Long id, UpdateServiceOrderRequest r, String email) {
        ServiceOrder o=order(id); ensureEditable(o); apply(o,r); replaceDetails(o,r.works(),r.parts()); audit(o,actor(email),"ORDEN_CORREGIDA","Datos de recepción actualizados"); return detail(o);
    }
    @Transactional
    public ServiceOrderResponse assignMechanic(Long id, AssignMechanicRequest r, String email) {
        ServiceOrder o=order(id); ensureNotCancelled(o); User m=mechanic(r.mechanicUserId()); o.setAssignedMechanic(m); o.setStatus(ServiceOrderStatus.ASIGNADA); audit(o,actor(email),"MECANICO_ASIGNADO",m.getName()); return detail(o);
    }
    @Transactional
    public ServiceOrderResponse startDiagnosis(Long id, String email) {
        ServiceOrder o=order(id); ensureNotCancelled(o); if(o.getAssignedMechanic()==null) throw bad("Asigna un mecánico antes de diagnóstico"); if(photos.countByServiceOrderId(id)<1) throw bad("Agrega al menos una foto antes de diagnóstico"); o.setStatus(ServiceOrderStatus.EN_DIAGNOSTICO); audit(o,actor(email),"ENVIADA_A_DIAGNOSTICO","Diagnóstico iniciado"); return detail(o);
    }
    @Transactional public ServiceOrderResponse startDiagnosisForMechanic(Long id, String email) { ServiceOrder o=assignedTo(id,email); if(o.getStatus()!=ServiceOrderStatus.ASIGNADA) throw bad("La orden debe estar asignada antes de iniciar diagnóstico"); if(photos.countByServiceOrderId(id)<1) throw bad("Agrega al menos una foto antes de diagnóstico"); o.setStatus(ServiceOrderStatus.EN_DIAGNOSTICO); audit(o,actor(email),"ENVIADA_A_DIAGNOSTICO","Diagnóstico iniciado por el técnico asignado"); return detail(o); }
    @Transactional
    public PhotoResponse addPhoto(Long id, MultipartFile photo, String email) { ServiceOrder o=order(id); ensureNotCancelled(o); User a=actor(email); ServiceOrderPhoto p=new ServiceOrderPhoto(); p.setServiceOrder(o); p.setUploadedBy(a); p.setPhotoPath(files.saveOrderPhoto(photo)); photos.save(p); audit(o,a,"FOTO_AGREGADA","Evidencia de recepción"); return photo(p); }
    @Transactional
    public ServiceOrderResponse deliver(Long id, String email) { ServiceOrder o=order(id); ensureNotCancelled(o); if (o.getStatus() != ServiceOrderStatus.APROBADA) throw bad("El cliente debe aprobar la cotización antes de entregar el vehículo"); if (o.getDeliveredAt()!=null) throw bad("El vehículo ya fue entregado"); o.setDeliveredAt(Instant.now()); audit(o, actor(email), "VEHICULO_ENTREGADO", "Entrega registrada al cliente"); return detail(o); }
    @Transactional
    public ServiceOrderResponse finishDiagnosis(Long id, String email) { ServiceOrder o=assignedTo(id,email); if(o.getStatus()!=ServiceOrderStatus.EN_DIAGNOSTICO) throw bad("La orden debe estar en diagnóstico"); if(inspections.findByServiceOrderIdOrderByInspectionCodeAsc(id).size()!=INSPECTION_CODES.size()) throw bad("Completa el checklist antes de terminar el diagnóstico"); o.setStatus(ServiceOrderStatus.DIAGNOSTICADA); audit(o,actor(email),"DIAGNOSTICO_TERMINADO","El técnico terminó el diagnóstico"); return detail(o); }
    @Transactional
    public ServiceOrderResponse saveInspection(Long id, SaveInspectionRequest request, String email) {
        ServiceOrder o = assignedTo(id, email);
        if (o.getStatus() != ServiceOrderStatus.EN_DIAGNOSTICO) throw bad("La orden debe estar en diagnóstico");
        if (request.items().size() != INSPECTION_CODES.size() || !request.items().stream().map(InspectionRequest::code).collect(Collectors.toSet()).containsAll(INSPECTION_CODES)) {
            throw bad("Completa todos los puntos del checklist");
        }
        inspections.deleteByServiceOrderId(id);
        for (InspectionRequest item : request.items()) {
            ServiceOrderInspection inspection = new ServiceOrderInspection(); inspection.setServiceOrder(o); inspection.setInspectionCode(item.code()); inspection.setResult(item.result()); inspection.setComment(trim(item.comment())); inspections.save(inspection);
        }
        o.setDiagnosisSummary(trim(request.generalFindings())); audit(o, actor(email), "CHECKLIST_GUARDADO", "Checklist de diagnóstico actualizado");
        return detail(o);
    }
    @Transactional
    public InspectionResponse addInspectionPhoto(Long id, String code, MultipartFile photo, String email) {
        ServiceOrder o = assignedTo(id, email);
        if (!INSPECTION_CODES.contains(code)) throw bad("Punto de checklist inválido");
        ServiceOrderInspection item = inspections.findByServiceOrderIdAndInspectionCode(id, code).orElseThrow(() -> bad("Guarda el checklist antes de agregar fotos"));
        item.setPhotoPath(files.saveOrderPhoto(photo)); item.touch(); audit(o, actor(email), "FOTO_CHECKLIST_AGREGADA", code);
        return inspection(item);
    }
    @Transactional
    public QuoteResponse createQuote(Long id, CreateQuoteRequest r, String email) {
        ServiceOrder o = order(id);
        if (o.getStatus() != ServiceOrderStatus.DIAGNOSTICADA && o.getStatus() != ServiceOrderStatus.RECHAZADA) throw bad("Falta el diagnóstico del técnico o la cotización aún está pendiente de respuesta");
        if (r.validUntil().isBefore(Instant.now())) throw bad("La vigencia debe ser futura");
        int version = quotes.findTopByServiceOrderIdOrderByVersionNumberDesc(id).map(q -> q.getVersionNumber() + 1).orElse(1);
        User a = actor(email); ServiceQuote q = new ServiceQuote(); q.setServiceOrder(o); q.setCreatedBy(a); q.setVersionNumber(version); q.setFolio(o.getFolio() + "-V" + version); q.setValidUntil(r.validUntil());
        List<ServiceQuoteLine> quoteEntries = new ArrayList<>(); BigDecimal subtotal = BigDecimal.ZERO;
        for (QuoteLineRequest line : r.lines()) {
            boolean piece = "PIEZA".equals(line.lineType());
            if (piece && line.providedBy() == null) throw bad("Indica quién proporciona cada pieza");
            if (!piece && (line.providedBy() != null || line.laborUnitPrice() != null)) throw bad("Solo las piezas pueden indicar proveedor o mano de obra de instalación");
            BigDecimal referencePrice = line.unitPrice();
            BigDecimal unitPrice = piece && "CLIENTE".equals(line.providedBy()) ? BigDecimal.ZERO : referencePrice;
            BigDecimal labor = piece
                    ? referencePrice.multiply(INSTALLATION_LABOR_RATE).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            if (!piece && unitPrice.signum() <= 0) throw bad("El precio unitario debe ser mayor a cero");
            if (piece && referencePrice.signum() <= 0) throw bad("Indica un precio o valor de referencia mayor a cero para cada pieza");
            ServiceQuoteLine entry = new ServiceQuoteLine(); entry.setLineType(line.lineType()); entry.setDescription(normalize(line.description())); entry.setProvidedBy(piece ? line.providedBy() : null); entry.setQuantity(line.quantity()); entry.setUnitPrice(unitPrice); entry.setLaborUnitPrice(piece ? labor : null); entry.setLineTotal(line.quantity().multiply(unitPrice.add(labor)).setScale(2, RoundingMode.HALF_UP)); subtotal = subtotal.add(entry.getLineTotal()); quoteEntries.add(entry);
        }
        q.setSubtotal(subtotal); q.setTax(subtotal.multiply(IVA).setScale(2, RoundingMode.HALF_UP)); q.setTotal(subtotal.add(q.getTax())); quotes.save(q); quoteEntries.forEach(entry -> entry.setServiceQuote(q)); quoteLines.saveAll(quoteEntries); o.setStatus(ServiceOrderStatus.COTIZADA); audit(o, a, "COTIZACION_GENERADA", q.getFolio()); return quote(q);
    }
    @Transactional public ServiceOrderResponse approveQuote(Long id, String email) { return decideQuote(order(id), actor(email), true, null); }
    @Transactional public ServiceOrderResponse rejectQuote(Long id, RejectQuoteRequest request, String email) { return decideQuote(order(id), actor(email), false, request.reason()); }
    @Transactional public ServiceOrderResponse approveQuoteForCustomer(Long id, String email) { return decideQuote(customerOrder(id, email), actor(email), true, null); }
    @Transactional public ServiceOrderResponse rejectQuoteForCustomer(Long id, RejectQuoteRequest request, String email) { return decideQuote(customerOrder(id, email), actor(email), false, request.reason()); }
    @Transactional
    public ServiceOrderResponse cancel(Long id, CancelOrderRequest r, String email) { ServiceOrder o=order(id); ensureNotCancelled(o); o.setStatus(ServiceOrderStatus.CANCELADA); audit(o,actor(email),"ORDEN_CANCELADA",normalize(r.reason())); return detail(o); }
    @Transactional(readOnly=true) public Page<ServiceOrderResponse> search(String search, ServiceOrderStatus status, Long mechanicId, Pageable p){return orders.searchAdministration(search==null?"":search.trim(),status,mechanicId,p).map(this::detail);}
    @Transactional(readOnly=true) public ServiceOrderResponse get(Long id){return detail(order(id));}
    @Transactional(readOnly=true) public List<HistoryResponse> history(Long id){return history.findByServiceOrderIdOrderByPerformedAtAsc(order(id).getId()).stream().map(h -> new HistoryResponse(h.getId(),h.getAction(),h.getDetail(),h.getPerformedBy().getName(),h.getPerformedAt())).toList();}
    @Transactional(readOnly=true) public String photoPath(Long orderId, Long photoId) { order(orderId); return photos.findById(photoId).filter(photo -> photo.getServiceOrder().getId().equals(orderId)).map(ServiceOrderPhoto::getPhotoPath).orElseThrow(() -> bad("Fotografía no encontrada")); }
    @Transactional(readOnly=true) public ServiceOrderResponse getForCustomer(Long id, String email){return detail(customerOrder(id,email));}
    @Transactional(readOnly=true) public List<ServiceOrderResponse> listForMechanic(String e){return orders.findByAssignedMechanicEmailOrderByUpdatedAtDesc(e).stream().map(this::detail).toList();}
    @Transactional(readOnly=true) public List<ServiceOrderResponse> listForCustomer(String e){Customer c=customers.findByPortalUserEmail(e).orElseThrow(()->bad("No hay un cliente vinculado a esta cuenta")); return orders.findByCustomerIdOrderByUpdatedAtDesc(c.getId()).stream().map(this::detail).toList();}
    @Transactional public FaultResponse addFault(Long id,CreateFaultRequest r,String e){ServiceOrder o=assignedTo(id,e); if(o.getStatus()!=ServiceOrderStatus.EN_DIAGNOSTICO)throw bad("La orden no está en diagnóstico"); ServiceOrderFault f=new ServiceOrderFault();f.setServiceOrder(o);f.setDescription(normalize(r.description()));f.setReportedBy(actor(e));faults.save(f);audit(o,actor(e),"FALLA_REGISTRADA",f.getDescription());return fault(f);}
    @Transactional public FaultResponse updateFault(Long oid,Long fid,UpdateFaultRequest r,String e){assignedTo(oid,e);ServiceOrderFault f=faults.findByIdAndServiceOrderId(fid,oid).orElseThrow(()->bad("Falla no encontrada"));f.setDiagnosis(r.diagnosis()==null||r.diagnosis().isBlank()?null:normalize(r.diagnosis()));f.setStatus(r.status());audit(f.getServiceOrder(),actor(e),"FALLA_ACTUALIZADA",f.getDescription());return fault(f);}
    /** Compatibilidad con el contrato técnico previo: únicamente permite marcar diagnóstico terminado. */
    @Transactional public ServiceOrderResponse updateOrderStatus(Long id, UpdateServiceOrderStatusRequest request, String email){
        if(request.status()==ServiceOrderStatus.EN_DIAGNOSTICO) return startDiagnosisForMechanic(id,email);
        if(request.status()==ServiceOrderStatus.DIAGNOSTICADA) return finishDiagnosis(id,email);
        throw bad("El técnico solo puede iniciar o terminar el diagnóstico");
    }
    private void apply(ServiceOrder o,CreateServiceOrderRequest r){o.setReportedIssue(normalize(r.reportedIssue()));o.setServiceType(r.serviceType());o.setPriority(r.priority());o.setReceivedMileage(r.receivedMileage());o.setFuelLevel(r.fuelLevel());o.setHasJack(r.hasJack());o.setHasSpareTire(r.hasSpareTire());o.setDamageDents(r.damageDents());o.setDamageScratches(r.damageScratches());o.setDamageBrokenGlass(r.damageBrokenGlass());o.setDamageDamagedHeadlight(r.damageDamagedHeadlight());o.setDamageOther(r.damageOther());o.setDamageDetails(trim(r.damageDetails()));o.setWorkDescription(normalize(r.workDescription()));o.setBelongings(trim(r.belongings()));o.setGeneralNotes(trim(r.generalNotes()));o.setEstimatedDeliveryAt(r.estimatedDeliveryAt());}
    private void apply(ServiceOrder o,UpdateServiceOrderRequest r){o.setReportedIssue(normalize(r.reportedIssue()));o.setServiceType(r.serviceType());o.setPriority(r.priority());o.setReceivedMileage(r.receivedMileage());o.setFuelLevel(r.fuelLevel());o.setHasJack(r.hasJack());o.setHasSpareTire(r.hasSpareTire());o.setDamageDents(r.damageDents());o.setDamageScratches(r.damageScratches());o.setDamageBrokenGlass(r.damageBrokenGlass());o.setDamageDamagedHeadlight(r.damageDamagedHeadlight());o.setDamageOther(r.damageOther());o.setDamageDetails(trim(r.damageDetails()));o.setWorkDescription(normalize(r.workDescription()));o.setBelongings(trim(r.belongings()));o.setGeneralNotes(trim(r.generalNotes()));o.setEstimatedDeliveryAt(r.estimatedDeliveryAt());}
    private void replaceDetails(ServiceOrder o,List<WorkRequest>w,List<PartRequest>p){works.deleteByServiceOrderId(o.getId());parts.deleteByServiceOrderId(o.getId());for(WorkRequest x:Optional.ofNullable(w).orElse(List.of())){ServiceOrderWork e=new ServiceOrderWork();e.setServiceOrder(o);e.setDescription(normalize(x.description()));works.save(e);}for(PartRequest x:Optional.ofNullable(p).orElse(List.of())){ServiceOrderPart e=new ServiceOrderPart();e.setServiceOrder(o);e.setDescription(normalize(x.description()));e.setQuantity(x.quantity());e.setSuppliedBy(x.suppliedBy());e.setReturnOldPart(x.returnOldPart());parts.save(e);}}
    private ServiceOrder order(Long id){return orders.findById(id).orElseThrow(()->bad("Orden no encontrada"));} private User actor(String e){return users.findByEmail(e).orElseThrow(()->bad("Usuario autenticado no encontrado"));} private User mechanic(Long id){User u=users.findById(id).orElseThrow(()->bad("Mecánico no encontrado"));if(!u.isEnabled()||!u.getRoles().contains(Role.MECANICO))throw bad("Selecciona un mecánico activo");return u;} private ServiceOrder assignedTo(Long id,String e){ServiceOrder o=order(id);if(o.getAssignedMechanic()==null||!o.getAssignedMechanic().getEmail().equalsIgnoreCase(e))throw bad("La orden no está asignada al técnico autenticado");ensureNotCancelled(o);return o;} private ServiceOrder customerOrder(Long id,String email){Customer c=customers.findByPortalUserEmail(email).orElseThrow(()->bad("No hay un cliente vinculado a esta cuenta"));ServiceOrder o=order(id);if(!o.getCustomer().getId().equals(c.getId()))throw bad("No puedes consultar esta orden");return o;} private void ensureEditable(ServiceOrder o){if(o.getStatus()!=ServiceOrderStatus.RECIBIDA&&o.getStatus()!=ServiceOrderStatus.ASIGNADA)throw bad("Solo se corrige antes de diagnóstico");} private void ensureNotCancelled(ServiceOrder o){if(o.getStatus()==ServiceOrderStatus.CANCELADA)throw bad("La orden está cancelada");}
    private static final Set<String> INSPECTION_CODES = Set.of("FRENOS", "BOLSAS_AIRE", "ACEITE_LIQUIDOS", "LUCES", "LLANTAS_ROTACION", "FILTRO_AIRE", "BATERIA", "SUSPENSION", "OTROS");
    private void savePhoto(ServiceOrder order, MultipartFile photo, User actor) { ServiceOrderPhoto item=new ServiceOrderPhoto(); item.setServiceOrder(order); item.setUploadedBy(actor); item.setPhotoPath(files.saveOrderPhoto(photo)); photos.save(item); audit(order, actor, "FOTO_AGREGADA", "Evidencia de recepción"); }
    private void audit(ServiceOrder o,User u,String action,String detail){ServiceOrderHistory h=new ServiceOrderHistory();h.setServiceOrder(o);h.setPerformedBy(u);h.setAction(action);h.setDetail(detail);history.save(h);} private IllegalArgumentException bad(String m){return new IllegalArgumentException(m);} private String normalize(String s){return s.trim().replaceAll("\\s+"," ");} private String trim(String s){return s==null||s.isBlank()?null:normalize(s);}
    private ServiceOrderResponse decideQuote(ServiceOrder order, User actor, boolean approved, String reason) { ensureNotCancelled(order); ServiceQuote quote=quotes.findTopByServiceOrderIdOrderByVersionNumberDesc(order.getId()).orElseThrow(()->bad("No hay cotización para responder")); if(order.getStatus()!=ServiceOrderStatus.COTIZADA || !"PENDIENTE".equals(quote.getStatus())) throw bad("La cotización ya fue respondida o no está vigente"); quote.setStatus(approved?"APROBADA":"RECHAZADA"); quote.setDecisionReason(approved?null:normalize(reason)); quote.setDecisionChannel(actor.getRoles().contains(Role.CLIENTE) ? "PORTAL" : "PRESENCIAL"); quote.setDecidedAt(Instant.now()); quote.setDecidedBy(actor); order.setStatus(approved?ServiceOrderStatus.APROBADA:ServiceOrderStatus.RECHAZADA); audit(order,actor,approved?"COTIZACION_APROBADA":"COTIZACION_RECHAZADA",approved?quote.getFolio():quote.getFolio()+": "+quote.getDecisionReason()); return detail(order); }
    private ServiceOrderResponse detail(ServiceOrder o){List<FaultResponse> fs=faults.findByServiceOrderIdOrderByCreatedAtAsc(o.getId()).stream().map(this::fault).toList();List<QuoteResponse> qs=quotes.findByServiceOrderIdOrderByVersionNumberDesc(o.getId()).stream().map(this::quote).toList();List<InspectionResponse> is=inspections.findByServiceOrderIdOrderByInspectionCodeAsc(o.getId()).stream().map(this::inspection).toList();Vehicle v=o.getVehicle();Customer c=o.getCustomer();Workshop w=o.getWorkshop();return new ServiceOrderResponse(o.getId(),o.getFolio(),c.getId(),name(c),c.getContactPhone(),c.getEmail(),v.getId(),String.join(" ",v.getMake(),v.getModel(),v.getPlate()),v.getVin(),v.getColor(),v.getYear(),v.getVersion(),v.getPlate(),w.getId(),w.getName(),w.getLegalName(),w.getRfc(),w.getStreet(),w.getNeighborhood(),w.getMunicipality(),w.getState(),w.getPostalCode(),w.getPhone(),w.getEmail(),o.getAssignedMechanic()==null?null:o.getAssignedMechanic().getId(),o.getAssignedMechanic()==null?null:o.getAssignedMechanic().getName(),o.getCreatedBy().getName(),o.getReportedIssue(),o.getServiceType(),o.getPriority(),o.getReceivedMileage(),o.getFuelLevel(),o.isHasJack(),o.isHasSpareTire(),o.isDamageDents(),o.isDamageScratches(),o.isDamageBrokenGlass(),o.isDamageDamagedHeadlight(),o.isDamageOther(),o.getDamageDetails(),o.getWorkDescription(),o.getBelongings(),o.getGeneralNotes(),o.getDiagnosisSummary(),o.getEstimatedDeliveryAt(),o.getDeliveredAt(),o.getStatus(),o.getOpenedAt(),o.getUpdatedAt(),o.getClosedAt(),works.findByServiceOrderId(o.getId()).stream().map(x->new WorkResponse(x.getId(),x.getDescription())).toList(),parts.findByServiceOrderId(o.getId()).stream().map(x->new PartResponse(x.getId(),x.getDescription(),x.getQuantity(),x.getSuppliedBy(),x.isReturnOldPart())).toList(),photos.findByServiceOrderIdOrderByCreatedAtAsc(o.getId()).stream().map(this::photo).toList(),fs,is,qs);}
    private String name(Customer c){return String.join(" ",c.getFirstName(),c.getLastName(),c.getSecondLastName());} private FaultResponse fault(ServiceOrderFault f){return new FaultResponse(f.getId(),f.getDescription(),f.getDiagnosis(),f.getStatus(),f.getReportedBy().getName(),f.getCreatedAt(),f.getUpdatedAt());} private PhotoResponse photo(ServiceOrderPhoto p){return new PhotoResponse(p.getId(),p.getPhotoPath(),p.getUploadedBy().getName(),p.getCreatedAt());} private QuoteResponse quote(ServiceQuote q){return new QuoteResponse(q.getId(),q.getFolio(),q.getVersionNumber(),q.getStatus(),q.getDecisionReason(),q.getDecisionChannel(),q.getDecidedAt(),q.getDecidedBy()==null?null:q.getDecidedBy().getName(),q.getValidUntil(),q.getSubtotal(),q.getTax(),q.getTotal(),q.getCreatedAt(),quoteLines.findByServiceQuoteIdOrderByIdAsc(q.getId()).stream().map(x->new QuoteLineResponse(x.getId(),x.getLineType(),x.getDescription(),x.getProvidedBy(),x.getQuantity(),x.getUnitPrice(),x.getLaborUnitPrice(),x.getLineTotal())).toList());}
    private InspectionResponse inspection(ServiceOrderInspection item){return new InspectionResponse(item.getId(),item.getInspectionCode(),item.getResult(),item.getComment(),item.getPhotoPath(),item.getUpdatedAt());}
}

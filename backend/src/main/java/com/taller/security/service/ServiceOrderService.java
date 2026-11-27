package com.taller.security.service;

import com.taller.security.dto.ServiceOrderDtos.CreateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.CreateServiceOrderRequest;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.UpdateFaultRequest;
import com.taller.security.dto.ServiceOrderDtos.UpdateServiceOrderStatusRequest;
import com.taller.security.model.Customer;
import com.taller.security.model.Role;
import com.taller.security.model.ServiceOrder;
import com.taller.security.model.ServiceOrderFault;
import com.taller.security.model.ServiceOrderStatus;
import com.taller.security.model.User;
import com.taller.security.model.Vehicle;
import com.taller.security.model.Workshop;
import com.taller.security.repository.CustomerRepository;
import com.taller.security.repository.ServiceOrderFaultRepository;
import com.taller.security.repository.ServiceOrderRepository;
import com.taller.security.repository.UserRepository;
import com.taller.security.repository.VehicleRepository;
import com.taller.security.repository.WorkshopRepository;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceOrderService {
    private final ServiceOrderRepository serviceOrderRepository;
    private final ServiceOrderFaultRepository faultRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final WorkshopRepository workshopRepository;
    private final UserRepository userRepository;

    public ServiceOrderService(
            ServiceOrderRepository serviceOrderRepository,
            ServiceOrderFaultRepository faultRepository,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            WorkshopRepository workshopRepository,
            UserRepository userRepository
    ) {
        this.serviceOrderRepository = serviceOrderRepository;
        this.faultRepository = faultRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.workshopRepository = workshopRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ServiceOrderResponse createOrder(CreateServiceOrderRequest request, String actorEmail) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(request.vehicleId(), customer.getId())
                .orElseThrow(() -> new IllegalArgumentException("El vehículo no pertenece al cliente seleccionado"));
        Workshop workshop = workshopRepository.findById(request.workshopId())
                .orElseThrow(() -> new IllegalArgumentException("Taller no encontrado"));
        User mechanic = userRepository.findById(request.mechanicUserId())
                .orElseThrow(() -> new IllegalArgumentException("Técnico no encontrado"));
        if (!mechanic.isEnabled() || !mechanic.getRoles().contains(Role.MECANICO)) {
            throw new IllegalArgumentException("El usuario asignado debe ser un técnico activo");
        }
        User actor = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado"));

        ServiceOrder order = new ServiceOrder();
        order.setCustomer(customer);
        order.setVehicle(vehicle);
        order.setWorkshop(workshop);
        order.setAssignedMechanic(mechanic);
        order.setCreatedBy(actor);
        order.setReportedIssue(normalize(request.reportedIssue()));
        return toResponse(serviceOrderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<ServiceOrderResponse> listForMechanic(String mechanicEmail) {
        return toResponses(serviceOrderRepository.findByAssignedMechanicEmailOrderByUpdatedAtDesc(mechanicEmail));
    }

    @Transactional(readOnly = true)
    public List<ServiceOrderResponse> listForCustomer(String customerEmail) {
        Customer customer = customerRepository.findByPortalUserEmail(customerEmail)
                .orElseThrow(() -> new IllegalArgumentException("No hay un cliente vinculado a esta cuenta"));
        return toResponses(serviceOrderRepository.findByCustomerIdOrderByUpdatedAtDesc(customer.getId()));
    }

    @Transactional
    public ServiceOrderResponse updateOrderStatus(Long orderId, UpdateServiceOrderStatusRequest request, String mechanicEmail) {
        ServiceOrder order = getAssignedOpenOrder(orderId, mechanicEmail);
        if (request.status() == ServiceOrderStatus.CERRADA) {
            order.close();
        } else {
            order.setStatus(request.status());
        }
        return toResponse(order);
    }

    @Transactional
    public FaultResponse addFault(Long orderId, CreateFaultRequest request, String mechanicEmail) {
        ServiceOrder order = getAssignedOpenOrder(orderId, mechanicEmail);
        User mechanic = userRepository.findByEmail(mechanicEmail).orElseThrow();
        ServiceOrderFault fault = new ServiceOrderFault();
        fault.setServiceOrder(order);
        fault.setDescription(normalize(request.description()));
        fault.setReportedBy(mechanic);
        faultRepository.save(fault);
        if (order.getStatus() == ServiceOrderStatus.ABIERTA) {
            order.setStatus(ServiceOrderStatus.EN_DIAGNOSTICO);
        }
        return toFaultResponse(fault);
    }

    @Transactional
    public FaultResponse updateFault(Long orderId, Long faultId, UpdateFaultRequest request, String mechanicEmail) {
        getAssignedOpenOrder(orderId, mechanicEmail);
        ServiceOrderFault fault = faultRepository.findByIdAndServiceOrderId(faultId, orderId)
                .orElseThrow(() -> new IllegalArgumentException("Falla no encontrada"));
        fault.setDiagnosis(request.diagnosis() == null || request.diagnosis().isBlank() ? null : normalize(request.diagnosis()));
        fault.setStatus(request.status());
        return toFaultResponse(fault);
    }

    private ServiceOrder getAssignedOpenOrder(Long orderId, String mechanicEmail) {
        ServiceOrder order = serviceOrderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Orden no encontrada"));
        if (!order.getAssignedMechanic().getEmail().equalsIgnoreCase(mechanicEmail)) {
            throw new IllegalArgumentException("La orden no está asignada al técnico autenticado");
        }
        if (order.getStatus() == ServiceOrderStatus.CERRADA) {
            throw new IllegalArgumentException("No se puede modificar una orden cerrada");
        }
        return order;
    }

    private ServiceOrderResponse toResponse(ServiceOrder order) {
        return toResponse(order, faultRepository.findByServiceOrderIdOrderByCreatedAtAsc(order.getId()));
    }

    private List<ServiceOrderResponse> toResponses(List<ServiceOrder> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<Long, List<ServiceOrderFault>> faultsByOrder = faultRepository
                .findByServiceOrderIdInOrderByCreatedAtAsc(orders.stream().map(ServiceOrder::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(fault -> fault.getServiceOrder().getId()));
        return orders.stream()
                .map(order -> toResponse(order, faultsByOrder.getOrDefault(order.getId(), Collections.emptyList())))
                .toList();
    }

    private ServiceOrderResponse toResponse(ServiceOrder order, List<ServiceOrderFault> faults) {
        Vehicle vehicle = order.getVehicle();
        return new ServiceOrderResponse(
                order.getId(), order.getCustomer().getId(), customerName(order.getCustomer()), vehicle.getId(),
                String.join(" ", vehicle.getMake(), vehicle.getModel(), vehicle.getPlate()),
                order.getWorkshop().getId(), order.getWorkshop().getName(),
                order.getAssignedMechanic().getId(), order.getAssignedMechanic().getName(), order.getReportedIssue(),
                order.getStatus(), order.getOpenedAt(), order.getUpdatedAt(), order.getClosedAt(),
                faults.stream().map(this::toFaultResponse).toList()
        );
    }

    private FaultResponse toFaultResponse(ServiceOrderFault fault) {
        return new FaultResponse(fault.getId(), fault.getDescription(), fault.getDiagnosis(), fault.getStatus(),
                fault.getReportedBy().getName(), fault.getCreatedAt(), fault.getUpdatedAt());
    }

    private String customerName(Customer customer) {
        return String.join(" ", customer.getFirstName(), customer.getLastName(), customer.getSecondLastName());
    }

    private String normalize(String text) {
        return text.trim().replaceAll("\\s+", " ");
    }
}

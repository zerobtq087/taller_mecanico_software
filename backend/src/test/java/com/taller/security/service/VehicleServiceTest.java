package com.taller.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taller.security.dto.VehicleDtos.VehicleRequest;
import com.taller.security.dto.VehicleDtos.VehicleStatusRequest;
import com.taller.security.dto.VehicleDtos.VehicleTransferRequest;
import com.taller.security.dto.VehicleDtos.VehicleUpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taller.security.model.Customer;
import com.taller.security.model.StatusCatalog;
import com.taller.security.model.User;
import com.taller.security.model.Vehicle;
import com.taller.security.model.VehicleAudit;
import com.taller.security.model.VehicleOwnershipHistory;
import com.taller.security.repository.CustomerRepository;
import com.taller.security.repository.CustomerWorkshopRepository;
import com.taller.security.repository.UserRepository;
import com.taller.security.repository.VehicleOwnershipHistoryRepository;
import com.taller.security.repository.VehicleAuditRepository;
import com.taller.security.repository.VehicleRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {
    @Mock private VehicleRepository vehicleRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerWorkshopRepository customerWorkshopRepository;
    @Mock private StatusCatalogService statusCatalogService;
    @Mock private VehicleOwnershipHistoryRepository ownershipHistoryRepository;
    @Mock private VehicleAuditRepository vehicleAuditRepository;
    @Mock private UserRepository userRepository;

    private VehicleService vehicleService;

    @BeforeEach
    void setUp() {
        vehicleService = new VehicleService(
                vehicleRepository,
                customerRepository,
                customerWorkshopRepository,
                statusCatalogService,
                ownershipHistoryRepository,
                vehicleAuditRepository,
                userRepository,
                new ObjectMapper()
        );
    }

    @Test
    void createVehicleRejectsVinRegisteredForAnotherCustomerWithoutSaving() {
        Customer selectedCustomer = activeCustomer(1L);
        Customer otherCustomer = activeCustomer(2L);
        Vehicle existingVehicle = activeVehicle(otherCustomer);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(selectedCustomer));
        when(vehicleRepository.findByVin("3N1CN8AP3NK238145")).thenReturn(Optional.of(existingVehicle));

        assertThatThrownBy(() -> vehicleService.createVehicle(1L, validRequest(), "secretaria@taller.local"))
                .isInstanceOf(VehicleDuplicateException.class)
                .hasMessage("Este vehiculo ya esta registrado para otro cliente. No se muestran datos del propietario");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void transferVehicleClosesPreviousOwnershipAndCreatesNewActiveOwnership() {
        Customer previousCustomer = activeCustomer(1L);
        Customer newCustomer = activeCustomer(2L);
        User actor = new User();
        actor.setName("Secretaria");
        Vehicle vehicle = activeVehicle(previousCustomer);
        VehicleOwnershipHistory previousOwnership = new VehicleOwnershipHistory();
        previousOwnership.setVehicle(vehicle);
        previousOwnership.setCustomer(previousCustomer);
        previousOwnership.setOwnershipStatus(VehicleOwnershipHistory.ACTIVO);

        when(vehicleRepository.findByIdForTransfer(100L)).thenReturn(Optional.of(vehicle));
        when(customerRepository.findById(2L)).thenReturn(Optional.of(newCustomer));
        when(userRepository.findByEmail("secretaria@taller.local")).thenReturn(Optional.of(actor));
        when(ownershipHistoryRepository.findByVehicleIdAndReleasedAtIsNull(100L))
                .thenReturn(Optional.of(previousOwnership));
        when(ownershipHistoryRepository.save(any(VehicleOwnershipHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        vehicleService.transferVehicle(1L, 100L, new VehicleTransferRequest(2L, "Venta documentada"), "secretaria@taller.local");

        assertThat(vehicle.getCustomer()).isSameAs(newCustomer);
        assertThat(previousOwnership.getOwnershipStatus()).isEqualTo(VehicleOwnershipHistory.BAJA);
        assertThat(previousOwnership.getReleaseReason()).isEqualTo("Venta documentada");
        assertThat(previousOwnership.getReleasedBy()).isSameAs(actor);
        ArgumentCaptor<VehicleOwnershipHistory> ownershipCaptor = ArgumentCaptor.forClass(VehicleOwnershipHistory.class);
        verify(ownershipHistoryRepository).save(ownershipCaptor.capture());
        assertThat(ownershipCaptor.getValue().getCustomer()).isSameAs(newCustomer);
        assertThat(ownershipCaptor.getValue().getOwnershipStatus()).isEqualTo(VehicleOwnershipHistory.ACTIVO);
    }

    @Test
    void lookupVehicleReturnsVehicleOwnerAndAssociatedWorkshopsForVin() {
        Customer customer = activeCustomer(1L);
        customer.setFirstName("ana");
        customer.setLastName("lopez");
        customer.setSecondLastName("diaz");
        Vehicle vehicle = activeVehicle(customer);
        vehicle.setVin("3N1CN8AP3NK238145");
        vehicle.setPlate("ABC-1234");
        vehicle.setMake("nissan");
        vehicle.setModel("versa");
        vehicle.setYear(2024);
        vehicle.setVersion("sense");
        vehicle.setColor("blanco");
        vehicle.setSerialNumber("SERIE-001");

        when(vehicleRepository.findByVin("3N1CN8AP3NK238145")).thenReturn(Optional.of(vehicle));
        when(customerWorkshopRepository.findByCustomerIdOrderByWorkshopNameAsc(1L)).thenReturn(java.util.List.of());

        var result = vehicleService.lookupVehicle("3n1cn8ap3nk238145", null);

        assertThat(result.vin()).isEqualTo("3N1CN8AP3NK238145");
        assertThat(result.customer().fullName()).isEqualTo("ana lopez diaz");
        assertThat(result.customer().status()).isEqualTo(StatusCatalogService.ACTIVO);
        verify(vehicleRepository, never()).findByPlate(any());
    }

    @Test
    void lookupVehicleReturnsVehicleForNormalizedPlate() {
        Customer customer = activeCustomer(1L);
        Vehicle vehicle = activeVehicle(customer);
        vehicle.setPlate("ABC-1234");
        when(vehicleRepository.findByPlate("ABC-1234")).thenReturn(Optional.of(vehicle));
        when(customerWorkshopRepository.findByCustomerIdOrderByWorkshopNameAsc(1L)).thenReturn(java.util.List.of());

        var result = vehicleService.lookupVehicle(null, "abc-1234");

        assertThat(result.plate()).isEqualTo("ABC-1234");
        verify(vehicleRepository, never()).findByVin(any());
    }

    @Test
    void lookupVehicleUsesNotFoundExceptionForUnknownVin() {
        when(vehicleRepository.findByVin("3N1CN8AP3NK238145")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.lookupVehicle("3N1CN8AP3NK238145", null))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessage("No se encontro un vehiculo con ese VIN");
    }

    @Test
    void updateVehicleKeepsVinAndAuditsTheChange() {
        Customer customer = activeCustomer(1L);
        Vehicle vehicle = activeVehicle(customer);
        vehicle.setVin("3N1CN8AP3NK238145");
        vehicle.setPlate("ABC-1234");
        vehicle.setMake("nissan");
        vehicle.setModel("versa");
        vehicle.setYear(2024);
        vehicle.setVersion("sense");
        vehicle.setColor("blanco");
        vehicle.setSerialNumber("SERIE-001");
        User actor = new User();
        actor.setName("Secretaria");
        when(vehicleRepository.findByIdAndCustomerId(100L, 1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.findByVin(vehicle.getVin())).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.findByPlate("XYZ-9876")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("secretaria@taller.local")).thenReturn(Optional.of(actor));

        vehicleService.updateVehicle(1L, 100L, validUpdateRequest(), "secretaria@taller.local");

        assertThat(vehicle.getVin()).isEqualTo("3N1CN8AP3NK238145");
        assertThat(vehicle.getPlate()).isEqualTo("XYZ-9876");
        ArgumentCaptor<VehicleAudit> auditCaptor = ArgumentCaptor.forClass(VehicleAudit.class);
        verify(vehicleAuditRepository).save(auditCaptor.capture());
        assertThat(auditCaptor.getValue().getAction()).isEqualTo(VehicleAudit.ACTUALIZACION);
        assertThat(auditCaptor.getValue().getBeforeSnapshot()).contains("ABC-1234");
        assertThat(auditCaptor.getValue().getAfterSnapshot()).contains("XYZ-9876");
    }

    @Test
    void deactivateAndActivateVehiclePreserveAnAuditTrail() {
        Customer customer = activeCustomer(1L);
        Vehicle vehicle = activeVehicle(customer);
        User actor = new User();
        actor.setName("Gerente");
        when(vehicleRepository.findByIdAndCustomerId(100L, 1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findByEmail("gerente@taller.local")).thenReturn(Optional.of(actor));
        when(statusCatalogService.getRequired(StatusCatalogService.SUSPENDIDO)).thenReturn(status(StatusCatalogService.SUSPENDIDO));
        when(statusCatalogService.getRequired(StatusCatalogService.ACTIVO)).thenReturn(activeStatus());

        vehicleService.deactivateVehicle(1L, 100L, new VehicleStatusRequest("Vehículo fuera de servicio"), "gerente@taller.local");
        assertThat(vehicle.getStatus().getStrValor()).isEqualTo(StatusCatalogService.SUSPENDIDO);
        vehicleService.activateVehicle(1L, 100L, new VehicleStatusRequest("Vehículo revisado"), "gerente@taller.local");
        assertThat(vehicle.getStatus().getStrValor()).isEqualTo(StatusCatalogService.ACTIVO);

        ArgumentCaptor<VehicleAudit> auditCaptor = ArgumentCaptor.forClass(VehicleAudit.class);
        verify(vehicleAuditRepository, org.mockito.Mockito.times(2)).save(auditCaptor.capture());
        assertThat(auditCaptor.getAllValues()).extracting(VehicleAudit::getAction)
                .containsExactly(VehicleAudit.DESACTIVACION, VehicleAudit.ACTIVACION);
    }

    private Customer activeCustomer(Long id) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", id);
        customer.setStatus(activeStatus());
        return customer;
    }

    private Vehicle activeVehicle(Customer customer) {
        Vehicle vehicle = new Vehicle();
        ReflectionTestUtils.setField(vehicle, "id", 100L);
        vehicle.setCustomer(customer);
        vehicle.setStatus(activeStatus());
        return vehicle;
    }

    private StatusCatalog activeStatus() {
        return status(StatusCatalogService.ACTIVO);
    }

    private StatusCatalog status(String value) {
        StatusCatalog status = new StatusCatalog();
        status.setStrValor(value);
        return status;
    }

    private VehicleRequest validRequest() {
        return new VehicleRequest(
                "3N1CN8AP3NK238145",
                "ABC-1234",
                "Nissan",
                "Versa",
                2024,
                "Sense",
                "Blanco",
                15000,
                "SERIE-001"
        );
    }

    private VehicleUpdateRequest validUpdateRequest() {
        return new VehicleUpdateRequest(
                "XYZ-9876",
                "Nissan",
                "Versa",
                2025,
                "Advance",
                "Azul",
                18000,
                "SERIE-002"
        );
    }
}

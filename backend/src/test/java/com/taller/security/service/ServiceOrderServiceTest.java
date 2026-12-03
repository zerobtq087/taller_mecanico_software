package com.taller.security.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.taller.security.dto.ServiceOrderDtos.CreateQuoteRequest;
import com.taller.security.model.ServiceOrder;
import com.taller.security.repository.CustomerRepository;
import com.taller.security.repository.ServiceOrderFaultRepository;
import com.taller.security.repository.ServiceOrderHistoryRepository;
import com.taller.security.repository.ServiceOrderInspectionRepository;
import com.taller.security.repository.ServiceOrderPartRepository;
import com.taller.security.repository.ServiceOrderPhotoRepository;
import com.taller.security.repository.ServiceOrderRepository;
import com.taller.security.repository.ServiceOrderWorkRepository;
import com.taller.security.repository.ServiceQuoteLineRepository;
import com.taller.security.repository.ServiceQuoteRepository;
import com.taller.security.repository.UserRepository;
import com.taller.security.repository.VehicleRepository;
import com.taller.security.repository.WorkshopRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServiceOrderServiceTest {
    @Mock private ServiceOrderRepository orders;
    private ServiceOrderService service;

    @BeforeEach
    void setUp() {
        service = new ServiceOrderService(
                orders,
                mock(ServiceOrderFaultRepository.class),
                mock(ServiceOrderWorkRepository.class),
                mock(ServiceOrderPartRepository.class),
                mock(ServiceOrderPhotoRepository.class),
                mock(ServiceOrderHistoryRepository.class),
                mock(ServiceOrderInspectionRepository.class),
                mock(ServiceQuoteRepository.class),
                mock(ServiceQuoteLineRepository.class),
                mock(CustomerRepository.class),
                mock(VehicleRepository.class),
                mock(WorkshopRepository.class),
                mock(UserRepository.class),
                mock(FileStorageService.class)
        );
    }

    @Test
    void doesNotCreateQuoteBeforeTechnicianFinishesDiagnosis() {
        ServiceOrder order = new ServiceOrder();
        when(orders.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.createQuote(
                1L,
                new CreateQuoteRequest(Instant.now().plusSeconds(3600), List.of()),
                "recepcion@example.test"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Falta el diagnóstico del técnico");
    }

    @Test
    void doesNotDeliverVehicleBeforeQuoteIsApproved() {
        ServiceOrder order = new ServiceOrder();
        when(orders.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.deliver(1L, "recepcion@example.test"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("debe aprobar la cotización");
    }
}

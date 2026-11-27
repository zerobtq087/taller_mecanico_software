package com.taller.security.repository;

import com.taller.security.model.ServiceOrderFault;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOrderFaultRepository extends JpaRepository<ServiceOrderFault, Long> {
    List<ServiceOrderFault> findByServiceOrderIdOrderByCreatedAtAsc(Long serviceOrderId);

    List<ServiceOrderFault> findByServiceOrderIdInOrderByCreatedAtAsc(List<Long> serviceOrderIds);

    Optional<ServiceOrderFault> findByIdAndServiceOrderId(Long id, Long serviceOrderId);
}

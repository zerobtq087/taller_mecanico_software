package com.taller.security.repository;

import com.taller.security.model.ServiceOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {
    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    List<ServiceOrder> findByAssignedMechanicEmailOrderByUpdatedAtDesc(String email);

    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    List<ServiceOrder> findByCustomerIdOrderByUpdatedAtDesc(Long customerId);

    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    Optional<ServiceOrder> findById(Long id);
}

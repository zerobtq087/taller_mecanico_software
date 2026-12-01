package com.taller.security.repository;

import com.taller.security.model.ServiceOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {
    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    List<ServiceOrder> findByAssignedMechanicEmailOrderByUpdatedAtDesc(String email);

    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    List<ServiceOrder> findByCustomerIdOrderByUpdatedAtDesc(Long customerId);

    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic"})
    Optional<ServiceOrder> findById(Long id);

    boolean existsByVehicleIdAndStatusNot(Long vehicleId, com.taller.security.model.ServiceOrderStatus status);

    @EntityGraph(attributePaths = {"customer", "vehicle", "workshop", "assignedMechanic", "createdBy"})
    @Query("""
        select o from ServiceOrder o where (:search = '' or lower(o.folio) like lower(concat('%', :search, '%'))
        or lower(concat(o.customer.firstName, ' ', o.customer.lastName, ' ', o.customer.secondLastName)) like lower(concat('%', :search, '%'))
        or lower(o.vehicle.plate) like lower(concat('%', :search, '%'))) and (:status is null or o.status = :status)
        and (:mechanicId is null or o.assignedMechanic.id = :mechanicId)
        """)
    Page<ServiceOrder> searchAdministration(@Param("search") String search, @Param("status") com.taller.security.model.ServiceOrderStatus status, @Param("mechanicId") Long mechanicId, Pageable pageable);
}

package com.taller.security.repository;

import com.taller.security.model.Vehicle;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    long countByCustomerId(Long customerId);

    Optional<Vehicle> findByIdAndCustomerId(Long id, Long customerId);

    boolean existsByVin(String vin);

    boolean existsByPlate(String plate);

    Optional<Vehicle> findByVin(String vin);

    Optional<Vehicle> findByPlate(String plate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v join fetch v.customer where v.id = :vehicleId")
    Optional<Vehicle> findByIdForTransfer(@Param("vehicleId") Long vehicleId);
}

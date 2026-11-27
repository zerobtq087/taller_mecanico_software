package com.taller.security.repository;

import com.taller.security.model.VehicleOwnershipHistory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleOwnershipHistoryRepository extends JpaRepository<VehicleOwnershipHistory, Long> {
    Optional<VehicleOwnershipHistory> findByVehicleIdAndReleasedAtIsNull(Long vehicleId);

    List<VehicleOwnershipHistory> findByVehicleIdOrderByAssignedAtDesc(Long vehicleId);
}

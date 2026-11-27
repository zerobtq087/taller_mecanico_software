package com.taller.security.repository;

import com.taller.security.model.VehicleAudit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleAuditRepository extends JpaRepository<VehicleAudit, Long> {
    List<VehicleAudit> findByVehicleIdOrderByPerformedAtDesc(Long vehicleId);
}

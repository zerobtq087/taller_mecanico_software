package com.taller.security.repository;

import com.taller.security.model.ServiceOrderInspection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOrderInspectionRepository extends JpaRepository<ServiceOrderInspection, Long> {
    List<ServiceOrderInspection> findByServiceOrderIdOrderByInspectionCodeAsc(Long serviceOrderId);
    Optional<ServiceOrderInspection> findByServiceOrderIdAndInspectionCode(Long serviceOrderId, String inspectionCode);
    void deleteByServiceOrderId(Long serviceOrderId);
}

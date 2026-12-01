package com.taller.security.repository;
import com.taller.security.model.ServiceOrderPart;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceOrderPartRepository extends JpaRepository<ServiceOrderPart, Long> { List<ServiceOrderPart> findByServiceOrderId(Long orderId); void deleteByServiceOrderId(Long orderId); }

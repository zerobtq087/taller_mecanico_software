package com.taller.security.repository;
import com.taller.security.model.ServiceOrderWork;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceOrderWorkRepository extends JpaRepository<ServiceOrderWork, Long> { List<ServiceOrderWork> findByServiceOrderId(Long orderId); void deleteByServiceOrderId(Long orderId); }

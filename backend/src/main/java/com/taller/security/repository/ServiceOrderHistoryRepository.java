package com.taller.security.repository;
import com.taller.security.model.ServiceOrderHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceOrderHistoryRepository extends JpaRepository<ServiceOrderHistory, Long> { List<ServiceOrderHistory> findByServiceOrderIdOrderByPerformedAtAsc(Long orderId); }

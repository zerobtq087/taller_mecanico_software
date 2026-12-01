package com.taller.security.repository;
import com.taller.security.model.ServiceQuote;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceQuoteRepository extends JpaRepository<ServiceQuote, Long> { List<ServiceQuote> findByServiceOrderIdOrderByVersionNumberDesc(Long orderId); Optional<ServiceQuote> findTopByServiceOrderIdOrderByVersionNumberDesc(Long orderId); }

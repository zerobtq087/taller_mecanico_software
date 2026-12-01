package com.taller.security.repository;
import com.taller.security.model.ServiceQuoteLine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceQuoteLineRepository extends JpaRepository<ServiceQuoteLine, Long> { List<ServiceQuoteLine> findByServiceQuoteIdOrderByIdAsc(Long quoteId); }

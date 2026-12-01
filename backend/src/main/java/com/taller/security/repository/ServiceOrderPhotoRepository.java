package com.taller.security.repository;
import com.taller.security.model.ServiceOrderPhoto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceOrderPhotoRepository extends JpaRepository<ServiceOrderPhoto, Long> { List<ServiceOrderPhoto> findByServiceOrderIdOrderByCreatedAtAsc(Long orderId); long countByServiceOrderId(Long orderId); }

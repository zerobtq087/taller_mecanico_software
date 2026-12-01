package com.taller.security.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "service_order_history")
public class ServiceOrderHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "service_order_id", nullable = false) private ServiceOrder serviceOrder;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "performed_by_user_id", nullable = false) private User performedBy;
    @Column(nullable = false, length = 60) private String action;
    @Column(nullable = false, length = 1600) private String detail;
    @Column(nullable = false, updatable = false) private Instant performedAt = Instant.now();
    public Long getId() { return id; }
    public ServiceOrder getServiceOrder() { return serviceOrder; }
    public void setServiceOrder(ServiceOrder serviceOrder) { this.serviceOrder = serviceOrder; }
    public User getPerformedBy() { return performedBy; }
    public void setPerformedBy(User performedBy) { this.performedBy = performedBy; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public Instant getPerformedAt() { return performedAt; }
}

package com.taller.security.model;

import jakarta.persistence.*;

@Entity
@Table(name = "service_order_works")
public class ServiceOrderWork {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "service_order_id", nullable = false) private ServiceOrder serviceOrder;
    @Column(nullable = false, length = 400) private String description;
    public Long getId() { return id; }
    public ServiceOrder getServiceOrder() { return serviceOrder; }
    public void setServiceOrder(ServiceOrder serviceOrder) { this.serviceOrder = serviceOrder; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

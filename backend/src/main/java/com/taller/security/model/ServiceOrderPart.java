package com.taller.security.model;

import jakarta.persistence.*;

@Entity
@Table(name = "service_order_parts")
public class ServiceOrderPart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "service_order_id", nullable = false) private ServiceOrder serviceOrder;
    @Column(nullable = false, length = 240) private String description;
    @Column(nullable = false) private Integer quantity;
    @Column(nullable = false, length = 20) private String suppliedBy;
    @Column(nullable = false) private boolean returnOldPart;
    public Long getId() { return id; }
    public ServiceOrder getServiceOrder() { return serviceOrder; }
    public void setServiceOrder(ServiceOrder serviceOrder) { this.serviceOrder = serviceOrder; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getSuppliedBy() { return suppliedBy; }
    public void setSuppliedBy(String suppliedBy) { this.suppliedBy = suppliedBy; }
    public boolean isReturnOldPart() { return returnOldPart; }
    public void setReturnOldPart(boolean returnOldPart) { this.returnOldPart = returnOldPart; }
}

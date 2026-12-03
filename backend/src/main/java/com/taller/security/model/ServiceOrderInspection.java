package com.taller.security.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "service_order_inspections", uniqueConstraints = @UniqueConstraint(name = "uk_order_inspection_code", columnNames = {"service_order_id", "inspection_code"}))
public class ServiceOrderInspection {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "service_order_id", nullable = false) private ServiceOrder serviceOrder;
    @Column(name = "inspection_code", nullable = false, length = 40) private String inspectionCode;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private InspectionResult result;
    @Column(length = 1000) private String comment;
    @Column(length = 500) private String photoPath;
    @Column(nullable = false) private Instant updatedAt = Instant.now();
    public Long getId() { return id; }
    public ServiceOrder getServiceOrder() { return serviceOrder; }
    public void setServiceOrder(ServiceOrder serviceOrder) { this.serviceOrder = serviceOrder; }
    public String getInspectionCode() { return inspectionCode; }
    public void setInspectionCode(String inspectionCode) { this.inspectionCode = inspectionCode; }
    public InspectionResult getResult() { return result; }
    public void setResult(InspectionResult result) { this.result = result; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch() { this.updatedAt = Instant.now(); }
}

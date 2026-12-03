package com.taller.security.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "service_quote_lines")
public class ServiceQuoteLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "service_quote_id", nullable = false) private ServiceQuote serviceQuote;
    @Column(nullable = false, length = 20) private String lineType;
    @Column(nullable = false, length = 300) private String description;
    @Column(length = 20) private String providedBy;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal quantity;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(precision = 12, scale = 2) private BigDecimal laborUnitPrice;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal lineTotal;
    public Long getId() { return id; }
    public ServiceQuote getServiceQuote() { return serviceQuote; }
    public void setServiceQuote(ServiceQuote serviceQuote) { this.serviceQuote = serviceQuote; }
    public String getLineType() { return lineType; }
    public void setLineType(String lineType) { this.lineType = lineType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProvidedBy() { return providedBy; }
    public void setProvidedBy(String providedBy) { this.providedBy = providedBy; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getLaborUnitPrice() { return laborUnitPrice; }
    public void setLaborUnitPrice(BigDecimal laborUnitPrice) { this.laborUnitPrice = laborUnitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}

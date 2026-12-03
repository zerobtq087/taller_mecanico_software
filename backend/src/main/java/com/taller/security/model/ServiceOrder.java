package com.taller.security.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "service_orders")
public class ServiceOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workshop_id", nullable = false)
    private Workshop workshop;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_mechanic_id")
    private User assignedMechanic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    @Column(name = "reported_issue", nullable = false, length = 600)
    private String reportedIssue;

    @Column(unique = true, length = 30)
    private String folio;

    @Column(nullable = false, length = 30)
    private String serviceType;

    @Column(nullable = false, length = 12)
    private String priority = "NORMAL";

    private Integer receivedMileage;

    @Column(length = 30)
    private String fuelLevel;

    @Column(length = 1200)
    private String vehicleCondition;

    @Column(nullable = false)
    private boolean hasJack;

    @Column(nullable = false)
    private boolean hasSpareTire;

    @Column(nullable = false)
    private boolean damageDents;

    @Column(nullable = false)
    private boolean damageScratches;

    @Column(nullable = false)
    private boolean damageBrokenGlass;

    @Column(nullable = false)
    private boolean damageDamagedHeadlight;

    @Column(nullable = false)
    private boolean damageOther;

    @Column(length = 1200)
    private String damageDetails;

    @Column(nullable = false, length = 1200)
    private String workDescription;

    @Column(length = 1200)
    private String belongings;

    @Column(length = 1200)
    private String generalNotes;

    @Column(length = 1600)
    private String diagnosisSummary;

    private Instant estimatedDeliveryAt;

    private Instant deliveredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ServiceOrderStatus status = ServiceOrderStatus.RECIBIDA;

    @Column(nullable = false, updatable = false)
    private Instant openedAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    private Instant closedAt;

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public Workshop getWorkshop() { return workshop; }
    public void setWorkshop(Workshop workshop) { this.workshop = workshop; }
    public User getAssignedMechanic() { return assignedMechanic; }
    public void setAssignedMechanic(User assignedMechanic) { this.assignedMechanic = assignedMechanic; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public String getReportedIssue() { return reportedIssue; }
    public void setReportedIssue(String reportedIssue) { this.reportedIssue = reportedIssue; }
    public String getFolio() { return folio; }
    public void setFolio(String folio) { this.folio = folio; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public Integer getReceivedMileage() { return receivedMileage; }
    public void setReceivedMileage(Integer receivedMileage) { this.receivedMileage = receivedMileage; }
    public String getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(String fuelLevel) { this.fuelLevel = fuelLevel; }
    public String getVehicleCondition() { return vehicleCondition; }
    public void setVehicleCondition(String vehicleCondition) { this.vehicleCondition = vehicleCondition; }
    public boolean isHasJack() { return hasJack; }
    public void setHasJack(boolean hasJack) { this.hasJack = hasJack; }
    public boolean isHasSpareTire() { return hasSpareTire; }
    public void setHasSpareTire(boolean hasSpareTire) { this.hasSpareTire = hasSpareTire; }
    public boolean isDamageDents() { return damageDents; }
    public void setDamageDents(boolean damageDents) { this.damageDents = damageDents; }
    public boolean isDamageScratches() { return damageScratches; }
    public void setDamageScratches(boolean damageScratches) { this.damageScratches = damageScratches; }
    public boolean isDamageBrokenGlass() { return damageBrokenGlass; }
    public void setDamageBrokenGlass(boolean damageBrokenGlass) { this.damageBrokenGlass = damageBrokenGlass; }
    public boolean isDamageDamagedHeadlight() { return damageDamagedHeadlight; }
    public void setDamageDamagedHeadlight(boolean damageDamagedHeadlight) { this.damageDamagedHeadlight = damageDamagedHeadlight; }
    public boolean isDamageOther() { return damageOther; }
    public void setDamageOther(boolean damageOther) { this.damageOther = damageOther; }
    public String getDamageDetails() { return damageDetails; }
    public void setDamageDetails(String damageDetails) { this.damageDetails = damageDetails; }
    public String getWorkDescription() { return workDescription; }
    public void setWorkDescription(String workDescription) { this.workDescription = workDescription; }
    public String getBelongings() { return belongings; }
    public void setBelongings(String belongings) { this.belongings = belongings; }
    public String getGeneralNotes() { return generalNotes; }
    public void setGeneralNotes(String generalNotes) { this.generalNotes = generalNotes; }
    public String getDiagnosisSummary() { return diagnosisSummary; }
    public void setDiagnosisSummary(String diagnosisSummary) { this.diagnosisSummary = diagnosisSummary; }
    public Instant getEstimatedDeliveryAt() { return estimatedDeliveryAt; }
    public void setEstimatedDeliveryAt(Instant estimatedDeliveryAt) { this.estimatedDeliveryAt = estimatedDeliveryAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; this.updatedAt = Instant.now(); }
    public ServiceOrderStatus getStatus() { return status; }
    public void setStatus(ServiceOrderStatus status) { this.status = status; this.updatedAt = Instant.now(); }
    public Instant getOpenedAt() { return openedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getClosedAt() { return closedAt; }
    public void close() { this.status = ServiceOrderStatus.CANCELADA; this.closedAt = Instant.now(); this.updatedAt = Instant.now(); }
}

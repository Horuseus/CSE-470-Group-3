package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * F18 - one parcel sent to the customer for one finished SubOrder.
 * Staff record the courier, tracking number and dispatch date; the expected date comes from the courier's usual speed.
 */
@Entity
public class Shipment {

    public static final String DISPATCHED = "DISPATCHED";
    public static final String IN_TRANSIT = "IN_TRANSIT";
    public static final String DELIVERED = "DELIVERED";

    public static final String LOW = "LOW";
    public static final String MEDIUM = "MEDIUM";
    public static final String HIGH = "HIGH";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    private SubOrder subOrder;

    @ManyToOne
    private Courier courier;

    private String trackingNumber;
    private LocalDate dispatchedOn;
    private LocalDate expectedOn;
    private LocalDate deliveredOn;
    private String status = DISPATCHED;

    private String riskAtDispatch = LOW;            // LOW, MEDIUM or HIGH when the parcel was sent
    @Column(length = 300) private String riskReason;

    @ManyToOne
    private User dispatchedBy;                      // the staff member who recorded it

    public Shipment() { }

    public Shipment(SubOrder subOrder, Courier courier, String trackingNumber, LocalDate dispatchedOn,
                    LocalDate expectedOn, String riskAtDispatch, String riskReason, User dispatchedBy) {
        this.subOrder = subOrder;
        this.courier = courier;
        this.trackingNumber = trackingNumber;
        this.dispatchedOn = dispatchedOn;
        this.expectedOn = expectedOn;
        this.riskAtDispatch = riskAtDispatch;
        this.riskReason = riskReason;
        this.dispatchedBy = dispatchedBy;
    }

    public boolean isDelivered() { return DELIVERED.equals(status); }

    /** Delivered on or before the expected date (used to build the courier's on-time history). */
    public boolean wasOnTime() {
        return isDelivered() && deliveredOn != null && !deliveredOn.isAfter(expectedOn);
    }

    /** Days past the expected date for a parcel that has not arrived yet (0 if not late). */
    public long daysLate(LocalDate today) {
        if (isDelivered() || expectedOn == null || !today.isAfter(expectedOn)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(expectedOn, today);
    }

    /** LATE = past the expected date; DUE_SOON = due today or tomorrow; NONE = fine or already delivered. */
    public String alertLevel(LocalDate today) {
        if (isDelivered() || expectedOn == null) {
            return "NONE";
        }
        if (today.isAfter(expectedOn)) {
            return "LATE";
        }
        if (!today.plusDays(1).isBefore(expectedOn)) {
            return "DUE_SOON";
        }
        return "NONE";
    }

    public String getStatusLabel() {
        return switch (status) {
            case DISPATCHED -> "Dispatched";
            case IN_TRANSIT -> "In transit";
            case DELIVERED -> "Delivered";
            default -> status;
        };
    }

    public Long getId() { return id; }
    public SubOrder getSubOrder() { return subOrder; }
    public Courier getCourier() { return courier; }
    public String getTrackingNumber() { return trackingNumber; }
    public LocalDate getDispatchedOn() { return dispatchedOn; }
    public LocalDate getExpectedOn() { return expectedOn; }
    public LocalDate getDeliveredOn() { return deliveredOn; }
    public void setDeliveredOn(LocalDate v) { this.deliveredOn = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getRiskAtDispatch() { return riskAtDispatch; }
    public String getRiskReason() { return riskReason; }
    public User getDispatchedBy() { return dispatchedBy; }
}
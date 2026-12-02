package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** F11 - a bulk purchase of one material organised by a cooperative member; other members pledge quantities. */
@Entity
public class GroupBuyRequest {

    public static final String OPEN = "OPEN";
    public static final String ORDERED = "ORDERED";
    public static final String CANCELLED = "CANCELLED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Material material;

    @ManyToOne(optional = false)
    private Weaver organizer;

    private double targetQuantity;      // the bulk quantity needed to get the group price
    private double groupPrice;          // price per unit if the target is reached
    private String supplier;
    private LocalDate deadline;
    private String status = OPEN;
    private LocalDate orderedOn;

    @Column(length = 500)
    private String note;

    private LocalDateTime createdOn = LocalDateTime.now();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<GroupBuyPledge> pledges = new ArrayList<>();

    public GroupBuyRequest() { }

    public GroupBuyRequest(Material material, Weaver organizer, double targetQuantity, double groupPrice,
                           String supplier, LocalDate deadline, String note) {
        this.material = material; this.organizer = organizer; this.targetQuantity = targetQuantity;
        this.groupPrice = groupPrice; this.supplier = supplier; this.deadline = deadline; this.note = note;
    }

    public double getTotalPledged() {
        double sum = 0;
        for (GroupBuyPledge pledge : pledges) {
            sum += pledge.getQuantity();
        }
        return sum;
    }

    public GroupBuyPledge pledgeOf(Long memberId) {
        for (GroupBuyPledge pledge : pledges) {
            if (pledge.getMember().getId().equals(memberId)) {
                return pledge;
            }
        }
        return null;
    }

    public boolean isOpen() { return OPEN.equals(status); }
    public boolean isAcceptingPledges() { return isOpen() && !deadline.isBefore(LocalDate.now()); }
    public boolean isTargetReached() { return getTotalPledged() >= targetQuantity; }
    public int getMemberCount() { return pledges.size(); }

    public int getProgressPercent() {
        if (targetQuantity <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(getTotalPledged() / targetQuantity * 100));
    }

    public String getStatusLabel() {
        if (ORDERED.equals(status)) return "Order placed";
        if (CANCELLED.equals(status)) return "Cancelled";
        return isAcceptingPledges() ? "Open" : "Deadline passed";
    }

    public String getGroupPriceLabel() { return Fmt.taka(groupPrice) + " / " + material.getUnit(); }
    public String getTargetLabel() { return Fmt.qty(targetQuantity) + " " + material.getUnit(); }
    public String getPledgedLabel() { return Fmt.qty(getTotalPledged()) + " " + material.getUnit(); }
    public String getRemainingLabel() { return Fmt.qty(Math.max(0, targetQuantity - getTotalPledged())) + " " + material.getUnit(); }

    public Long getId() { return id; }
    public Material getMaterial() { return material; }
    public Weaver getOrganizer() { return organizer; }
    public double getTargetQuantity() { return targetQuantity; }
    public double getGroupPrice() { return groupPrice; }
    public String getSupplier() { return supplier; }
    public LocalDate getDeadline() { return deadline; }
    public String getStatus() { return status; }              public void setStatus(String v) { this.status = v; }
    public LocalDate getOrderedOn() { return orderedOn; }     public void setOrderedOn(LocalDate v) { this.orderedOn = v; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedOn() { return createdOn; }
    public List<GroupBuyPledge> getPledges() { return pledges; }
}

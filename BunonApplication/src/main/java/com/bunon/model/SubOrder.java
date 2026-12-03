package com.bunon.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/**
 * F10: one weaver's part of a customer's order (created when the checkout is split).
 * F8: its milestones show the production progress.
 * F1: when a weaver puts it on a loom, its hours count as loom workload.
 * Plain loom jobs added in F1 have no order and no weaver.
 */
@Entity
public class SubOrder {

    public static final String PLACED = "PLACED";
    public static final String IN_PRODUCTION = "IN_PRODUCTION";
    public static final String COMPLETED = "COMPLETED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private int hoursRequired;
    private boolean done;

    @ManyToOne
    private Loom loom;

    @ManyToOne
    private Order order;

    @ManyToOne
    private Weaver weaver;

    private double subtotal;
    private double commission;
    private double weaverShare;
    private double shippingFee;
    private String status;

    @OneToMany(mappedBy = "subOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "subOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepNo")
    private List<Milestone> milestones = new ArrayList<>();

    public SubOrder() { }

    public SubOrder(String title, int hoursRequired, Loom loom) {
        this.title = title; this.hoursRequired = hoursRequired; this.loom = loom;
    }

    public SubOrder(Order order, Weaver weaver, String title) {
        this.order = order; this.weaver = weaver; this.title = title; this.status = PLACED;
    }

    public void createMilestones() {
        int step = 1;
        for (String stage : Milestone.STAGES) {
            milestones.add(new Milestone(this, stage, step++));
        }
    }

    public Milestone getNextMilestone() {
        for (Milestone m : milestones) {
            if (!Milestone.COMPLETED.equals(m.getStatus())) {
                return m;
            }
        }
        return null;
    }

    public int getProgressPercent() {
        if (milestones.isEmpty()) return 0;
        int finished = 0;
        for (Milestone m : milestones) {
            if (Milestone.COMPLETED.equals(m.getStatus())) finished++;
        }
        return finished * 100 / milestones.size();
    }

    public int getItemCount() {
        int total = 0;
        for (OrderItem item : items) total += item.getQuantity();
        return total;
    }

    public double getTotal() { return Fmt.round2(subtotal + shippingFee); }

    public String getStatus() { return status == null ? PLACED : status; }
    public void setStatus(String v) { this.status = v; }

    public String getStatusLabel() {
        return switch (getStatus()) {
            case IN_PRODUCTION -> "In production";
            case COMPLETED -> "Completed";
            default -> "Waiting for the weaver";
        };
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public int getHoursRequired() { return hoursRequired; }   public void setHoursRequired(int v) { this.hoursRequired = v; }
    public boolean isDone() { return done; }     public void setDone(boolean v) { this.done = v; }
    public Loom getLoom() { return loom; }       public void setLoom(Loom v) { this.loom = v; }
    public Order getOrder() { return order; }
    public Weaver getWeaver() { return weaver; }
    public double getSubtotal() { return subtotal; }       public void setSubtotal(double v) { this.subtotal = v; }
    public double getCommission() { return commission; }   public void setCommission(double v) { this.commission = v; }
    public double getWeaverShare() { return weaverShare; } public void setWeaverShare(double v) { this.weaverShare = v; }
    public double getShippingFee() { return shippingFee; } public void setShippingFee(double v) { this.shippingFee = v; }
    public List<OrderItem> getItems() { return items; }
    public List<Milestone> getMilestones() { return milestones; }
}

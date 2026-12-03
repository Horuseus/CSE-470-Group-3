package com.bunon.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** F10: one checkout. It is split into one SubOrder per weaver. */
@Entity
@Table(name = "orders")
public class Order {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User customer;

    private LocalDateTime placedOn;

    @Column(length = 500)
    private String deliveryAddress;

    @Column(length = 500)
    private String note;

    private double itemsTotal;
    private double shippingTotal;
    private double grandTotal;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<SubOrder> subOrders = new ArrayList<>();

    public Order() { }

    public Order(User customer, String deliveryAddress, String note) {
        this.customer = customer; this.deliveryAddress = deliveryAddress; this.note = note;
        this.placedOn = LocalDateTime.now();
    }

    public void setTotals(double itemsTotal, double shippingTotal) {
        this.itemsTotal = Fmt.round2(itemsTotal);
        this.shippingTotal = Fmt.round2(shippingTotal);
        this.grandTotal = Fmt.round2(itemsTotal + shippingTotal);
    }

    public String getStatus() {
        boolean allDone = !subOrders.isEmpty();
        boolean anyStarted = false;
        for (SubOrder s : subOrders) {
            if (!SubOrder.COMPLETED.equals(s.getStatus())) allDone = false;
            if (!SubOrder.PLACED.equals(s.getStatus())) anyStarted = true;
        }
        if (allDone) return SubOrder.COMPLETED;
        return anyStarted ? SubOrder.IN_PRODUCTION : SubOrder.PLACED;
    }

    public String getStatusLabel() {
        return switch (getStatus()) {
            case SubOrder.IN_PRODUCTION -> "In production";
            case SubOrder.COMPLETED -> "Completed";
            default -> "Placed";
        };
    }

    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public LocalDateTime getPlacedOn() { return placedOn; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public String getNote() { return note; }
    public double getItemsTotal() { return itemsTotal; }
    public double getShippingTotal() { return shippingTotal; }
    public double getGrandTotal() { return grandTotal; }
    public List<SubOrder> getSubOrders() { return subOrders; }
}

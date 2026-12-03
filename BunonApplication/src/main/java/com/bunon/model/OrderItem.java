package com.bunon.model;

import jakarta.persistence.*;

/** F10: one line of a SubOrder. Title and price are copied from the cart so later price changes do not alter the order. */
@Entity
public class OrderItem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private SubOrder subOrder;

    @ManyToOne
    private Product product;      // empty for custom orders

    private String title;
    private int quantity;
    private double unitPrice;
    private boolean custom;

    public OrderItem() { }

    public OrderItem(SubOrder subOrder, Product product, String title, int quantity, double unitPrice, boolean custom) {
        this.subOrder = subOrder; this.product = product; this.title = title;
        this.quantity = quantity; this.unitPrice = unitPrice; this.custom = custom;
    }

    public double getLineTotal() { return Fmt.round2(unitPrice * quantity); }

    public Long getId() { return id; }
    public SubOrder getSubOrder() { return subOrder; }
    public Product getProduct() { return product; }
    public String getTitle() { return title; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public boolean isCustom() { return custom; }
}

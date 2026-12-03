package com.bunon.model;

import jakarta.persistence.*;

/** F10: a line in the cart. Either a shop product, or an accepted quote of a custom request (F6/F7). */
@Entity
public class CartItem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Cart cart;

    @ManyToOne
    private Product product;

    @OneToOne
    private Quote quote;

    private int quantity;
    private double unitPrice;

    public CartItem() { }

    public CartItem(Cart cart, Product product, int quantity) {
        this.cart = cart; this.product = product; this.quantity = quantity; this.unitPrice = product.getPrice();
    }

    public CartItem(Cart cart, Quote quote) {
        this.cart = cart; this.quote = quote;
        this.quantity = quote.getRequest().getQuantity();
        this.unitPrice = quote.getUnitPrice();
    }

    public boolean isCustom() { return quote != null; }

    public String getTitle() {
        return product != null ? product.getTitle() : "Custom: " + quote.getRequest().getTitle();
    }

    public Weaver getWeaver() {
        return product != null ? product.getWeaver() : quote.getWeaver();
    }

    public double getLineTotal() { return Fmt.round2(unitPrice * quantity); }

    public Long getId() { return id; }
    public Cart getCart() { return cart; }
    public Product getProduct() { return product; }
    public Quote getQuote() { return quote; }
    public int getQuantity() { return quantity; }     public void setQuantity(int v) { this.quantity = v; }
    public double getUnitPrice() { return unitPrice; } public void setUnitPrice(double v) { this.unitPrice = v; }
}

package com.bunon.model;

import jakarta.persistence.*;

/**
 * F10: Represents one line item inside a Cart.
 * It can hold either a regular catalog Product OR an accepted custom Quote (F6).
 */
@Entity
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Cart cart;

    // Set if this is a normal store product
    @ManyToOne
    private Product product;

    // Set if this is a custom-made weaving quote (F6)
    @OneToOne
    private Quote quote;

    private int quantity;
    private double unitPrice;

    public CartItem() {
    }

    // Constructor 1: Adding a regular store product to the cart
    public CartItem(Cart cart, Product product, int quantity) {
        this.cart = cart;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = product.getPrice();
    }

    // Constructor 2: Adding an accepted custom quote to the cart
    public CartItem(Cart cart, Quote quote) {
        this.cart = cart;
        this.quote = quote;
        this.quantity = quote.getRequest().getQuantity();
        this.unitPrice = quote.getUnitPrice();
    }

    // Checks if this cart row came from a custom quote
    public boolean isCustom() {
        if (quote != null) {
            return true;
        }
        return false;
    }

    // Returns the weaver who will make this item
    public Weaver getWeaver() {
        if (isCustom()) {
            return quote.getWeaver();
        } else {
            return product.getWeaver();
        }
    }

    // Returns the display name of the item
    public String getTitle() {
        if (isCustom()) {
            return quote.getRequest().getTitle();
        } else {
            return product.getTitle();
        }
    }

    // Calculates total price for this row
    public double getLineTotal() {
        if (isCustom()) {
            return quote.getTotal();
        } else {
            return Fmt.round2(unitPrice * quantity);
        }
    }

    // --- Getters and Setters ---
    public Long getId() { return id; }
    public Cart getCart() { return cart; }
    public Product getProduct() { return product; }
    public Quote getQuote() { return quote; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
}
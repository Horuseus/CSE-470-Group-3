package com.bunon.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/** F10: a customer's shopping cart. It can hold items from several weavers. */
@Entity
public class Cart {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    private User customer;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CartItem> items = new ArrayList<>();

    public Cart() { }

    public Cart(User customer) { this.customer = customer; }

    public double getTotal() {
        double total = 0;
        for (CartItem item : items) total += item.getLineTotal();
        return Fmt.round2(total);
    }

    public int getItemCount() {
        int count = 0;
        for (CartItem item : items) count += item.getQuantity();
        return count;
    }

    public boolean isEmpty() { return items.isEmpty(); }

    public CartItem findProduct(Long productId) {
        for (CartItem item : items) {
            if (item.getProduct() != null && item.getProduct().getId().equals(productId)) return item;
        }
        return null;
    }

    public CartItem findItem(Long itemId) {
        for (CartItem item : items) {
            if (item.getId().equals(itemId)) return item;
        }
        return null;
    }

    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public List<CartItem> getItems() { return items; }
}

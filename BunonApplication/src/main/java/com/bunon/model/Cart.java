package com.bunon.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * F10: A customer's shopping cart.
 * It can hold products from several different weavers at the same time.
 */
@Entity
public class Cart {

    // Primary key (auto-incremented ID in the database)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Each customer owns one shopping cart
    @OneToOne
    private User customer;

    // All items currently inside this cart
    // orphanRemoval = true means if we remove an item from this list, it is deleted from the DB
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CartItem> items = new ArrayList<>();

    // Empty constructor required by JPA
    public Cart() {
    }

    // Constructor used when creating a brand-new cart for a customer
    public Cart(User customer) {
        this.customer = customer;
    }

    // Calculates the total price of all items in the cart
    public double getTotal() {
        double total = 0;
        for (CartItem item : items) {
            total = total + item.getLineTotal();
        }
        return Fmt.round2(total);
    }

    // Counts total number of pieces in the cart (e.g., 2 sarees + 1 shawl = 3)
    public int getItemCount() {
        int count = 0;
        for (CartItem item : items) {
            count = count + item.getQuantity();
        }
        return count;
    }

    // Returns true if there are no items in the cart
    public boolean isEmpty() {
        return items.isEmpty();
    }

    // Searches the cart to see if a specific product is already inside
    public CartItem findProduct(Long productId) {
        for (CartItem item : items) {
            if (item.getProduct() != null) {
                Long existingProductId = item.getProduct().getId();
                if (existingProductId.equals(productId)) {
                    return item;
                }
            }
        }
        return null; // Not found
    }

    // Searches the cart for a specific row using its CartItem ID
    public CartItem findItem(Long itemId) {
        for (CartItem item : items) {
            if (item.getId().equals(itemId)) {
                return item;
            }
        }
        return null; // Not found
    }

    // --- Getters ---
    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public List<CartItem> getItems() { return items; }
}
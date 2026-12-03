package com.bunon.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** F7: a customer's request for a custom-woven piece. */
@Entity
public class CustomRequest {

    public static final String OPEN = "OPEN";
    public static final String IN_CART = "IN_CART";
    public static final String ORDERED = "ORDERED";
    public static final String CANCELLED = "CANCELLED";

    public static final List<String> CATEGORIES = new ArrayList<>();
    static {
        CATEGORIES.addAll(Product.WOMEN_CATEGORIES);
        CATEGORIES.addAll(Product.MEN_CATEGORIES);
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User customer;

    private String title;

    @Column(length = 1000)
    private String description;

    private String category;
    private String weaveType;
    private String color;
    private String material;
    private int quantity;
    private double budget;
    private LocalDate requiredBy;
    private String region;
    private String status = OPEN;
    private LocalDateTime createdOn;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Quote> quotes = new ArrayList<>();

    public CustomRequest() { }

    public CustomRequest(User customer, String title, String description, String category, String weaveType,
                         String color, String material, int quantity, double budget, LocalDate requiredBy, String region) {
        this.customer = customer; this.title = title; this.description = description; this.category = category;
        this.weaveType = weaveType; this.color = color; this.material = material; this.quantity = quantity;
        this.budget = budget; this.requiredBy = requiredBy; this.region = region; this.createdOn = LocalDateTime.now();
    }

    public boolean isOpen() { return OPEN.equals(status); }

    public String getStatusLabel() {
        return switch (status) {
            case OPEN -> "Open for quotes";
            case IN_CART -> "Quote in cart";
            case ORDERED -> "Ordered";
            case CANCELLED -> "Cancelled";
            default -> status;
        };
    }

    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getWeaveType() { return weaveType; }
    public String getColor() { return color; }
    public String getMaterial() { return material; }
    public int getQuantity() { return quantity; }
    public double getBudget() { return budget; }
    public LocalDate getRequiredBy() { return requiredBy; }
    public String getRegion() { return region; }
    public String getStatus() { return status; }           public void setStatus(String v) { this.status = v; }
    public LocalDateTime getCreatedOn() { return createdOn; }
    public List<Quote> getQuotes() { return quotes; }
}

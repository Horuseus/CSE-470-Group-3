package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** F11 - the quantity one cooperative member promises to buy in a group buy (one pledge per member). */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "member_id"}))
public class GroupBuyPledge {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "request_id")
    private GroupBuyRequest request;

    @ManyToOne(optional = false)
    @JoinColumn(name = "member_id")
    private Weaver member;

    private double quantity;
    private LocalDateTime pledgedOn = LocalDateTime.now();

    public GroupBuyPledge() { }

    public GroupBuyPledge(GroupBuyRequest request, Weaver member, double quantity) {
        this.request = request; this.member = member; this.quantity = quantity;
    }

    public double getCost() { return quantity * request.getGroupPrice(); }
    public String getQuantityLabel() { return Fmt.qty(quantity) + " " + request.getMaterial().getUnit(); }
    public String getCostLabel() { return Fmt.taka(getCost()); }

    public Long getId() { return id; }
    public GroupBuyRequest getRequest() { return request; }
    public Weaver getMember() { return member; }
    public double getQuantity() { return quantity; }
    public void setQuantity(double v) { this.quantity = v; this.pledgedOn = LocalDateTime.now(); }
    public LocalDateTime getPledgedOn() { return pledgedOn; }
}

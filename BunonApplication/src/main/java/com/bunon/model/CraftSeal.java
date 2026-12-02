package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;

/**
 * An "Authentic Handloom Craft Seal". An administrator awards it to a weaver and/or a product
 * after checking evidence. The product passport (F3) shows it.
 */
@Entity
public class CraftSeal {

    public static final List<String> LEVELS = List.of("Bronze", "Silver", "Gold");   // NEW (F17)

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String level;                 // e.g. Gold
    @Column(length = 500)
    private String evidence;              // what was checked
    private LocalDate issuedOn;
    private String status = "ACTIVE";     // ACTIVE or REVOKED

    @ManyToOne private Weaver weaver;     // sealed weaver (optional)
    @ManyToOne private Product product;   // sealed product (optional)

    // NEW (F17)
    @ManyToOne private User issuedBy;     // the administrator who awarded it
    private LocalDate revokedOn;
    @Column(length = 300) private String revokeReason;

    public CraftSeal() { }

    public CraftSeal(String level, String evidence, LocalDate issuedOn, Weaver weaver, Product product) {
        this.level = level; this.evidence = evidence; this.issuedOn = issuedOn;
        this.weaver = weaver; this.product = product;
    }

    // NEW (F17)
    public boolean isActive() { return "ACTIVE".equals(status); }
    public void revoke(String reason) {
        this.status = "REVOKED"; this.revokedOn = LocalDate.now(); this.revokeReason = reason;
    }

    public Long getId() { return id; }
    public String getLevel() { return level; }
    public String getEvidence() { return evidence; }
    public LocalDate getIssuedOn() { return issuedOn; }
    public String getStatus() { return status; }
    public Weaver getWeaver() { return weaver; }
    public Product getProduct() { return product; }
    public User getIssuedBy() { return issuedBy; }              public void setIssuedBy(User v) { this.issuedBy = v; }
    public LocalDate getRevokedOn() { return revokedOn; }
    public String getRevokeReason() { return revokeReason; }
}
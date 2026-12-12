package com.bunon.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** F14 - what one member receives from one revenue distribution. */
@Entity
public class DistributionShare {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "distribution_id")
    private RevenueDistribution distribution;

    @ManyToOne(optional = false)
    @JoinColumn(name = "member_id")
    private Weaver member;

    @Column(precision = 14, scale = 2)
    private BigDecimal contribution;        // the member's total contribution when the shares were worked out

    @Column(precision = 14, scale = 2)
    private BigDecimal amount;

    public DistributionShare() { }

    public DistributionShare(RevenueDistribution distribution, Weaver member, BigDecimal contribution, BigDecimal amount) {
        this.distribution = distribution; this.member = member; this.contribution = contribution; this.amount = amount;
    }

    public String getPercentLabel() {
        BigDecimal total = distribution.getDistributedAmount();
        if (total.signum() == 0) {
            return "0%";
        }
        return amount.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    public String getAmountLabel() { return Fmt.taka(amount); }
    public String getContributionLabel() { return Fmt.taka(contribution); }

    public Long getId() { return id; }
    public RevenueDistribution getDistribution() { return distribution; }
    public Weaver getMember() { return member; }
    public BigDecimal getContribution() { return contribution; }
    public BigDecimal getAmount() { return amount; }
}

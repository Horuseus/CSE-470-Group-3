package com.bunon.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** F14 - one sharing of the cooperative's surplus (income minus expenses) between its members. */
@Entity
public class RevenueDistribution {

    public static final String EQUAL = "EQUAL";
    public static final String BY_CONTRIBUTION = "BY_CONTRIBUTION";

    public static final Map<String, String> METHOD_LABELS = new LinkedHashMap<>();
    static {
        METHOD_LABELS.put(EQUAL, "Equal shares");
        METHOD_LABELS.put(BY_CONTRIBUTION, "In proportion to member contributions");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate periodStart;
    private LocalDate periodEnd;

    @Column(precision = 14, scale = 2) private BigDecimal totalIncome;
    @Column(precision = 14, scale = 2) private BigDecimal totalExpenses;
    @Column(precision = 14, scale = 2) private BigDecimal reserveAmount;        // kept in the fund
    @Column(precision = 14, scale = 2) private BigDecimal distributedAmount;    // paid out to members

    private int reservePercent;
    private String method;

    @Column(length = 300)
    private String note;

    @ManyToOne(optional = false)
    private Weaver createdBy;

    private LocalDateTime createdOn = LocalDateTime.now();

    @OneToMany(mappedBy = "distribution", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DistributionShare> shares = new ArrayList<>();

    public RevenueDistribution() { }

    public RevenueDistribution(LocalDate periodStart, LocalDate periodEnd, BigDecimal totalIncome, BigDecimal totalExpenses,
                               int reservePercent, BigDecimal reserveAmount, BigDecimal distributedAmount,
                               String method, String note, Weaver createdBy) {
        this.periodStart = periodStart; this.periodEnd = periodEnd; this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses; this.reservePercent = reservePercent; this.reserveAmount = reserveAmount;
        this.distributedAmount = distributedAmount; this.method = method; this.note = note; this.createdBy = createdBy;
    }

    public BigDecimal getSurplus() { return totalIncome.subtract(totalExpenses); }
    public String getMethodLabel() { return METHOD_LABELS.getOrDefault(method, method); }
    public String getIncomeLabel() { return Fmt.taka(totalIncome); }
    public String getExpensesLabel() { return Fmt.taka(totalExpenses); }
    public String getReserveLabel() { return Fmt.taka(reserveAmount); }
    public String getDistributedLabel() { return Fmt.taka(distributedAmount); }

    public Long getId() { return id; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public BigDecimal getTotalIncome() { return totalIncome; }
    public BigDecimal getTotalExpenses() { return totalExpenses; }
    public BigDecimal getReserveAmount() { return reserveAmount; }
    public BigDecimal getDistributedAmount() { return distributedAmount; }
    public int getReservePercent() { return reservePercent; }
    public String getMethod() { return method; }
    public String getNote() { return note; }
    public Weaver getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedOn() { return createdOn; }
    public List<DistributionShare> getShares() { return shares; }
}

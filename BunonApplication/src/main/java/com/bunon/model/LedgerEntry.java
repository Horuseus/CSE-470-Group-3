package com.bunon.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** F14 - one line of the cooperative's ledger: income, an expense, or money a member paid into the fund. */
@Entity
public class LedgerEntry {

    public static final String INCOME = "INCOME";
    public static final String EXPENSE = "EXPENSE";
    public static final String CONTRIBUTION = "CONTRIBUTION";

    public static final Map<String, String> TYPE_LABELS = new LinkedHashMap<>();
    static {
        TYPE_LABELS.put(INCOME, "Income");
        TYPE_LABELS.put(EXPENSE, "Expense");
        TYPE_LABELS.put(CONTRIBUTION, "Member contribution");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;
    private String category;

    @Column(length = 200)
    private String description;

    @Column(precision = 14, scale = 2)
    private BigDecimal amount;

    private LocalDate entryDate;

    @ManyToOne
    private Weaver member;                  // who paid in (contributions only)

    @ManyToOne(optional = false)
    private Weaver recordedBy;

    private LocalDateTime createdOn = LocalDateTime.now();

    @ManyToOne
    private RevenueDistribution distribution;   // set once a revenue distribution has settled this entry

    public LedgerEntry() { }

    public LedgerEntry(String type, String category, String description, BigDecimal amount, LocalDate entryDate,
                       Weaver member, Weaver recordedBy) {
        this.type = type; this.category = category; this.description = description; this.amount = amount;
        this.entryDate = entryDate; this.member = member; this.recordedBy = recordedBy;
    }

    public boolean isSettled() { return distribution != null; }
    public String getTypeLabel() { return TYPE_LABELS.getOrDefault(type, type); }
    public String getAmountLabel() { return (EXPENSE.equals(type) ? "- " : "+ ") + Fmt.taka(amount); }

    public Long getId() { return id; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getEntryDate() { return entryDate; }
    public Weaver getMember() { return member; }
    public Weaver getRecordedBy() { return recordedBy; }
    public LocalDateTime getCreatedOn() { return createdOn; }
    public RevenueDistribution getDistribution() { return distribution; }
    public void setDistribution(RevenueDistribution v) { this.distribution = v; }
}

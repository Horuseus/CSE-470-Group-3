package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** F20 - the administrator's final decision on a dispute. */
@Entity
public class DisputeResolution {

    public static final Map<String, String> DECISION_LABELS = new LinkedHashMap<>();
    static {
        DECISION_LABELS.put("REFUND", "Refund the customer");
        DECISION_LABELS.put("REPLACEMENT", "Replace / re-weave the item");
        DECISION_LABELS.put("PARTIAL_COMPENSATION", "Partial compensation");
        DECISION_LABELS.put("COMPLAINT_REJECTED", "Complaint rejected");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false) private Dispute dispute;
    private String decision;
    @Column(length = 1000) private String notes;
    private LocalDateTime resolvedOn;
    @ManyToOne private User resolvedBy;

    public DisputeResolution() { }

    public DisputeResolution(Dispute dispute, String decision, String notes, User resolvedBy) {
        this.dispute = dispute; this.decision = decision; this.notes = notes;
        this.resolvedBy = resolvedBy; this.resolvedOn = LocalDateTime.now();
    }

    public String getDecisionLabel() { return DECISION_LABELS.getOrDefault(decision, decision); }

    public Long getId() { return id; }
    public Dispute getDispute() { return dispute; }
    public String getDecision() { return decision; }
    public String getNotes() { return notes; }
    public LocalDateTime getResolvedOn() { return resolvedOn; }
    public User getResolvedBy() { return resolvedBy; }
}
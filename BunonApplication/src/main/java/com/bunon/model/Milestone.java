package com.bunon.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** F8: one production stage of a SubOrder (yarn dyeing, weaving, quality check, packaging). */
@Entity
public class Milestone {

    public static final String PENDING = "PENDING";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String COMPLETED = "COMPLETED";

    public static final List<String> STAGES = List.of("YARN_DYEING", "WEAVING", "QUALITY_CHECK", "PACKAGING");

    public static final Map<String, String> STAGE_LABELS = new LinkedHashMap<>();
    static {
        STAGE_LABELS.put("YARN_DYEING", "Yarn dyeing");
        STAGE_LABELS.put("WEAVING", "Weaving");
        STAGE_LABELS.put("QUALITY_CHECK", "Quality check");
        STAGE_LABELS.put("PACKAGING", "Packaging");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private SubOrder subOrder;

    private String stage;
    private int stepNo;
    private String status = PENDING;

    @Column(length = 500)
    private String note;

    private LocalDateTime updatedOn;
    private LocalDateTime completedOn;

    public Milestone() { }

    public Milestone(SubOrder subOrder, String stage, int stepNo) {
        this.subOrder = subOrder; this.stage = stage; this.stepNo = stepNo;
    }

    public String getStageLabel() { return STAGE_LABELS.getOrDefault(stage, stage); }

    public String getStatusLabel() {
        return switch (status) {
            case IN_PROGRESS -> "In progress";
            case COMPLETED -> "Completed";
            default -> "Not started";
        };
    }

    public void update(String status, String note) {
        this.status = status;
        if (note != null && !note.isBlank()) this.note = note.trim();
        this.updatedOn = LocalDateTime.now();
        if (COMPLETED.equals(status)) this.completedOn = this.updatedOn;
    }

    public Long getId() { return id; }
    public SubOrder getSubOrder() { return subOrder; }
    public String getStage() { return stage; }
    public int getStepNo() { return stepNo; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
    public LocalDateTime getUpdatedOn() { return updatedOn; }
    public LocalDateTime getCompletedOn() { return completedOn; }
}

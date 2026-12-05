package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * F8: One step in making a handloom order
 * (Step 1: Yarn Dyeing -> Step 2: Weaving -> Step 3: Quality Check -> Step 4: Packaging).
 */
@Entity
public class Milestone {

    // Status constants used by MilestoneService
    public static final String PENDING = "PENDING";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String COMPLETED = "COMPLETED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private SubOrder subOrder;

    private int stepOrder;
    private String stage;
    private String stageLabel;
    private String status = PENDING;
    private String note;
    private LocalDateTime updatedOn;

    public Milestone() {
    }

    public Milestone(SubOrder subOrder, int stepOrder, String stage, String stageLabel) {
        this.subOrder = subOrder;
        this.stepOrder = stepOrder;
        this.stage = stage;
        this.stageLabel = stageLabel;
    }

    // Updates the status, saves any note from the weaver, and records the current time
    public void update(String newStatus, String note) {
        this.status = newStatus;

        if (note != null && !note.trim().isEmpty()) {
            this.note = note.trim();
        }

        this.updatedOn = LocalDateTime.now();
    }

    // --- Getters ---
    public Long getId() { return id; }
    public SubOrder getSubOrder() { return subOrder; }
    public int getStepOrder() { return stepOrder; }
    public String getStage() { return stage; }
    public String getStageLabel() { return stageLabel; }
    public String getStatus() { return status; }

    public int getStepNo() {
        return stepOrder;
    }

    public String getStatusLabel() {
        if (status == null) return "Not started";
        return switch (status) {
            case PENDING -> "Not started";
            case IN_PROGRESS -> "In progress";
            case COMPLETED -> "Completed";
            default -> status.replace('_', ' ');
        };
    }

    public String getNote() { return note; }
    public LocalDateTime getUpdatedOn() { return updatedOn; }
}
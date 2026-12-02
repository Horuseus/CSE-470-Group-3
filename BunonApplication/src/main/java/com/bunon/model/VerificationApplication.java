package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** F16 - a weaver's request to be verified. An administrator reads the NID details and decides. */
@Entity
public class VerificationApplication {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    public static final String CORRECTION = "CORRECTION_REQUESTED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) private Weaver weaver;
    private String nidNumber;
    private String nidImage;                 // file name inside the PRIVATE upload folder
    private String status = PENDING;
    @Column(length = 500) private String adminNote;
    private LocalDateTime submittedOn;
    private LocalDateTime reviewedOn;
    @ManyToOne private User reviewedBy;

    public VerificationApplication() { }

    public VerificationApplication(Weaver weaver, String nidNumber, String nidImage) {
        this.weaver = weaver; this.nidNumber = nidNumber; this.nidImage = nidImage;
        this.submittedOn = LocalDateTime.now();
    }

    public void approve(User admin, String note) { close(APPROVED, admin, note); }
    public void reject(User admin, String note) { close(REJECTED, admin, note); }
    public void requestCorrection(User admin, String note) { close(CORRECTION, admin, note); }

    private void close(String newStatus, User admin, String note) {
        this.status = newStatus; this.reviewedBy = admin; this.adminNote = note; this.reviewedOn = LocalDateTime.now();
    }

    public String getStatusLabel() {
        return switch (status) {
            case PENDING -> "Waiting for review";
            case APPROVED -> "Approved";
            case REJECTED -> "Rejected";
            case CORRECTION -> "Correction requested";
            default -> status;
        };
    }

    /** Only the last 4 digits, for lists. The detail page shows the full number. */
    public String getMaskedNid() {
        if (nidNumber == null || nidNumber.length() < 4) return "";
        return "******" + nidNumber.substring(nidNumber.length() - 4);
    }

    public Long getId() { return id; }
    public Weaver getWeaver() { return weaver; }
    public String getNidNumber() { return nidNumber; }
    public String getNidImage() { return nidImage; }
    public String getStatus() { return status; }
    public String getAdminNote() { return adminNote; }
    public LocalDateTime getSubmittedOn() { return submittedOn; }
    public LocalDateTime getReviewedOn() { return reviewedOn; }
    public User getReviewedBy() { return reviewedBy; }
}
package com.novaid.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
        name = "recovery_requests",
        indexes = {
                @Index(name = "idx_recovery_owner_id", columnList = "owner_id"),
                @Index(name = "idx_recovery_owner_status", columnList = "owner_id, status"),
                @Index(name = "idx_recovery_item_id", columnList = "item_id"),
                @Index(name = "idx_recovery_item_email_status", columnList = "item_id, finder_email, status"),
                @Index(name = "idx_recovery_item_fingerprint", columnList = "item_id, submission_fingerprint, created_at")
        }
)
public class RecoveryRequest extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "item_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_recovery_requests_item")
    )
    private DigitalItem item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "owner_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_recovery_requests_owner")
    )
    private User owner;

    @Column(name = "submitted_public_token", nullable = false, length = 64)
    private String submittedPublicToken;

    @Column(name = "finder_name", nullable = false, length = 100)
    private String finderName;

    @Column(name = "finder_email", nullable = false, length = 180)
    private String finderEmail;

    @Column(name = "finder_phone", length = 60)
    private String finderPhone;

    @Column(name = "found_location", length = 200)
    private String foundLocation;

    @Column(name = "message", nullable = false, length = 2000)
    private String message;

    @Column(name = "submission_fingerprint", nullable = false, length = 64)
    private String submissionFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RecoveryStatus status = RecoveryStatus.PENDING;

    @Column(name = "owner_notes", length = 1000)
    private String ownerNotes;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    @Column(name = "recovered_at")
    private Instant recoveredAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    public Long getId() {
        return id;
    }

    public DigitalItem getItem() {
        return item;
    }

    public void setItem(DigitalItem item) {
        this.item = item;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public String getSubmittedPublicToken() {
        return submittedPublicToken;
    }

    public void setSubmittedPublicToken(String submittedPublicToken) {
        this.submittedPublicToken = submittedPublicToken;
    }

    public String getFinderName() {
        return finderName;
    }

    public void setFinderName(String finderName) {
        this.finderName = finderName;
    }

    public String getFinderEmail() {
        return finderEmail;
    }

    public void setFinderEmail(String finderEmail) {
        this.finderEmail = finderEmail;
    }

    public String getFinderPhone() {
        return finderPhone;
    }

    public void setFinderPhone(String finderPhone) {
        this.finderPhone = finderPhone;
    }

    public String getFoundLocation() {
        return foundLocation;
    }

    public void setFoundLocation(String foundLocation) {
        this.foundLocation = foundLocation;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSubmissionFingerprint() {
        return submissionFingerprint;
    }

    public void setSubmissionFingerprint(String submissionFingerprint) {
        this.submissionFingerprint = submissionFingerprint;
    }

    public RecoveryStatus getStatus() {
        return status;
    }

    public void setStatus(RecoveryStatus status) {
        this.status = status;
    }

    public String getOwnerNotes() {
        return ownerNotes;
    }

    public void setOwnerNotes(String ownerNotes) {
        this.ownerNotes = ownerNotes;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(Instant acceptedAt) {
        this.acceptedAt = acceptedAt;
    }

    public Instant getRejectedAt() {
        return rejectedAt;
    }

    public void setRejectedAt(Instant rejectedAt) {
        this.rejectedAt = rejectedAt;
    }

    public Instant getRecoveredAt() {
        return recoveredAt;
    }

    public void setRecoveredAt(Instant recoveredAt) {
        this.recoveredAt = recoveredAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}

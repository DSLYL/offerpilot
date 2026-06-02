package com.offerpilot.statussignal;

import com.offerpilot.application.ApplicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "status_signals")
public class StatusSignal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId = 1L;

    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private SignalSourceType sourceType = SignalSourceType.MANUAL;

    @Column(length = 256)
    private String sender;

    @Column(length = 512)
    private String subject;

    @Column(columnDefinition = "MEDIUMTEXT")
    private String content;

    @Column(length = 128)
    private String detectedCompany;

    @Column(length = 64)
    private String detectedRound;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private SignalOutcome outcome = SignalOutcome.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private ApplicationStatus suggestedStatus;

    @Column(length = 64)
    private String contentHash;

    private int confidence;
    private boolean autoApplied;
    private boolean corrected;
    private Instant receivedAt;
    private Instant processedAt;
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        if (receivedAt == null) {
            receivedAt = now;
        }
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public SignalSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SignalSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getDetectedCompany() {
        return detectedCompany;
    }

    public void setDetectedCompany(String detectedCompany) {
        this.detectedCompany = detectedCompany;
    }

    public String getDetectedRound() {
        return detectedRound;
    }

    public void setDetectedRound(String detectedRound) {
        this.detectedRound = detectedRound;
    }

    public SignalOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(SignalOutcome outcome) {
        this.outcome = outcome;
    }

    public ApplicationStatus getSuggestedStatus() {
        return suggestedStatus;
    }

    public void setSuggestedStatus(ApplicationStatus suggestedStatus) {
        this.suggestedStatus = suggestedStatus;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public boolean isAutoApplied() {
        return autoApplied;
    }

    public void setAutoApplied(boolean autoApplied) {
        this.autoApplied = autoApplied;
    }

    public boolean isCorrected() {
        return corrected;
    }

    public void setCorrected(boolean corrected) {
        this.corrected = corrected;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

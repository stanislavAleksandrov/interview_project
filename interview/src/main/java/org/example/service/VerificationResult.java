package org.example.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

final public class VerificationResult {
    private final VerificationType verificationType;
    private final VerificationStatus status;
    private final int confidence;              // 0..100
    private final List<String> reasons;
    private final Instant timestamp;

    // optional / type-specific fields:
    private final LocalDate documentExpiryDate; // for ID_DOCUMENT
    private final Double similarityScore;       // for FACE_MATCH (e.g., 92.5)
    private final LocalDate proofDate;          // for ADDRESS
    private final Integer sanctionsMatchCount;  // for SANCTIONS

    private VerificationResult(Builder b) {
        this.verificationType = Objects.requireNonNull(b.verificationType, "verificationType");
        this.status = Objects.requireNonNull(b.status, "status");
        if (b.confidence < 0 || b.confidence > 100) throw new IllegalArgumentException("confidence must be 0..100");
        this.confidence = b.confidence;
        this.reasons = Collections.unmodifiableList(List.copyOf(b.reasons == null ? List.of() : b.reasons));
        this.timestamp = Objects.requireNonNull(b.timestamp, "timestamp");
        this.documentExpiryDate = b.documentExpiryDate;
        this.similarityScore = b.similarityScore;
        this.proofDate = b.proofDate;
        this.sanctionsMatchCount = b.sanctionsMatchCount;
    }

    public VerificationType getVerificationType() { return verificationType; }
    public VerificationStatus getStatus() { return status; }
    public int getConfidence() { return confidence; }
    public List<String> getReasons() { return reasons; }
    public Instant getTimestamp() { return timestamp; }

    public LocalDate getDocumentExpiryDate() { return documentExpiryDate; }
    public Double getSimilarityScore() { return similarityScore; }
    public LocalDate getProofDate() { return proofDate; }
    public Integer getSanctionsMatchCount() { return sanctionsMatchCount; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private VerificationType verificationType;
        private VerificationStatus status;
        private int confidence;
        private List<String> reasons;
        private Instant timestamp;

        private LocalDate documentExpiryDate;
        private Double similarityScore;
        private LocalDate proofDate;
        private Integer sanctionsMatchCount;

        public Builder verificationType(VerificationType v) { this.verificationType = v; return this; }
        public Builder status(VerificationStatus v) { this.status = v; return this; }
        public Builder confidence(int v) { this.confidence = v; return this; }
        public Builder reasons(List<String> v) { this.reasons = v; return this; }
        public Builder timestamp(Instant v) { this.timestamp = v; return this; }

        public Builder documentExpiryDate(LocalDate v) { this.documentExpiryDate = v; return this; }
        public Builder similarityScore(Double v) { this.similarityScore = v; return this; }
        public Builder proofDate(LocalDate v) { this.proofDate = v; return this; }
        public Builder sanctionsMatchCount(Integer v) { this.sanctionsMatchCount = v; return this; }

        public VerificationResult build() { return new VerificationResult(this); }
    }
}

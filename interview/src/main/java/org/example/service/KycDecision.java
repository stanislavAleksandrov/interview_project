package org.example.service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

final public class KycDecision {
    private final KycDecisionType decision;
    private final List<VerificationResult> verificationResults;
    private final Instant timestamp;
    private final List<String> decisionReasons;

    private KycDecision(Builder b) {
        this.decision = Objects.requireNonNull(b.decision, "decision");
        this.verificationResults = Collections.unmodifiableList(List.copyOf(
                Objects.requireNonNull(b.verificationResults, "verificationResults")
        ));
        this.timestamp = Objects.requireNonNull(b.timestamp, "timestamp");
        this.decisionReasons = Collections.unmodifiableList(List.copyOf(b.decisionReasons == null ? List.of() : b.decisionReasons));
    }

    public KycDecisionType getDecision() { return decision; }
    public List<VerificationResult> getVerificationResults() { return verificationResults; }
    public Instant getTimestamp() { return timestamp; }
    public List<String> getDecisionReasons() { return decisionReasons; }

    public static Builder builder() { return new Builder(); }
    public static final class Builder {
        private KycDecisionType decision;
        private List<VerificationResult> verificationResults;
        private Instant timestamp;
        private List<String> decisionReasons;

        public Builder decision(KycDecisionType v) { this.decision = v; return this; }
        public Builder verificationResults(List<VerificationResult> v) { this.verificationResults = v; return this; }
        public Builder timestamp(Instant v) { this.timestamp = v; return this; }
        public Builder decisionReasons(List<String> v) { this.decisionReasons = v; return this; }

        public KycDecision build() { return new KycDecision(this); }
    }
}
